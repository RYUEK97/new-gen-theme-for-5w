/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import kr.ioniq5.warmerui.ClimateOsd;







final class ClimateOsdHook implements Application.ActivityLifecycleCallbacks,ClimateOsd.Rules,ClimateOsd.Worker {
    private static final String PKG="com.hkmc.telematics.service.apps.climate";
    private final ModContext mod;private final Application app;private final Context context;private final CandidateBackend base;private final ClimateModeObserver options;private final AsyncUiOpener ui;
    private final Method status;private final Field manager;private final ClimateOsd osd;private final Handler main=new Handler(Looper.getMainLooper());
    private volatile Object owner;private volatile boolean asked;private int front;private Handler worker;
    /** The stock program's word for its own bar, and the flag for "the climate keys were used" (1, 2, 3, 15 and 35 are air cleaning and such). */
    static final String USED="com.hkmc.intent.action.CLIMATE_OSD";static final int USED_KEYS=6;
    private volatile Object last;private Field service,held;private boolean searched;
    ClimateOsdHook(ModContext mod,LoadedApp app,CandidateBackend base,ClimateModeObserver options,AsyncUiOpener ui)throws Exception{
        this.mod=mod;this.context=app.context;this.base=base;this.options=options;this.ui=ui;this.app=(Application)app.context.getApplicationContext();
        Class<?> listener=Class.forName(PKG+".m",false,app.classLoader),values=Class.forName("com.hkmc.datc.DatcStatus",false,app.classLoader);
        if(!"com.hkmc.datc.DATCListener".equals(listener.getSuperclass().getName()))throw new ClassNotFoundException("m");
        status=listener.getDeclaredMethod("onDatcStatus",values);
        if(status.getReturnType()!=Void.TYPE||Modifier.isStatic(status.getModifiers()))throw new NoSuchMethodException("onDatcStatus");
        Field found=null;for(Field f:listener.getDeclaredFields())if(f.getType().getName().equals(PKG+".ClimateManager")){if(found!=null)throw new NoSuchFieldException("manager");found=f;}
        if(found==null)throw new NoSuchFieldException("manager");
        found.setAccessible(true);manager=found;osd=new ClimateOsd(context,this,this);
    }
    /** Once, from any thread. */
    void install(){
        if(asked)return;asked=true;
        main.post(new Runnable(){public void run(){
            try{
                app.registerActivityLifecycleCallbacks(ClimateOsdHook.this);
                Bridge.hookMethod(status,new MethodHook(){protected void afterHookedMethod(Param p){
                    if(p.getThrowable()!=null||p.args==null||p.args.length!=1||p.args[0]==null)return;
                    try{owner=manager.get(p.thisObject);last=p.args[0];osd.status(p.args[0]);}
                    catch(Throwable failure){osd.hide();}
                }});
                app.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context c,Intent said){
                    try{if(said!=null&&said.getIntExtra("OSD_FLAG",-1)==USED_KEYS)osd.used();}catch(Throwable failure){osd.hide();}
                }},new IntentFilter(USED));
                osd.prime();
                mod.log("CLIMATE_BAND ready");
            }catch(Throwable unavailable){mod.log("CLIMATE_BAND unavailable="+unavailable.getClass().getSimpleName());}
        }});
    }
    void hide(){main.post(new Runnable(){public void run(){osd.hide();}});}

    @Override public boolean wanted(){return mod.enabled()&&options.osd();}
    @Override public boolean rounded(){return options.rounded();}
    @Override public boolean covered(){return front>0||ui.showing();}
    @Override public boolean free(){
        Bundle said=ConfigGate.call(context,"climate_display",null);
        return said!=null&&base.free(owner());
    }
    /** The stock program's own manager; before the first status, from the place where the program keeps the only one. */
    private Object owner(){
        Object known=owner;if(known!=null)return known;
        try{
            Class<?> type=manager.getType();Field only=null;
            for(Field f:type.getDeclaredFields())if(Modifier.isStatic(f.getModifiers())&&f.getType()==type){if(only!=null)return null;only=f;}
            if(only==null)return null;
            only.setAccessible(true);known=only.get(null);if(known!=null)owner=known;
        }catch(Throwable unavailable){}
        return known;
    }
    /** The car's manager of the stock program keeps one status and writes every temperature into it (DATCManager.mDatcStatus). */
    @Override public Object latest(){
        try{
            Object from=owner();
            if(from!=null&&!searched){
                searched=true;
                for(Field f:from.getClass().getDeclaredFields())if("com.hkmc.datc.DATCManager".equals(f.getType().getName())){
                    Field status=f.getType().getDeclaredField("mDatcStatus");
                    if("com.hkmc.datc.DatcStatus".equals(status.getType().getName())){f.setAccessible(true);status.setAccessible(true);service=f;held=status;}
                    break;
                }
            }
            if(from!=null&&held!=null){Object car=service.get(from),status=car==null?null:held.get(car);if(status!=null)return status;}
        }catch(Throwable unavailable){}
        return last;
    }
    @Override public void run(Runnable job){
        if(worker==null){HandlerThread thread=new HandlerThread("climate-band");thread.start();worker=new Handler(thread.getLooper());}
        worker.post(job);
    }
    /** Any page of the climate program in front shows the same values. */
    @Override public void onActivityResumed(Activity a){front++;osd.hide();}
    @Override public void onActivityPaused(Activity a){front=Math.max(0,front-1);}
    @Override public void onActivityCreated(Activity a,Bundle saved){}
    @Override public void onActivityStarted(Activity a){}
    @Override public void onActivityStopped(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle out){}
    @Override public void onActivityDestroyed(Activity a){}
}
