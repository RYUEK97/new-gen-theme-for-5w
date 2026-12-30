/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Parcelable;
import android.os.SystemClock;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;








final class StockStatusTap {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    /** updateXxxSplitStatus → page kind. Only kinds the custom split draws. */
    static final String[][] KINDS={
        {"updateWeatherSplitStatus","weather"},{"updateCalendarSplitStatus","calendar"},{"updateDriveModeSplitStatus","drive_mode"},
        {"updateEvSplitStatus","ev"},{"updateSeatPositionSplitStatus","seat"},{"updateSportsSplitStatus","sports"}};
    private static boolean installed;
    private static Handler worker;
    private static final Map<String,String> sent=new HashMap<String,String>();
    private static final Map<String,Long> sentAt=new HashMap<String,Long>();
    private static final java.util.Set<String> logged=new java.util.HashSet<String>();
    private static final Map<String,Object> providers=new HashMap<String,Object>();
    private static long askedAt;
    /** Asks every known provider for its data, as the stock split does when its page is shown. Every five minutes, and at once when a provider appears. */
    static void ask(){
        if(true)return; // disabled: see StockPanelEntry (it opened the EV charging station screen)
        long now=SystemClock.elapsedRealtime();
        if(askedAt!=0 && now-askedAt<300000)return;
        askedAt=now;
        Object[] all;String[] kinds;
        synchronized(providers){all=providers.values().toArray();kinds=providers.keySet().toArray(new String[0]);}
        for(int i=0;i<all.length;i++){
            try{all[i].getClass().getMethod("onDoCommand",int.class).invoke(all[i],1);}
            catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitStock","ask "+kinds[i]+" failed: "+failure);}
        }
        if(all.length>0 && logged.add("asked"))android.util.Log.i("CustomSplitStock","asked providers: "+java.util.Arrays.toString(kinds));
    }
    /** Last data per kind, kept here (split process) so it can be sent again. */
    private static final Map<String,Bundle> lastData=new HashMap<String,Bundle>();
    /** When the car gave it. Sent along, so that data sent again are as old as they are. */
    private static final Map<String,Long> cameAt=new HashMap<String,Long>();





    static synchronized void replay(final Context context){
        if(context==null)return;
        long now=SystemClock.elapsedRealtime();
        readSports(context,now);
        for(final Map.Entry<String,Bundle> e:lastData.entrySet()){
            Long last=sentAt.get(e.getKey());
            if(last!=null && now-last<120000)continue;
            sentAt.put(e.getKey(),now);
            post(context,e.getKey(),e.getValue(),cameAt.get(e.getKey()));
        }
    }
    private static synchronized Handler worker(){
        if(worker==null){HandlerThread t=new HandlerThread("customsplit-stock-status");t.start();worker=new Handler(t.getLooper());}
        return worker;
    }
    private static void post(final Context context,final String kind,final Bundle data,final long at){
        worker().post(new Runnable(){public void run(){
            StartKnown.keep(context,kind,data,at);   // for the greeting of the next start
            try{Bundle b=new Bundle();b.putString("kind",kind);b.putBundle("data",data);b.putLong("at",at);ConfigGate.call(context,"stock_status",b);}
            catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","send "+kind+" failed: "+failure);}
        }});
    }

    private static boolean hearing;
    /** The calendar's own message to the stock split. It is only heard: the stock split asks for none either. */
    private static void hearCalendar(final Context context){
        if(hearing)return;
        try{
            context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
                try{
                    i.setExtrasClassLoader(context.getClassLoader());
                    Object today=StockSources.today(i.getStringExtra("type"),i.getBooleanExtra("link",true),i.getBooleanExtra("profile_link",true),i.getParcelableArrayListExtra("event"));
                    if(today==StockSources.NONE)forget(context,"calendar");else if(today!=null)capture(context,"calendar",today);
                }catch(RuntimeException | LinkageError failure){android.util.Log.w("CustomSplitStock","calendar message not read: "+failure.getClass().getName());}
            }},new IntentFilter(StockSources.CALENDAR),null,worker());
            hearing=true;
        }catch(RuntimeException | LinkageError failure){android.util.Log.w("CustomSplitStock","calendar not heard: "+failure.getClass().getName());}
    }
    private static long sportsAt;private static String sportsHeld="";private static boolean sportsFailed;
    /** Once a minute what the car's sports service holds; it is taken as news only where it changed. */
    private static void readSports(final Context context,long now){
        if(sportsFailed || sportsAt!=0 && now-sportsAt<60000)return;
        sportsAt=now;
        worker().post(new Runnable(){public void run(){
            try{
                Object info=StockSources.held(context);java.util.Set<String> teams=new java.util.HashSet<String>(),leagues=new java.util.HashSet<String>();
                if(info!=null){StockSources.favourites(context,teams,leagues);keepEvent(context,info,leagues);}
                Bundle games=StockSources.games(info,teams,java.util.TimeZone.getDefault());
                if(games==null){if(!sportsHeld.isEmpty()){sportsHeld="";forget(context,"sports");if(info==null)StartKnown.event(context,null);}return;}
                String held=held(games);if(held.equals(sportsHeld))return;
                sportsHeld=held;take(context,"sports",games,held);
            }catch(ClassNotFoundException | NoSuchMethodException | NoSuchFieldException | LinkageError failure){
                sportsFailed=true;android.util.Log.w("CustomSplitStock","sports service unavailable: "+failure.getClass().getName());
            }catch(Exception failure){if(logged.add("sports failed"))android.util.Log.w("CustomSplitStock","sports not read: "+failure.getClass().getName());}
        }});
    }
    /** Only for the greeting: whatever is wrong with it, the page keeps its games. */
    private static void keepEvent(Context context,Object info,java.util.Set<String> leagues){
        try{StartKnown.event(context,StockSources.event(info,leagues));}
        catch(Exception | LinkageError failure){if(logged.add("event failed"))android.util.Log.w("CustomSplitStock","sports event not read: "+failure.getClass().getName());}
    }
    private static String held(Bundle b){
        StringBuilder s=new StringBuilder();
        for(String k:new java.util.TreeSet<String>(b.keySet())){
            Object v=b.get(k);s.append(k).append('=');
            if(v instanceof List)for(Object o:(List<?>)v)s.append('{').append(held((Bundle)o)).append('}');else s.append(v instanceof Bundle?held((Bundle)v):v);
            s.append(';');
        }
        return s.toString();
    }
    /** What was sent of this kind holds no longer; an empty Bundle is a page that waits. */
    private static synchronized void forget(final Context context,String kind){
        Bundle last=lastData.get(kind);
        if(last!=null && !last.isEmpty())take(context,kind,new Bundle(),"");
        else if(last==null){final String gone=kind;final long now=SystemClock.elapsedRealtime();worker().post(new Runnable(){public void run(){StartKnown.keep(context,gone,new Bundle(),now);}});}   // what an earlier start kept for the greeting
    }

    static boolean install(ClassLoader loader,final Context context){
        if(context!=null)hearCalendar(context);
        if(installed || loader==null || context==null)return installed;
        try{
            Class<?> service=StockShape.get("service",loader);
            if(service==null)return false;
            int hooked=0;
            for(final String[] k:KINDS){
                Method target=null;
                for(Method m:service.getDeclaredMethods())
                    if(m.getName().equals(k[0]) && m.getParameterTypes().length==1 && Parcelable.class.isAssignableFrom(m.getParameterTypes()[0])){target=m;break;}
                if(target==null)continue;
                Bridge.hookMethod(target,new MethodHook(){@Override protected void afterHookedMethod(Param p){
                    try{if(p.args!=null && p.args.length==1 && p.args[0]!=null)capture(context,k[1],p.args[0]);}
                    catch(RuntimeException | LinkageError | OutOfMemoryError ignored){}
                }});
                hooked++;
            }

            // them with onDoCommand(1), which it does when its own page is shown. So the pages here stayed empty until
            // the stock screen had been opened once. The listeners the providers register are kept, and asked directly.
            int listening=0;
            for(final Method m:service.getDeclaredMethods()){
                final String n=m.getName();
                if(!n.startsWith("register") || !n.contains("Split") || m.getParameterTypes().length!=1)continue;
                final String kind=n.contains("Weather")?"weather":n.contains("Sports")?"sports":n.contains("DriveMode")?"drive_mode"
                        :n.contains("SeatPosition")?"seat":n.contains("Calendar")?"calendar":(n.contains("EvSplit")||n.contains("HevSplit")||n.contains("PhevSplit"))?"ev":null;
                if(kind==null)continue;
                Bridge.hookMethod(m,new MethodHook(){@Override protected void afterHookedMethod(Param p){
                    try{if(p.args!=null && p.args.length==1 && p.args[0]!=null){synchronized(providers){providers.put(kind,p.args[0]);}askedAt=0;
                        android.util.Log.i("CustomSplitStock","provider registered: "+kind);}}
                    catch(RuntimeException | LinkageError ignored){}
                }});
                listening++;
            }
            android.util.Log.i("CustomSplitStock","provider register hooks="+listening);
            installed=hooked>0;
            android.util.Log.i("CustomSplitStock","stock status hooks="+hooked);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitStock","stock status unavailable: "+failure);}
        return installed;
    }

    private static void capture(Context context,String kind,Object status){
        StringBuilder signature=new StringBuilder();
        Bundle data=toBundle(status,0,signature);
        // SportsSplitStatus loses its games on the way between two apps: an empty list there does not say that there are none.
        if("sports".equals(kind)){ArrayList<Bundle> games=data.getParcelableArrayList("sportsInfoDataArray");if(games==null || games.isEmpty())return;}
        take(context,kind,data,signature.toString());
    }
    private static synchronized void take(Context context,String kind,Bundle data,String sig){
        long now=SystemClock.elapsedRealtime();Long last=sentAt.get(kind);

        boolean first=logged.add(kind);
        if(first||!sig.equals(sent.get(kind)))android.util.Log.i("CustomSplitStock",(first?"first ":"data ")+kind+": length "+sig.length());
        cameAt.put(kind,now);
        if(sig.equals(sent.get(kind)) && last!=null && now-last<60000){lastData.put(kind,data);return;}
        sent.put(kind,sig);sentAt.put(kind,now);lastData.put(kind,data);
        post(context,kind,data,now);
    }

    /** Fields of a stock status object as a Bundle (strings, numbers, lists, nested objects, small pictures). */
    static Bundle toBundle(Object o,int depth,StringBuilder sig){
        Bundle b=new Bundle();
        if(o==null || depth>4)return b;
        for(Class<?> c=o.getClass();c!=null && c!=Object.class;c=c.getSuperclass()){
            for(Field f:c.getDeclaredFields()){
                if(Modifier.isStatic(f.getModifiers()) || f.isSynthetic())continue;
                String name=f.getName();if(b.containsKey(name))continue;
                Object v;
                try{f.setAccessible(true);v=f.get(o);}catch(Exception e){continue;}
                put(b,name,v,depth,sig);
            }
        }
        return b;
    }
    private static void put(Bundle b,String name,Object v,int depth,StringBuilder sig){
        if(v==null)return;
        if(v instanceof String){b.putString(name,(String)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Integer){b.putInt(name,(Integer)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Long){b.putLong(name,(Long)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Double){b.putDouble(name,(Double)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Float){b.putDouble(name,((Float)v).doubleValue());sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof Boolean){b.putBoolean(name,(Boolean)v);sig.append(name).append('=').append(v).append(';');}
        else if(v instanceof int[]){b.putIntArray(name,(int[])v);sig.append(name).append('=').append(java.util.Arrays.toString((int[])v)).append(';');}
        else if(v instanceof java.util.Date){b.putLong(name,((java.util.Date)v).getTime());sig.append(name).append('=').append(((java.util.Date)v).getTime()).append(';');}
        else if(v instanceof Bitmap){
            Bitmap bmp=(Bitmap)v;
            if(!bmp.isRecycled() && bmp.getWidth()>0 && bmp.getHeight()>0){
                int w=bmp.getWidth(),h=bmp.getHeight(),s=Math.max(w,h);
                b.putParcelable(name,s>96?Bitmap.createScaledBitmap(bmp,Math.max(1,w*96/s),Math.max(1,h*96/s),true):bmp);
                sig.append(name).append("=bmp").append(w).append('x').append(h).append(';');
            }
        }
        else if(v instanceof List){
            if(depth>=4)return;
            ArrayList<Bundle> items=new ArrayList<Bundle>();
            sig.append(name).append("=[");
            int n=0;for(Object item:(List<?>)v){if(n++>=12)break;
                if(item instanceof String){Bundle s=new Bundle();s.putString("value",(String)item);items.add(s);sig.append(item).append(',');}
                else items.add(toBundle(item,depth+1,sig));}
            sig.append("];");
            b.putParcelableArrayList(name,items);
        }
        else if(depth<4 && !(v instanceof Context) && v.getClass().getName().startsWith("com.hkmc.")){
            sig.append(name).append("={");b.putBundle(name,toBundle(v,depth+1,sig));sig.append("};");
        }
    }
}
