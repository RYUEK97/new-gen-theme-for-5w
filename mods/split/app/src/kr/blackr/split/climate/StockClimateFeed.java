/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.climate;

import android.content.Context;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.SystemClock;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reads OEM DATC feedback and sends commands established from OEM APIs or vehicle observations. */
final class StockClimateFeed {
    interface Listener { void onClimate(Values values); }
    static final class Values {
        float driver=Float.NaN, passenger=Float.NaN;
        int fan=-1, ac=-1, heat=-1, sync=-1, unit=-1, air=-1, airColor=-1, airSign=-1, auto=-1, autoLevel=-1, outlet=-1, front=-1, rear=-1, intake=-1;
        /** The climate system itself: 1 on, 0 off. */
        int power=-1;
        /** The car shows no temperature on this side (system off). Its last number is still in the status, 17.0 after a start. */
        boolean driverBlank,passengerBlank;
        boolean rearBusy;
        long sampledAt;
    }
    private final Context context;
    private final Handler main;
    private final Listener listener;
    private HandlerThread thread;
    private volatile Handler worker;
    private Object manager, callback;
    private Method read, send, sendVr, remove;
    private Field statusField,serviceField;
    private volatile Values latest;
    private volatile boolean running;
    private boolean retired;
    private long fastPollUntil;
    private int pendingOutlet=-1;
    private long pendingOutletUntil;
    private RearDefogFeed rearFeed;
    private int pendingRear=-1;
    private long pendingRearUntil;

    StockClimateFeed(Context context,Handler main,Listener listener){this.context=context;this.main=main;this.listener=listener;}
    void start(){
        if(running||retired)return;
        running=true;thread=new HandlerThread("split-datc");thread.start();worker=new Handler(thread.getLooper());worker.post(poll);
    }
    void stop(){
        running=false;retired=true;latest=null;
        Handler h=worker;HandlerThread t=thread;worker=null;thread=null;
        if(h!=null)h.post(()->{disconnect();if(t!=null)t.quit();});
    }
    private void disconnect(){
        try{if(remove!=null && manager!=null && callback!=null)remove.invoke(manager,callback);}catch(Exception | LinkageError ignored){}
        if(rearFeed!=null){rearFeed.close();rearFeed=null;}
        pendingRear=-1;
        manager=null;callback=null;read=null;send=null;sendVr=null;remove=null;statusField=null;serviceField=null;pendingOutlet=-1;
    }
    private void connect() throws Exception {
        ClassLoader loader=context.getClassLoader();
        Class<?> vehicle=Class.forName("com.hkmc.VehicleInfoManager",true,loader);
        Object source=vehicle.getMethod("getInstance",Context.class).invoke(null,context);
        String name=(String)vehicle.getField("DATC_SERVICE").get(null);
        Object next=vehicle.getMethod("getService",String.class).invoke(source,name);
        if(next==null)throw new IllegalStateException("DATC unavailable");
        Class<?> type=next.getClass(),listenerType=Class.forName("com.hkmc.datc.DATCListener",true,loader);
        Object nextCallback=listenerType.newInstance();
        Method add=type.getMethod("addDATCListener",listenerType);
        Method nextRemove=type.getMethod("removeDATCListener",listenerType);
        Method nextRead=type.getMethod("getVRClimateStatus",int.class);
        Method nextSend=type.getMethod("setFrontClimateControl",int.class,int.class);
        Method nextSendVr=type.getMethod("setVRClimateStatus",int.class,int.class,int.class);
        Field nextStatus=type.getDeclaredField("mDatcStatus");nextStatus.setAccessible(true);
        Field nextService=null;
        try{nextService=type.getDeclaredField("mService");nextService.setAccessible(true);}catch(Exception | LinkageError ignored){}
        add.invoke(next,nextCallback);
        // The status arrives a moment after the listener: until then half of the bar has no state (a second long, before 1.4.5).
        fastPollUntil=SystemClock.elapsedRealtime()+1000;
        manager=next;callback=nextCallback;read=nextRead;send=nextSend;sendVr=nextSendVr;remove=nextRemove;statusField=nextStatus;serviceField=nextService;
    }
    private static int binary(float value){return value==0f?0:value==1f?1:-1;}
    // DATC's blower values 2..9 correspond to the displayed levels 1..8.
    // Both the API's OFF constant (0) and the stock graph's off state (1)
    // are off; 10 is an AUTO/blank state, not a ninth fan level.
    static int fanLevel(float raw){
        if(raw==0f||raw==1f)return 0;
        if(raw>=2f&&raw<=9f&&raw==(int)raw)return (int)raw-1;
        return -1;
    }
    // The stock climate OFF button uses OFF_REQ (51), value 1. A decrement
    // at the lowest fan level therefore needs that request, not BLOWER_DOWN.
    static int fanCommandFlag(int flag,int value,int fan){
        return flag==4&&value==2&&fan==1?51:flag;
    }
    // This vehicle's confirmed Celsius minimum is 17 °C. The stock maximum
    // varies by region and model, so leave all upward requests to the OEM.
    static boolean temperatureStepAllowed(int unit,float temperature,int direction){
        if(Float.isNaN(temperature) || Float.isInfinite(temperature) || (direction!=1&&direction!=2))return false;
        return direction==1 ? temperature!=high(unit) : temperature!=low(unit) && (unit!=1 || temperature>17f);
    }
    /** While the car shows no temperature the stock page still sends both steps, and the car decides. */
    static boolean stepAllowed(Values v,boolean driver,int direction){
        if(v==null || (direction!=1&&direction!=2))return false;
        return (driver?v.driverBlank:v.passengerBlank) || temperatureStepAllowed(v.unit,driver?v.driver:v.passenger,direction);
    }
    // DATC's temperature byte is 1 at LO and 254 at HI: 14 + half of it in Celsius, 56 + it in Fahrenheit.
    private static float low(int unit){return unit==1?14.5f:57f;}
    private static float high(int unit){return unit==1?141f:310f;}
    private static float temperature(int unit,float raw){
        return (unit==1&&raw>=17f&&raw<=32f)||(unit==2&&raw>=60f&&raw<=90f)||(unit>0&&(raw==low(unit)||raw==high(unit)))?raw:Float.NaN;
    }
    static String temperatureText(int unit,float temperature){
        if(Float.isNaN(temperature))return "—";
        return temperature==low(unit)?"LO":temperature==high(unit)?"HI":String.format(java.util.Locale.US,"%.1f°",temperature);
    }
    /** DATC's display state of a temperature: 65535 is a number, 0 and 255 are none. A car without it (-1) keeps the number. */
    static boolean blank(int state){return state>=0&&state!=65535;}
    /** With the climate off the service keeps the last temperature. Before the first one after a start it says 17.0, which is none. */
    private static float lastShown(int unit,float temperature){return unit==1&&temperature!=17f?temperature:Float.NaN;}
    static int autoLevel(int auto,int step){
        if(auto==0)return 0;
        if(auto==1&&step>=2&&step<=4)return 5-step;
        return -1;
    }
    private static int statusInt(Object value,String method) throws Exception{return ((Number)value.getClass().getMethod(method).invoke(value)).intValue();}
    private static float statusFloat(Object value,String method) throws Exception{return ((Number)value.getClass().getMethod(method).invoke(value)).floatValue();}
    private float read(int flag) throws Exception{return ((Number)read.invoke(manager,flag)).floatValue();}
    // The stock manager catches RemoteException and returns -1, so detecting a
    // dead binder explicitly is needed to reconnect after independent reads.
    private boolean managerAlive(){
        if(manager==null)return false;
        if(serviceField==null)return true; // Preserve compatibility with unknown framework variants.
        try{
            Object service=serviceField.get(manager);
            return service instanceof android.os.IInterface && ((android.os.IInterface)service).asBinder()!=null
                    && ((android.os.IInterface)service).asBinder().isBinderAlive();
        }catch(Exception | LinkageError failure){return false;}
    }
    interface RawReader { float read(int flag) throws Exception; }
    private static float readOrMissing(RawReader source,int flag){
        try{return source.read(flag);}catch(Exception | LinkageError failure){return Float.NaN;}
    }
    private static int statusOrMissing(Object status,String method){
        if(status==null)return -1;
        try{return statusInt(status,method);}catch(Exception | LinkageError failure){return -1;}
    }
    private static float statusFloatOrMissing(Object status,String method){
        if(status==null)return Float.NaN;
        try{return statusFloat(status,method);}catch(Exception | LinkageError failure){return Float.NaN;}
    }
    /** Sample each independent source separately. Never turn a failed field into a valid value. */
    static void sampleFields(Values values,RawReader source,Object status){
        float unit=readOrMissing(source,13), driver=readOrMissing(source,2);
        float fan=readOrMissing(source,5), ac=readOrMissing(source,9);
        float sync=readOrMissing(source,22), front=readOrMissing(source,10);
        if(unit==1f||unit==2f)values.unit=(int)unit;
        values.driver=temperature(values.unit,driver);
        values.fan=fanLevel(fan);values.ac=binary(ac);values.sync=binary(sync);values.front=binary(front);
        values.power=binary(readOrMissing(source,12));
        // mDatcStatus is a cached listener object. Do not present it as fresh when
        // no live DATC request returned a valid, recognized value this cycle.
        if(values.unit<0 && values.fan<0 && values.ac<0 && values.sync<0 && values.front<0)return;
        int statusUnit=statusOrMissing(status,"getTempUnit");
        if(values.unit>0 && statusUnit==values.unit){
            String unitName=values.unit==1?"C":"F";
            values.passenger=temperature(values.unit,statusFloatOrMissing(status,"getPsTemp"+unitName));
            values.driverBlank=blank(statusOrMissing(status,"getDrTempState"+unitName));if(values.driverBlank)values.driver=lastShown(values.unit,values.driver);
            values.passengerBlank=blank(statusOrMissing(status,"getPsTempState"+unitName));if(values.passengerBlank)values.passenger=lastShown(values.unit,values.passenger);
        }
        int heat=statusOrMissing(status,"getHeatOnOff");if(heat==0||heat==1)values.heat=heat;
        int air=statusOrMissing(status,"getArClnIND");if(air==1||air==2)values.air=air-1;
        int auto=statusOrMissing(status,"getAuto");
        if(auto==0||auto==1){values.auto=auto;values.autoLevel=auto==0?0:autoLevel(auto,statusOrMissing(status,"getAutoStep"));}
        int outlet=statusOrMissing(status,"getModeDrive");if((outlet>=1&&outlet<=4)||outlet==10)values.outlet=outlet;
        int intake=statusOrMissing(status,"getIntake");if(intake==1||intake==2)values.intake=intake;
    }
    private final Runnable poll=new Runnable(){public void run(){
        if(!running)return;
        Values values=new Values();
        try{
            if(manager!=null&&!managerAlive())disconnect();
            if(manager==null)connect();
            Object status=null;
            try{status=statusField.get(manager);}catch(Exception | LinkageError ignored){}
            sampleFields(values,StockClimateFeed.this::read,status);
            try{int color=((Number)manager.getClass().getMethod("getAirCleaningStepColor").invoke(manager)).intValue();
                if((color>=1&&color<=6)||color==14)values.airColor=color;
            }catch(ReflectiveOperationException ignored){}
            // The sign the car's climate controller shows for the air inside: trees, with arrows, with turning arrows.
            try{int sign=((Number)manager.getClass().getMethod("getAirCleaningSymbolType").invoke(manager)).intValue();
                if(ClimateGlyphs.airSigned(sign))values.airSign=sign;
            }catch(ReflectiveOperationException ignored){}
            try{
                if(rearFeed!=null&&!rearFeed.connected()){rearFeed.close();rearFeed=null;pendingRear=-1;}
                if(rearFeed==null){RearDefogFeed next=new RearDefogFeed(context);next.connect();rearFeed=next;}
                values.rear=rearFeed.state();
                if(pendingRear>=0 && (values.rear==pendingRear || SystemClock.elapsedRealtime()>=pendingRearUntil))pendingRear=-1;
                values.rearBusy=pendingRear>=0;
            }catch(Exception | LinkageError ignored){}
            values.sampledAt=SystemClock.elapsedRealtime();
        }catch(Exception | LinkageError failure){disconnect();values=new Values();}
        latest=values;final Values delivered=values;
        noteEffect(values);
        if(pendingOutlet>0){
            long now=SystemClock.elapsedRealtime();
            if(now>=pendingOutletUntil)pendingOutlet=-1;
            else if(values.front==0&&send!=null){
                int target=pendingOutlet;pendingOutlet=-1;
                try{send.invoke(manager,6,target);}catch(Exception | LinkageError ignored){}
            }
        }
        main.post(()->{if(running&&latest==delivered)listener.onClimate(delivered);});
        if(running&&worker!=null)worker.postDelayed(this,SystemClock.elapsedRealtime()<fastPollUntil?100:1000);
    }};
    /** The last command and what its value was, until the car changed it or two seconds passed: which keys the car leaves alone. */
    private String asked,before;
    private int askedFlag;
    private long askedUntil;
    static String shown(int flag,Values v){
        switch(flag){
            case 50:return temperatureText(v.unit,v.driver);case 49:return temperatureText(v.unit,v.passenger);
            case 4:case 51:return "fan "+v.fan;case 9:return "a/c "+v.ac;case 48:return "heat "+v.heat;case 22:return "sync "+v.sync;
            case 7:return "air "+v.air;case 8:return "auto "+v.auto+"/"+v.autoLevel;case 6:return "outlet "+v.outlet;case 11:return "intake "+v.intake;
            case 10:return "front "+v.front;default:return "";
        }
    }
    private void noteCommand(int flag,int value,Values now){
        asked="command "+flag+"="+value+" with power="+now.power;askedFlag=flag;before=shown(flag,now);askedUntil=SystemClock.elapsedRealtime()+1800;
    }
    private void noteEffect(Values now){
        if(asked==null||now.sampledAt<=0)return;
        String after=shown(askedFlag,now);
        if(!after.equals(before))RailLog.line(asked+": "+before+" -> "+after);
        else if(SystemClock.elapsedRealtime()>=askedUntil)RailLog.line(asked+": the car left it at "+after);
        else return;
        asked=null;
    }
    private static boolean allowed(int flag,int value,Values state,long now){
        if(state==null||state.sampledAt<=0||now<state.sampledAt||now-state.sampledAt>2500)return false;
        return (flag==50&&stepAllowed(state,true,value))
                ||(flag==49&&stepAllowed(state,false,value))
                ||(flag==4&&((value==1&&state.fan>=0&&state.fan<8)||(value==2&&state.fan>0)))
                ||(flag==9&&state.ac>=0&&(value==0||value==1))
                ||(flag==48&&state.heat>=0&&(value==0||value==1))
                ||(flag==22&&state.sync>=0&&(value==1||value==2))
                ||(flag==7&&state.air>=0&&(value==0||value==1))
                ||(flag==8&&state.auto>=0&&value==1)
                ||(flag==6&&state.outlet>=1&&value>=1&&value<=4)
                ||(flag==11&&((state.intake==1&&value==0)||(state.intake==2&&value==1)));
    }
    void adjust(int flag,int value){
        Handler h=worker;Values requested=latest;
        if(!running||h==null||!allowed(flag,value,requested,SystemClock.elapsedRealtime()))return;
        h.post(()->{try{
            Values current=latest;
            if(!running||send==null||!allowed(flag,value,current,SystemClock.elapsedRealtime()))return;
            if((flag==9&&current.ac!=requested.ac) || (flag==48&&current.heat!=requested.heat) || (flag==22&&current.sync!=requested.sync) || (flag==7&&current.air!=requested.air) || (flag==6&&current.outlet!=requested.outlet) || (flag==11&&current.intake!=requested.intake))return;
            pendingOutlet=-1;
            int commandFlag=fanCommandFlag(flag,value,current.fan);
            noteCommand(commandFlag,value,current);
            send.invoke(manager,commandFlag,commandFlag==51?1:value);
            fastPollUntil=SystemClock.elapsedRealtime()+2000;
            h.removeCallbacks(poll);
            h.post(poll);
        }catch(Exception | LinkageError ignored){}});
    }
    void setFront(boolean enabled,boolean thenFloor){
        Handler h=worker;Values requested=latest;
        long now=SystemClock.elapsedRealtime();
        if(!running||h==null||requested==null||requested.front<0||requested.front==(enabled?1:0)||requested.sampledAt<=0||now<requested.sampledAt||now-requested.sampledAt>2500)return;
        h.post(()->{try{
            Values current=latest;long time=SystemClock.elapsedRealtime();
            if(!running||sendVr==null||current==null||current.front!=requested.front||current.sampledAt<=0||time<current.sampledAt||time-current.sampledAt>2500)return;
            noteCommand(10,enabled?1:0,current);
            sendVr.invoke(manager,10,enabled?1:0,-1);
            pendingOutlet=thenFloor&&!enabled?4:-1;pendingOutletUntil=time+2000;
            fastPollUntil=time+2000;h.removeCallbacks(poll);h.post(poll);
        }catch(Exception | LinkageError ignored){}});
    }
    void setRear(boolean enabled){
        Handler h=worker;Values requested=latest;long now=SystemClock.elapsedRealtime();
        if(!running||h==null||!canSetRear(requested,requested,requested==null?-1:requested.rear,now,false,enabled))return;
        h.post(()->{
            Values current=latest;long time=SystemClock.elapsedRealtime();
            if(!running||rearFeed==null||!canSetRear(requested,current,rearFeed.state(),time,pendingRear>=0,enabled))return;
            if(!rearFeed.send(enabled?1:0))return;
            pendingRear=enabled?1:0;pendingRearUntil=time+2000;
            fastPollUntil=time+2000;h.removeCallbacks(poll);h.post(poll);
        });
    }
    static boolean canSetRear(Values requested,Values current,int actual,long now,boolean pending,boolean enabled){
        return requested!=null&&current!=null&&!pending&&!requested.rearBusy&&!current.rearBusy
                &&requested.rear>=0&&requested.rear!=(enabled?1:0)&&current.rear==requested.rear
                &&actual==requested.rear&&requested.sampledAt>0&&now>=requested.sampledAt&&now-requested.sampledAt<=2500
                &&current.sampledAt>0&&now>=current.sampledAt&&now-current.sampledAt<=2500;
    }
}
