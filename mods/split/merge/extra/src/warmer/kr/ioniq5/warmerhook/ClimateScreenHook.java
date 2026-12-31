/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import java.lang.ref.WeakReference;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.Proxy;
import kr.ioniq5.warmerui.ClimatePageView;
import kr.ioniq5.warmerui.ClimatePort;
import kr.ioniq5.warmerui.StockNames;

/**
 * Lays the climate screen in the ccNC look over the stock one (CLIMATE button). The stock activity goes on living below it,
 * with everything it does: opening, closing by the button, back, camera, ignition, the menu. Nothing of it is hooked or changed;
 * its page is only made invisible, and visible again when anything of ours fails.
 *
 * The status bar with back, home, menu and the clock is a window of the system program, not part of the page. The window
 * rules of this firmware (PhoneWindowManager.finishPostLayoutPolicyLw) hide it while the front window has FLAG_FULLSCREEN, as
 * the stock home screen does it. The flag alone is used: SYSTEM_UI_FLAG_FULLSCREEN would keep it hidden under the rear camera too.
 * Nobody has to give it back: the next window in front has its own flags. Where it stays, the page is laid out below it.
 */
final class ClimateScreenHook implements Application.ActivityLifecycleCallbacks {
    interface Choice {

        boolean wanted();
        boolean rounded();
        /** For trying it out: the page below the status bar. */
        boolean strip();
    }
    interface Log { void say(String line); }
    private static final String PKG="com.hkmc.telematics.service.apps.climate",AIR_COLOUR="com.hkmc.intent.action.CLIMATE_ARCLN_TYPE_COLOR";
    private static final String PAGES=PKG+".activities.";
    /** One reading for all that the car tells at once. */
    private static final long GATHER_MS=30;
    private final Application app;private final Choice choice;private final Log log;private final StockNames names;
    private final Method manager,addClimate,removeClimate,addSeats,removeSeats;private final Class<?> climateListener,seatListener;private final ClassLoader loader;
    private final Handler main=new Handler(Looper.getMainLooper());
    private boolean installed;private Cover cover;private WeakReference<Activity> refused=new WeakReference<Activity>(null);

    /** Throws when a name of the stock program is not what it is in the two known builds. */
    ClimateScreenHook(Application app,ClassLoader loader,StockNames names,Choice choice,Log log)throws Exception{
        this.app=app;this.loader=loader;this.names=names;this.choice=choice;this.log=log;
        Class<?> type=Class.forName(PKG+".ClimateManager",false,loader);
        climateListener=listener(PKG+".x");seatListener=listener(PKG+".ap");
        manager=type.getDeclaredMethod("c",Context.class);
        if(manager.getReturnType()!=type||!Modifier.isStatic(manager.getModifiers()))throw new NoSuchMethodException("c");
        addClimate=changes(type,"a",climateListener);removeClimate=changes(type,"b",climateListener);
        addSeats=changes(type,"a",seatListener);removeSeats=changes(type,"b",seatListener);
    }
    private Class<?> listener(String name)throws Exception{
        Class<?> c=Class.forName(name,false,loader);
        if(!c.isInterface())throw new ClassNotFoundException(name);
        for(Method m:c.getMethods())if(m.getReturnType()!=Void.TYPE)throw new NoSuchMethodException(m.getName());
        return c;
    }
    private static Method changes(Class<?> type,String name,Class<?> listener)throws Exception{
        Method m=type.getDeclaredMethod(name,listener);
        if(m.getReturnType()!=Boolean.TYPE||Modifier.isStatic(m.getModifiers()))throw new NoSuchMethodException(name);
        return m;
    }
    void install(){if(!installed){installed=true;app.registerActivityLifecycleCallbacks(this);}}
    /** Also the open page becomes the stock one again. */
    void remove(){
        if(installed){installed=false;app.unregisterActivityLifecycleCallbacks(this);}
        Runnable off=new Runnable(){public void run(){if(cover!=null)cover.off("disabled");}};
        if(Looper.myLooper()==Looper.getMainLooper())off.run();else main.post(off);
    }

    private boolean page(Activity a){if(a==null)return false;String n=a.getClass().getName();return n.startsWith(PAGES)&&names.isPage(n.substring(PAGES.length()));}
    @Override public void onActivityCreated(Activity a,Bundle saved){}
    /** After the stock onCreate has built its page and before its window comes up for the first time. */
    @Override public void onActivityStarted(Activity a){
        if(!page(a))return;
        try{
            if(cover!=null&&cover.activity==a){cover.shown();return;}
            if(refused.get()==a||a.isFinishing()||!choice.wanted())return;
            if(cover!=null)cover.off("another");
            Cover next=new Cover(a);
            if(next.on())cover=next;
        }catch(Throwable failure){refused=new WeakReference<Activity>(a);say("failed "+failure.getClass().getSimpleName());}
    }
    @Override public void onActivityResumed(Activity a){}
    @Override public void onActivityPaused(Activity a){if(cover!=null&&cover.activity==a)cover.pause();}
    @Override public void onActivityStopped(Activity a){if(cover!=null&&cover.activity==a)cover.hidden();}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle out){}
    @Override public void onActivityDestroyed(Activity a){if(cover!=null&&cover.activity==a)cover.off(null);}
    private void say(String what){try{log.say("CLIMATE_SCREEN "+what);}catch(Throwable ignored){}}

    /** Our page on one stock activity, and everything that has to be undone for it. */
    private final class Cover implements ClimatePageView.Owner,InvocationHandler {
        final Activity activity;ClimatePageView view;
        private Object owner,climate,seats;private View stock;private int stockWas;private boolean fullscreenWas,flagged,covered,listening,watching,gone,asked,hidden;
        private final Runnable read=new Runnable(){public void run(){asked=false;if(!gone&&!hidden)view.refresh();}};
        private final BroadcastReceiver colour=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){soon();}};
        Cover(Activity a){activity=a;}
        /** False, with everything as it was, when the stock page is the right one. */
        boolean on(){
            try{
                Window window=activity.getWindow();View content=activity.findViewById(android.R.id.content);stock=activity.findViewById(names.pageBg);
                if(!(content instanceof ViewGroup)||stock==null)throw new IllegalStateException("page");
                owner=manager.invoke(null,activity.getApplicationContext());
                view=new ClimatePageView(activity,new ClimatePort(owner,names),this,choice.strip(),choice.rounded());
                if(!view.refresh())return false; // giveUp has undone it
                listening=true;
                climate=Proxy.newProxyInstance(loader,new Class<?>[]{climateListener},this);seats=Proxy.newProxyInstance(loader,new Class<?>[]{seatListener},this);
                if(!(Boolean)addClimate.invoke(owner,climate)||!(Boolean)addSeats.invoke(owner,seats))throw new IllegalStateException("listener");
                app.registerReceiver(colour,new IntentFilter(AIR_COLOUR));watching=true;
                if(!choice.strip()){
                    fullscreenWas=(window.getAttributes().flags&WindowManager.LayoutParams.FLAG_FULLSCREEN)!=0;
                    window.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);flagged=true;
                }

                // an empty band at the top, our page in its narrow form without the menu key). The window itself is the whole screen.
                View whole=choice.strip()?null:window.getDecorView();
                (whole instanceof android.widget.FrameLayout?(ViewGroup)whole:(ViewGroup)content).addView(view,ClimatePageView.whole());
                stockWas=stock.getVisibility();covered=true;stock.setVisibility(View.INVISIBLE);
                say("shown");return true;
            }catch(Throwable failure){
                refused=new WeakReference<Activity>(activity);off("failed "+failure.getClass().getSimpleName());return false;
            }
        }
        void pause(){view.pause();}
        void shown(){hidden=false;view.show(true);}
        void hidden(){hidden=true;view.show(false);}
        /** Everything back, each step also when the one before it failed. why: null when the activity ends anyway. */
        void off(String why){
            if(gone)return;gone=true;if(cover==this)cover=null;main.removeCallbacks(read);
            try{if(view!=null)view.stop();}catch(Throwable ignored){}
            if(listening){
                try{if(climate!=null)removeClimate.invoke(owner,climate);}catch(Throwable ignored){}
                try{if(seats!=null)removeSeats.invoke(owner,seats);}catch(Throwable ignored){}
            }
            if(watching)try{app.unregisterReceiver(colour);}catch(Throwable ignored){}
            try{if(view!=null&&view.getParent() instanceof ViewGroup)((ViewGroup)view.getParent()).removeView(view);}catch(Throwable ignored){}
            try{if(covered)stock.setVisibility(stockWas);}catch(Throwable ignored){}
            if(why!=null&&flagged&&!fullscreenWas)try{activity.getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);}catch(Throwable ignored){}
            if(why!=null)say("stock "+why);
        }
        /** The car's news come one by one and from other threads. */
        private void soon(){
            main.post(new Runnable(){public void run(){
                if(gone||asked)return;
                if(activity.isFinishing()||activity.isDestroyed()){if(activity.isDestroyed())off(null);return;}
                asked=true;main.postDelayed(read,GATHER_MS);
            }});
        }
        @Override public Object invoke(Object proxy,Method m,Object[] a){
            if(m.getDeclaringClass()==Object.class){
                if("equals".equals(m.getName()))return proxy==a[0];
                if("hashCode".equals(m.getName()))return System.identityHashCode(proxy);
                return "ClimateScreen";
            }
            soon();return null;
        }
        @Override public void back(){activity.onBackPressed();}
        @Override public void menu(){activity.openOptionsMenu();}
        @Override public void giveUp(String why){refused=new WeakReference<Activity>(activity);off(why);}
    }
}
