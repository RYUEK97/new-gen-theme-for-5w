/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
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
import java.lang.reflect.Method;
import kr.blackr.split.hook.HomeTurns.Turn;

/**
 * In the navigation: hands the next turns to the map card of the home screen (CcncHome), and only while that card is on the
 * screen: it asks every few seconds and is told of changes until a while after its last question. The navigation itself is only
 * listened to, on its way to the instrument cluster.
 */
final class HomeTurnRelay extends MethodHook {
    static final String NAVI="com.mnsoft.navi",ASK="kr.blackr.customsplit.HOME_TURNS",TO="to",TOGGLE="kr.blackr.customsplit.HOME_TOGGLE";
    /** The theme's own way to the phone's music app, open to the navigation only (StockBtControlBridge, in the split-screen app). */
    private static final String BLUETOOTH="ccnc_media_bt_control_v1";
    /** Only the car's own system programs may ask (the home app is one of them). */
    static final String PERMISSION="android.permission.INJECT_EVENTS";
    static final long ASK_MS=5000,LEASE_MS=12000;
    private static final String TAG="CcncHomeTurns";
    private static HomeTurnRelay only;
    private final Turn[] last=new Turn[HomeTurns.KINDS];
    private final long[] at=new long[HomeTurns.KINDS],since=new long[HomeTurns.KINDS];
    private byte[] list;private int unit,digit,whole=-1;
    private final TurnAskers to=new TurnAskers();
    private HomeTurnRelay(){}
    static synchronized void install(ModContext mod,LoadedApp app){
        if(only!=null||app==null||app.context==null||!NAVI.equals(app.packageName))return;
        try{
            HomeTurnRelay relay=new HomeTurnRelay();
            IntentFilter asked=new IntentFilter(ASK);asked.addAction(TOGGLE);
            app.context.registerReceiver(relay.questions(mod),asked,PERMISSION,new Handler(Looper.getMainLooper()));
            Class<?> cluster=Class.forName("com.hkmc.cluster.NavigationCluster",false,app.classLoader);
            int i=0;
            for(Method m:cluster.getDeclaredMethods()){
                int n=m.getParameterTypes().length;
                String name=m.getName();
                if("updateTBTInfo".equals(name)&&n==9||"updateTBTSubInfo2C".equals(name)&&n==9||"updateTPTurnListNew".equals(name)&&n==1){m.setAccessible(true);Bridge.hookMethod(m,relay);i++;}
            }
            if(i<3)mod.log("home card: this navigation tells "+i+" of 3 parts of a turn");
            only=relay;
        }catch(Exception | LinkageError e){mod.log("home card: no turns from this navigation: "+e);}
    }
    private BroadcastReceiver questions(final ModContext mod){return new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        try{
            if(TOGGLE.equals(i.getAction())){if(mod.enabled())toggle();return;}
            Bundle extras=i.getExtras();IBinder binder=extras==null?null:extras.getBinder(TO);
            if(binder==null||!mod.enabled())return;
            synchronized(HomeTurnRelay.this){
                to.asked(binder,SystemClock.elapsedRealtime());
                for(int k=0;k<last.length;k++)send(k);
            }
        }catch(RuntimeException ignored){}
    }};}
    /** Play or pause on the phone, for the media card. */
    private static void toggle(){
        new Thread(new Runnable(){@Override public void run(){
            LocalSocket s=new LocalSocket();
            try{
                s.connect(new LocalSocketAddress(BLUETOOTH,LocalSocketAddress.Namespace.ABSTRACT));s.setSoTimeout(1000);
                s.getOutputStream().write(1);if(s.getInputStream().read()!=1)Log.w(TAG,"the phone's music app did not hear");
            }catch(Exception e){Log.w(TAG,"no way to the phone's music app",e);}
            finally{try{s.close();}catch(Exception ignored){}}
        }},"home-toggle").start();
    }
    /** On the navigation's own thread, about twice a second while it guides: a comparison, mostly nothing more. */
    @Override protected void beforeHookedMethod(Param p){
        try{
            Object[] a=p.args;int k=a.length==9&&a[2] instanceof Float?HomeTurns.NOW:HomeTurns.NEXT;
            synchronized(this){
                Turn now;
                if(k==HomeTurns.NOW)now=HomeTurns.now((Integer)a[0],(Float)a[2],(Float)a[3],(Integer)a[4],(Integer)a[6]);
                else{
                    if(a.length==1)list=a[0]==null?null:((byte[])a[0]).clone();
                    else{unit=(Integer)a[3];digit=(Integer)a[4];whole=(Integer)a[5];}
                    now=HomeTurns.next(list,unit,digit,whole);
                }
                at[k]=SystemClock.elapsedRealtime();
                if(now==null?last[k]==null:now.equals(last[k]))return;
                last[k]=now;since[k]=at[k];send(k);
                if(Log.isLoggable(TAG,Log.DEBUG))Log.d(TAG,k+" "+now+" kind "+(k==HomeTurns.NOW?String.valueOf(a[0]):list==null||list.length<4?"-":(list[2]&255)+","+(list[3]&255)));
            }
        }catch(RuntimeException ignored){}
    }
    private void send(int k){
        if(to.none())return;
        Bundle data=new Bundle();data.putLong("at",at[k]);data.putLong("since",since[k]);
        if(last[k]!=null){data.putFloat("direction",last[k].direction);data.putString("number",last[k].number);data.putString("unit",last[k].unit);}
        to.send(k,data,SystemClock.elapsedRealtime());
    }
}
