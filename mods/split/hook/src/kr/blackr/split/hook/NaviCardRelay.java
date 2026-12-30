/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * In the navigation, for the split widget's page "내비 안내" (NaviCard): the name of the next crossing, as the navigation tells
 * it to the instrument cluster (NavigationCluster.updateTPCrossroadName; the object's "name"). The turns themselves come by
 * HomeTurnRelay; this one answers the same question (HomeTurnRelay.ASK) to the same asker with one more kind of message,
 * which the home's card does not read. The navigation is only listened to.
 */
final class NaviCardRelay extends MethodHook {
    static final int NAME=10;
    private static final String TAG="CustomSplitNavi";
    private static NaviCardRelay only;
    private String last="";
    private long at;
    private final TurnAskers to=new TurnAskers();
    private int said;
    private NaviCardRelay(){}
    static synchronized void install(final ModContext mod,LoadedApp app){
        if(only!=null||app==null||app.context==null||!HomeTurnRelay.NAVI.equals(app.packageName))return;
        try{
            final NaviCardRelay relay=new NaviCardRelay();
            Class<?> cluster=Class.forName("com.hkmc.cluster.NavigationCluster",false,app.classLoader);
            int i=0;
            for(Method m:cluster.getDeclaredMethods())
                if("updateTPCrossroadName".equals(m.getName())&&m.getParameterTypes().length==1){m.setAccessible(true);Bridge.hookMethod(m,relay);i++;}
            if(i==0){mod.log("navi card: this navigation tells no name of a crossing");return;}
            app.context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
                try{
                    Bundle extras=i.getExtras();IBinder binder=extras==null?null:extras.getBinder(HomeTurnRelay.TO);
                    if(binder==null||!mod.enabled())return;
                    synchronized(relay){relay.to.asked(binder,SystemClock.elapsedRealtime());relay.send();}
                }catch(RuntimeException ignored){}
            }},new IntentFilter(HomeTurnRelay.ASK),HomeTurnRelay.PERMISSION,new Handler(Looper.getMainLooper()));
            only=relay;
        }catch(Exception | LinkageError e){mod.log("navi card: no names from this navigation: "+e);}
    }
    @Override protected void beforeHookedMethod(Param p){
        try{
            Object o=p.args[0];String name="";
            if(o instanceof String)name=(String)o;
            else if(o!=null){Field f=o.getClass().getDeclaredField("name");f.setAccessible(true);Object v=f.get(o);if(v!=null)name=v.toString();}
            name=name.trim();
            synchronized(this){
                at=SystemClock.elapsedRealtime();
                if(name.equals(last))return;
                last=name;
                if(said<40){said++;Log.i(TAG,"crossing: "+(name.isEmpty()?"(none)":name.length()+" letters"));}
                send();
            }
        }catch(ReflectiveOperationException | RuntimeException ignored){}
    }
    private void send(){
        if(to.none())return;
        Bundle data=new Bundle();data.putLong("at",at);data.putString("name",last);
        to.send(NAME,data,SystemClock.elapsedRealtime());
    }
}
