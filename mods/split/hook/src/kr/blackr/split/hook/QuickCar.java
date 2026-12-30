/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;






final class QuickCar {
    static final int VOICE=3,EFFECT=69;                    // com.hkmc.media.StreamType NAVI and NAVI_SOUNDEFFECT
    /** While the rear seats sleep the stock holds every sound at 7. */
    private static final int MOST=45,SLEEPING=7;
    static final class State implements Cloneable{
        boolean light,auto=true,voiceThere,effectThere,rearThere,rear,screen;
        int least=1,bright=50,voice,effect;

        int most(){return MOST;}
        /** What can be set now. */
        int cap(){return rear?SLEEPING:MOST;}
        State copy(){try{return (State)clone();}catch(CloneNotSupportedException never){throw new AssertionError(never);}}
    }
    private final Context context;
    private final Handler worker;
    private final SharedPreferences kept;
    private Object audio,video,power,profile;
    private Boolean twoWay;

    QuickCar(Context context,Looper worker){
        this.context=context;this.worker=new Handler(worker);
        kept=context.getSharedPreferences("quick-control",Context.MODE_PRIVATE);
    }
    void post(Runnable work){worker.post(work);}

    // --- reading, on the worker
    State read(){
        State s=new State();
        try{s.voice=whole(call(audio(),"getVolume",VOICE));s.voiceThere=s.voice>=0;}catch(Exception | LinkageError missing){told("voice",missing);}
        try{s.effect=whole(call(audio(),"getVolume",EFFECT));s.effectThere=s.effect>=0;}catch(Exception | LinkageError missing){told("effect",missing);}
        try{s.rear=whole(call(audio(),"getRearSleepMode"))==1;s.rearThere=feature("com.hkmc.software.rear.sleep");}catch(Exception | LinkageError missing){told("rear",missing);}
        try{
            // As the stock's own screen of the display settings: the service has the word; the kept value only when it says nothing.
            int now=whole(twoWay()?call(video(),"getNewBrightnessSettingOption"):call(video(),"getDim"));
            if(twoWay()?now<1:now<0)now=Settings.System.getInt(context.getContentResolver(),(twoWay()?"setting_option_information":"dim_information")+driver(),twoWay()?1:0);
            s.auto=twoWay()?now!=2:now==0;
            if(!twoWay())s.least=Math.max(1,Math.min(50,whole(call(video(),"getMinManualBrightLevel"))/10));
            s.bright=Math.max(s.least,Math.min(100,Settings.System.getInt(context.getContentResolver(),(twoWay()?"user_bright":"manual_bright")+driver(),50)));
            s.light=true;
        }catch(Exception | LinkageError missing){told("brightness",missing);}
        try{power();s.screen=true;}catch(Exception | LinkageError missing){told("screen",missing);}
        return s;
    }

    // --- doing, from any thread
    void screenOff(){run("screen off",new Work(){public void run() throws Exception{call(power(),"setScreenOn",false);}});}
    void auto(final boolean on,final int bright){run("auto",new Work(){public void run() throws Exception{
        // The stock's display settings read these back; without them the car would go on with its old values at the next driver change.
        if(twoWay()){
            call(video(),"setNewBrightnessSettingOption",on?1:2);
            Settings.System.putInt(context.getContentResolver(),"setting_option_information"+driver(),on?1:2);
        }else{
            call(video(),"setDim",on?0:3);
            Settings.System.putInt(context.getContentResolver(),"dim_information"+driver(),on?0:3);
        }
        if(!on)light(bright);
        context.sendBroadcast(new Intent("com.hkmc.display.action.MODIFIED_BLF"));
    }});}
    /** last: the finger has left the bar, so that the value is kept as well. */
    void bright(final int value,final boolean last){latest(0,value,last);}
    void volume(int type,int value,boolean last){latest(type==VOICE?1:2,value,last);}
    void rear(final boolean on){run("rear",new Work(){public void run(){
        context.sendBroadcast(new Intent("com.hkmc.mobis.quiet.action.MODE_ONOFF").putExtra("MODE",on?1:0));
    }});}
    /** Silent and back. The stock's own mute is out of reach from here, so the volume goes to 0 and the one before is kept. */
    int silence(int type,int now){
        String key="before-"+type;
        if(now>0){kept.edit().putInt(key,now).apply();return 0;}
        return kept.getInt(key,15);
    }

    private void light(int value) throws Exception{
        call(video(),twoWay()?"setUserBrightness":"setManualBrightness",value*10);
        Settings.System.putInt(context.getContentResolver(),(twoWay()?"user_bright":"manual_bright")+driver(),value);
    }
    /** A finger on a bar gives many values: only the newest one goes out, at most every 40 ms. */
    private final int[] want={-1,-1,-1};
    private final boolean[] due=new boolean[3],save=new boolean[3];
    private final long[] sent=new long[3];
    private void latest(final int which,int value,boolean last){
        synchronized(want){
            want[which]=value;save[which]|=last;
            if(due[which])return;
            due[which]=true;
        }
        worker.postDelayed(new Runnable(){public void run(){
            final int now;final boolean keep;
            synchronized(want){now=want[which];keep=save[which];save[which]=false;due[which]=false;}
            sent[which]=SystemClock.uptimeMillis();
            QuickCar.this.now("bar "+which,new Work(){public void run() throws Exception{
                if(which!=0){call(audio(),"setVolume",which==1?VOICE:EFFECT,now,0);return;}   // 0: without the stock's volume line
                if(!keep){call(video(),twoWay()?"setUserBrightness":"setManualBrightness",now*10);return;}
                light(now);context.sendBroadcast(new Intent("com.hkmc.display.action.MODIFIED_BLF"));
            }});
        }},Math.max(0,40-(SystemClock.uptimeMillis()-sent[which])));
    }

    // --- the services
    private interface Work{void run() throws Exception;}
    private void run(final String what,final Work work){worker.post(new Runnable(){public void run(){now(what,work);}});}
    private void now(String what,Work work){try{work.run();}catch(Exception | LinkageError failure){told(what,failure);}}
    private static void told(String what,Throwable why){android.util.Log.w("CcncQuick",what+": "+(why instanceof InvocationTargetException?why.getCause():why));}
    private Object made(String name) throws ReflectiveOperationException{
        return Class.forName(name,false,context.getClassLoader()).getConstructor(Context.class).newInstance(context);
    }
    private Object audio() throws ReflectiveOperationException{return audio!=null?audio:(audio=made("com.hkmc.media.MicomAudioManager"));}
    private Object video() throws ReflectiveOperationException{return video!=null?video:(video=made("com.hkmc.setup.VideoSetupManager"));}
    private Object power() throws ReflectiveOperationException{return power!=null?power:(power=made("com.hkmc.power.MicomPowerManager"));}
    /** The newer light sensor keeps its values under other names. */
    private boolean twoWay() throws ReflectiveOperationException{
        if(twoWay==null)twoWay=Boolean.TRUE.equals(call(video(),"isNewLightSensorOn"));
        return twoWay;
    }
    /** The stock keeps these values per driver: _dr1, _dr2, none for the guest. */
    private String driver(){
        try{
            if(profile==null)profile=made("com.hkmc.userprofile.UserProfileManager");
            int who=whole(call(profile,"getUserType"));return who==1?"_dr1":who==2?"_dr2":"";
        }catch(Exception | LinkageError missing){
            int who=Settings.System.getInt(context.getContentResolver(),"user_profile_driver",0);return who==1?"_dr1":who==2?"_dr2":"";
        }
    }
    private boolean feature(String name){
        try{return Boolean.TRUE.equals(Class.forName("com.hkmc.Feature",false,context.getClassLoader()).getMethod("hasFeature",String.class).invoke(null,name));}
        catch(Exception | LinkageError missing){return context.getPackageManager().hasSystemFeature(name);}
    }
    private static int whole(Object value){return value instanceof Integer?(Integer)value:-1;}
    private static Object call(Object on,String name,Object... with) throws ReflectiveOperationException{
        search:for(Method m:on.getClass().getMethods()){
            Class<?>[] p=m.getParameterTypes();
            if(p.length!=with.length || !m.getName().equals(name))continue;
            for(int i=0;i<p.length;i++)if(p[i]!=(with[i] instanceof Boolean?boolean.class:int.class))continue search;
            return m.invoke(on,with);
        }
        throw new NoSuchMethodException(on.getClass().getName()+"."+name);
    }
}
