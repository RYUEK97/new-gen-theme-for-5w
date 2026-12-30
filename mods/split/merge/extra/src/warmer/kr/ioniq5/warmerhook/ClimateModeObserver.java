/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;

/**
 * Reads the split application's display choice off the climate UI thread: once, then when that application says it has
 * another one (PanelConfigProvider.DISPLAY_URI, also at every start of its process). A question that failed is asked again
 * after a second, as before; without any word it is asked once a minute, and once a second when listening is not possible.
 */
final class ClimateModeObserver {
    interface Listener { void changed(); }
    /** Told now and then while the band is switched on, not on the main thread. */
    volatile Runnable band;
    private static final Uri CONFIG=ConfigLink.CONFIG,CHANGED=Uri.withAppendedPath(CONFIG,"climate-display");
    static final long RETRY_MS=1000,SAFETY_MS=60000;
    private final Context context;private final Listener listener;
    private HandlerThread thread;private Handler handler;private long generation;private ContentObserver observer;private Runnable ask;
    private volatile String mode;private volatile boolean page,ccnc,rounded=true,screen,osd;
    ClimateModeObserver(Context context,Listener listener){this.context=context;this.listener=listener;}
    String mode(){return mode;}
    boolean page(){return page;}
    /** The split's style is ccNC: only then a climate part of the car's own programs looks otherwise than before. False without an answer. */
    boolean ccnc(){return ccnc;}
    /** Rounded corners, as chosen for the split. */
    boolean rounded(){return rounded;}
    /** The climate screen in the ccNC look, and the band for a turned temperature or fan; never in another style. */
    boolean screen(){return ccnc&&screen;}
    boolean osd(){return ccnc&&osd;}
    boolean allScreens(){return page||"popup".equals(mode)||"split".equals(mode);}
    synchronized void start(){
        if(thread!=null)return;
        final long epoch=++generation;
        thread=new HandlerThread("climate-display-config");thread.start();handler=new Handler(thread.getLooper());
        final Runnable question=ask=new Runnable(){public void run(){poll(epoch);}};final Handler target=handler;
        observer=new ContentObserver(handler){@Override public void onChange(boolean selfChange){target.removeCallbacks(question);target.post(question);}};
        // First listen, then ask: a change in between is not lost.
        try{context.getContentResolver().registerContentObserver(CHANGED,false,observer);}catch(RuntimeException unavailable){observer=null;}
        handler.post(question);
    }
    synchronized void stop(){
        generation++;
        if(observer!=null)try{context.getContentResolver().unregisterContentObserver(observer);}catch(RuntimeException ignored){}
        if(thread!=null)thread.quit();handler=null;thread=null;observer=null;ask=null;looks(null);set(null,false);
    }
    /** Read when something opens, so a change of these alone is told to nobody. */
    private void looks(Bundle b){ccnc=b!=null&&b.getBoolean("ccnc",false);rounded=b==null||b.getBoolean("rounded",true);screen=b!=null&&b.getBoolean("screen",false);osd=b!=null&&b.getBoolean("osd",false);}
    private void set(String next,boolean nextPage){
        boolean changed=(mode==null?next!=null:!mode.equals(next))||page!=nextPage;
        mode=next;page=nextPage;
        if(changed&&listener!=null)listener.changed();
    }
    private void poll(final long epoch){
        String next=null;boolean nextPage=false,answered=false;Bundle known=null;
        try {
            Bundle result=ConfigGate.call(context,"climate_display",null);
            if(result!=null){answered=true;String value=result.getString("mode");
                if("stock".equals(value)||"popup".equals(value)||"split".equals(value)){next=value;nextPage=result.getBoolean("page",false);known=result;}}
        }catch(RuntimeException ignored) { }
        synchronized(ClimateModeObserver.this){
            if(handler==null||generation!=epoch)return;
            looks(known);set(next,nextPage);
            handler.removeCallbacks(ask);handler.postDelayed(ask,answered&&observer!=null?SAFETY_MS:RETRY_MS);
            Runnable told=band;if(told!=null&&osd())told.run();
        }
    }
}
