/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.os.Bundle;
import android.os.Parcelable;
import android.os.SystemClock;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import kr.blackr.split.core.GreetingLine;







final class StartKnown {
    private static final File DIR=new File("/data/data/com.android.systemui/files");
    private static final String NAME="new-gen-theme-greeting-";
    private static final long CLOCK=1577836800000L;   // before 2020: the car does not know the time yet
    private static final Map<String,Long> kept=new HashMap<String,Long>();
    private StartKnown(){}

    // ---- in the split process, on its worker ----
    /** came: when the car gave it (elapsedRealtime). Called again with the same: nothing is done. */
    static void keep(Context c,String kind,Bundle data,long came){
        try{
            if(!"weather".equals(kind)&&!"calendar".equals(kind)&&!"sports".equals(kind))return;
            firmware();
            Long had=kept.get(kind);if(had!=null&&had==came)return;
            long given=System.currentTimeMillis()-Math.max(0,SystemClock.elapsedRealtime()-came);
            boolean none=data.keySet().isEmpty();if(given<CLOCK&&!none)return;   // it comes again
            String text="weather".equals(kind)?weather(data,given):"calendar".equals(kind)?calendar(data,given):sports(data,given);
            String name=kind;
            if(!"weather".equals(kind)){int who=driver(c);if(who!=1&&who!=2)return;name=kind+who;}
            put(name,text);
            kept.put(kind,came);
        }catch(Exception | LinkageError failed){android.util.Log.w("CustomSplitStock","not kept for the greeting: "+kind+" "+failed.getClass().getName());}
    }
    /** A World Cup, Olympic or golf event with a result; null while there is none. */
    static void event(Context c,String name){
        try{
            firmware();
            long now=System.currentTimeMillis();int who=driver(c);
            if(now>=CLOCK&&(who==1||who==2))put("event"+who,name==null||name.isEmpty()?null:now+";"+name.replace('\n',' '));
        }catch(Exception | LinkageError failed){android.util.Log.w("CustomSplitStock","not kept for the greeting: event "+failed.getClass().getName());}
    }
    private static boolean firmwareSeen;
    /** Which firmware the head unit has, and since when: SystemUI often greets before the car knows the time, so it is written here. */
    private static void firmware()throws java.io.IOException{
        long now=System.currentTimeMillis();if(firmwareSeen||now<CLOCK)return;
        String text=GreetingLine.firmware(read("firmware"),android.os.Build.VERSION.INCREMENTAL,now);
        if(text!=null)put("firmware",text);firmwareSeen=true;
    }
    private static void put(String name,String text)throws java.io.IOException{
        File f=new File(DIR,NAME+name);String had=read(name);
        if(text==null){f.delete();return;}
        if(!anew(name,had,text))return;
        DIR.mkdirs();File fresh=new File(DIR,NAME+name+".new");
        FileOutputStream out=new FileOutputStream(fresh);try{out.write(text.getBytes("UTF-8"));}finally{out.close();}
        fresh.setReadable(false,false);fresh.setReadable(true,true);
        if(!fresh.renameTo(f))fresh.delete();
    }
    /** The same game or event as before did not come anew: it keeps the time it came first. */
    static boolean anew(String name,String had,String text){
        return had==null||!(name.startsWith("sports")||name.startsWith("event")?news(text).equals(news(had)):text.equals(had));
    }
    private static String news(String text){return text.substring(text.indexOf(';')+1);}
    private static Object people;
    /** Events and teams belong to one driver, 1 or 2; the guest (0) has none that another one may see. */
    private static int driver(Context c)throws Exception{
        Class<?> p=Class.forName("com.hkmc.userprofile.UserProfileManager",false,c.getClassLoader());
        if(people==null)people=p.getConstructor(Context.class).newInstance(c);
        return ((Number)p.getMethod("getUserType").invoke(people)).intValue();
    }
    private static List<Bundle> list(Bundle b,String key){
        List<Bundle> out=new ArrayList<Bundle>();ArrayList<Parcelable> raw=b==null?null:b.getParcelableArrayList(key);
        if(raw!=null)for(Parcelable p:raw)if(p instanceof Bundle)out.add((Bundle)p);
        return out;
    }
    private static Bundle first(Bundle b,String key){List<Bundle> l=list(b,key);return l.isEmpty()?null:l.get(0);}
    static String weather(Bundle d,long given){
        // The place the car is at comes first, as StockCards has it.
        Bundle main=first(d,"mReadAndSaveWeatherInfoMainList");
        given=heard(main,given);
        if(main!=null&&!main.containsKey("mReadAndSavePresentWeatherInfoList")){Bundle inner=first(main,"mReadAndSaveWeatherInfoList");if(inner!=null)main=inner;}
        List<Bundle> hours=list(main,"mReadAndSavePresentWeatherInfoList"),days=list(main,"mReadAndSaveForecastWeatherInfoList");
        if(hours.isEmpty()&&days.isEmpty())return null;
        Bundle now=hours.isEmpty()?null:hours.get(0);
        StringBuilder s=new StringBuilder().append(given).append(';').append(now==null||now.getInt("unit",0)==1?"":GreetingLine.exact(now.getDouble("value",999)));
        // The hours come as 0, 3, 6 and so on from now, the same ones the ccNC asks.
        for(int i=0;i<hours.size();i++){
            Bundle b=hours.get(i);int ahead=b.getInt("indexTime",i*3),icon=b.getInt("icon",0),air=Math.max(air(b,"findDust"),air(b,"ultrafineParticle"));
            if(ahead>=0&&ahead<=6)s.append(';').append(ahead).append(',').append(icon>0?icon:"").append(',').append(air>0?air:"");
        }
        for(int i=0;i<days.size()&&i<3;i++){
            Bundle b=days.get(i);String when=b.getString("weatherTime");int icon=b.getInt("icon",0);
            if(when==null||!when.matches("\\d{8}.*"))continue;
            s.append(';').append(when,0,8).append(',').append(icon>0?icon:"").append(',').append(b.getInt("unitMaxTemp",0)==1?"":GreetingLine.exact(b.getDouble("valueMaxTemp",999)))
                    .append(',').append(b.getInt("unitMinTemp",0)==1?"":GreetingLine.exact(b.getDouble("valueMinTemp",999)));
        }
        return s.toString();
    }
    /** The car keeps its weather too and may hand on what it heard long ago: its own time then, "20261224191517" by the clock on the wall. It only ever makes the news older. */
    private static long heard(Bundle main,long given){
        String when=main==null?null:main.getString("updatedTime");if(when==null||!when.matches("20\\d{12}"))return given;
        try{long at=new SimpleDateFormat("yyyyMMddHHmmss",Locale.US).parse(when).getTime();return at>0&&at<given?at:given;}catch(java.text.ParseException none){return given;}
    }
    private static int air(Bundle b,String key){int a=b.getInt(key,0);return a>=1&&a<=4?a:0;}
    static String calendar(Bundle d,long given){
        StringBuilder s=new StringBuilder();
        for(Bundle e:list(d,"events"))if(!e.containsKey("enableEvent")||e.getBoolean("enableEvent"))s.append(s.length()==0?"":",").append(GreetingLine.minute(e.getString("start")));
        return s.length()==0?null:given+";"+s;
    }
    /** The last game of a chosen team that is over; null while there is none. */
    static String sports(Bundle d,long given)throws java.text.ParseException{
        String best=null;long last=0;
        List<Bundle> games=list(d,"sportsInfoDataArray");Bundle newest=d.getBundle("newestOver");if(newest!=null)games.add(newest);
        for(Bundle g:games){
            String when=g.getString("startTime");boolean home=g.getBoolean("homeTeamChecked"),away=g.getBoolean("awayTeamChecked");
            if(g.getInt("playState",0)!=3||!home&&!away||when==null||!when.matches("\\d{14}"))continue;   // with both chosen the first one is ours
            int own,other;
            try{own=Integer.parseInt(g.getString(home?"homeScore":"awayScore"));other=Integer.parseInt(g.getString(home?"awayScore":"homeScore"));}catch(NumberFormatException none){continue;}
            SimpleDateFormat f=new SimpleDateFormat("yyyyMMddHHmmss",Locale.US);f.setTimeZone(TimeZone.getTimeZone("UTC"));long at=f.parse(when).getTime();
            String team=g.getString(home?"homeTeamName":"awayTeamName");
            if(at<=last||team==null)continue;
            last=at;best=given+";"+at+";"+(own>other?GreetingLine.WON:own<other?GreetingLine.LOST:GreetingLine.DRAWN)+";"+team.replace('\n',' ');
        }
        return best;
    }

    // ---- in SystemUI, beside its main thread ----
    /** For the guest, driver 1 and driver 2. */
    static GreetingLine.Known[] read(){
        GreetingLine.Known[] all=new GreetingLine.Known[3];String weather=read("weather");long update=GreetingLine.update(read("firmware"),android.os.Build.VERSION.INCREMENTAL);
        for(int who=0;who<3;who++){
            GreetingLine.Known k=all[who]=new GreetingLine.Known();k.weather=weather;k.update=update;
            if(who>0){k.calendar=read("calendar"+who);k.sports=read("sports"+who);k.event=read("event"+who);}
        }
        return all;
    }
    private static String read(String kind){
        File f=new File(DIR,NAME+kind);if(!f.isFile()||f.length()>2000)return null;
        try{
            FileInputStream in=new FileInputStream(f);
            try{byte[] b=new byte[2000];int n=0,r;while(n<b.length&&(r=in.read(b,n,b.length-n))>0)n+=r;return new String(b,0,n,"UTF-8");}finally{in.close();}
        }catch(java.io.IOException none){return null;}
    }
    private static final String NOTICES="content://com.hkmc.telematics.apps.Notification.db.NotificationDB/notification";
    /**
     * When the newest notice of the maker that nobody has opened yet was written, -1 for none, 0 for a time not known. From the
     * stock's own list (read: 1 opened, 0 announced, -1 not yet; popupTime 2: kept for the moment the car is switched off, which
     * the ccNC leaves out too). Neither title nor text is asked for. The list's program may end while it is asked: only the
     * unstable way does not take SystemUI with it.
     */
    static long notice(Context c){
        if(secure(c))return -1;
        android.content.ContentProviderClient list=null;android.database.Cursor q=null;
        try{
            android.net.Uri at=android.net.Uri.parse(NOTICES);list=c.getContentResolver().acquireUnstableContentProviderClient(at);
            q=list==null?null:list.query(at,new String[]{"utc"},"read<>1 AND (popupTime IS NULL OR popupTime<>2)",null,"utc DESC");
            return q==null||!q.moveToFirst()?-1:written(q.getString(0));
        }catch(Exception | LinkageError none){return -1;}
        finally{
            try{if(q!=null)q.close();}catch(RuntimeException ignored){}
            try{if(list!=null)list.release();}catch(RuntimeException ignored){}
        }
    }

    private static boolean secure(Context c){
        try{return !Boolean.FALSE.equals(Class.forName("com.hkmc.Feature",false,c.getClassLoader()).getMethod("hasFeature",String.class).invoke(null,"com.hkmc.software.security.unece"));}
        catch(Exception | LinkageError unknown){return true;}
    }
    static long written(String utc)throws java.text.ParseException{
        if(utc==null||!utc.matches("20\\d{12}"))return 0;
        SimpleDateFormat f=new SimpleDateFormat("yyyyMMddHHmmss",Locale.US);f.setTimeZone(TimeZone.getTimeZone("UTC"));return f.parse(utc).getTime();
    }
    /**
     * The car's own thermometer, from the climate service in the head unit as StockClimateFeed reads it: that gives it to a new
     * listener by itself, a moment later, and the listener is taken away again. Only once the service has heard everything from the
     * car: before that a new listener makes it ask the car anew (DATCService.registerDATCListener).
     */
    static double outside(Context c){
        Object manager=null,listener=null;Class<?> type=null;
        try{
            ClassLoader in=c.getClassLoader();Class<?> vehicle=Class.forName("com.hkmc.VehicleInfoManager",true,in);type=Class.forName("com.hkmc.datc.DATCListener",true,in);
            manager=vehicle.getMethod("getService",String.class).invoke(vehicle.getMethod("getInstance",Context.class).invoke(null,c),vehicle.getField("DATC_SERVICE").get(null));
            if(manager==null||!Boolean.TRUE.equals(manager.getClass().getMethod("isSetAllDatcResp").invoke(manager)))return Double.NaN;
            java.lang.reflect.Field f=manager.getClass().getDeclaredField("mDatcStatus");f.setAccessible(true);
            Object one=type.newInstance();manager.getClass().getMethod("addDATCListener",type).invoke(manager,one);listener=one;
            for(int i=0;i<12;i++){
                Object s=f.get(manager);
                // 65535: a number; everything else is off, not there or a broken sensor (DATCConstants.TemperatureDisplayState).
                if(s!=null&&((Number)s.getClass().getMethod("getAmbientTempStateC").invoke(s)).intValue()==65535){
                    double t=((Number)s.getClass().getMethod("getAmbientTempC").invoke(s)).doubleValue();return t>-40&&t<60?t:Double.NaN;
                }
                Thread.sleep(50);
            }
        }catch(Exception | LinkageError none){}
        finally{if(listener!=null)try{manager.getClass().getMethod("removeDATCListener",type).invoke(manager,listener);}catch(Exception | LinkageError ignored){}}
        return Double.NaN;
    }
}
