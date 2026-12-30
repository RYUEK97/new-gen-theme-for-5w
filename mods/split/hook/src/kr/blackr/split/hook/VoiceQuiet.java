/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;

/**
 * The stock voice screen kept from being seen for a voice search started on the navigation's ccNC search screen
 * (VoiceQuietRule). Runs in the voice app. The navigation package (navi-ccnc, Listen) asks with an ordered broadcast just
 * before it presses the stock microphone button; the answer 1 tells it that the window will not be seen. The window is
 * still there and has the keys (so "back" ends the voice session as ever), but it is fully transparent, takes no finger
 * (the search screen under it does) and keeps Android's bar at the top away as the search screen does. The navigation is
 * told when the car listens, when it is over, and the recognised words. Every failure shows the stock window as it was.
 * The stock beep and its spoken "목적지를 말씀해 주세요." stay.
 */
final class VoiceQuiet {
    static final String ASK="neevc5g.navi.VOICE_SEARCH",TELL="neevc5g.theme.VOICE_SEARCH",NAVI="com.mnsoft.navi",TAG="CustomSplitVoice";
    private static final Handler UI=new Handler(Looper.getMainLooper());
    private static boolean installed;
    private static volatile long asked,id;
    // main thread only
    private static Activity now;private static long nowId;private static int scenes;private static String heard;private static boolean told,sent;
    private static float alphaWas,dimWas;private static int flagsWas;
    private VoiceQuiet(){}

    static void install(Context context){
        if(installed || context==null)return;
        try{
            Context app=context.getApplicationContext()==null?context:context.getApplicationContext();
            app.registerReceiver(new BroadcastReceiver(){
                @Override public void onReceive(Context c,Intent i){
                    try{
                        long n=i.getLongExtra("id",0);
                        if(i.getBooleanExtra("stop",false)){
                            if(n==id)asked=0;
                            if(now!=null && n==nowId){Log.i(TAG,"quiet voice search: stopped by the sign");close();}
                            return;
                        }
                        id=n;asked=SystemClock.elapsedRealtime();
                        if(isOrderedBroadcast())setResultCode(1);
                        Log.i(TAG,"quiet voice search asked by the navigation");
                    }catch(RuntimeException | LinkageError ignored){}
                }
            },new IntentFilter(ASK),null,UI);
            installed=true;
            Log.i(TAG,"quiet voice search ready");
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"quiet voice search unavailable: "+failure);}
    }

    /** The voice screen a comes up (its first scene or its onResume, whichever is first): true when it is the one kept away. */
    static boolean claim(Activity a){
        if(a==null)return false;
        if(a==now)return true;
        if(now!=null || !VoiceQuietRule.fresh(asked,SystemClock.elapsedRealtime()))return false;
        asked=0;
        try{
            Window w=a.getWindow();WindowManager.LayoutParams p=w.getAttributes();
            alphaWas=p.alpha;dimWas=p.dimAmount;flagsWas=p.flags;
            p.alpha=0f;p.dimAmount=0f;
            p.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_FULLSCREEN;
            p.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            w.setAttributes(p);
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"quiet voice search: the window stays as it is: "+failure);return false;}
        now=a;nowId=id;scenes=0;heard=null;told=sent=false;
        watch(a);
        Log.i(TAG,"quiet voice search: the voice window is not shown");
        return true;
    }
    // The stock's moving picture is a SurfaceView: a window of its own, which the alpha of the screen's window does not reach (seen in

    private static final java.util.ArrayList<View> HID=new java.util.ArrayList<View>();
    private static android.view.ViewTreeObserver.OnGlobalLayoutListener watcher;
    private static View watched;
    private static void watch(final Activity a){
        try{
            unwatch(false);
            final View decor=a.getWindow().getDecorView();
            watcher=new android.view.ViewTreeObserver.OnGlobalLayoutListener(){public void onGlobalLayout(){
                try{if(a==now)surfaces(decor);}catch(RuntimeException | LinkageError ignored){}
            }};
            watched=decor;decor.getViewTreeObserver().addOnGlobalLayoutListener(watcher);surfaces(decor);
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"quiet voice search: the moving picture may show: "+failure);}
    }
    private static void surfaces(View v){
        if(v instanceof android.view.SurfaceView || v instanceof android.view.TextureView){
            if(v.getVisibility()==View.VISIBLE){v.setVisibility(View.INVISIBLE);HID.add(v);}
            return;
        }
        if(v instanceof android.view.ViewGroup){android.view.ViewGroup g=(android.view.ViewGroup)v;for(int i=0;i<g.getChildCount();i++)surfaces(g.getChildAt(i));}
    }
    private static void unwatch(boolean show){
        try{
            if(watched!=null && watcher!=null && watched.getViewTreeObserver().isAlive())watched.getViewTreeObserver().removeGlobalOnLayoutListener(watcher);
            if(show)for(View v:HID)v.setVisibility(View.VISIBLE);
        }catch(RuntimeException | LinkageError ignored){}
        HID.clear();watched=null;watcher=null;
    }
    static boolean on(Activity a){return a!=null && a==now;}
    /** The quiet screen is up: the car listens. */
    static void resumed(Activity a){if(a==now && !told){told=true;tell(a,1,null,false);}}

    static void scene(Activity a,String tag){
        if(a!=now || tag==null || !tag.startsWith("Scene_"))return;
        int what=VoiceQuietRule.scene(tag,scenes,heard!=null);scenes++;
        Log.i(TAG,"quiet voice search: "+tag+(what==VoiceQuietRule.REVEAL?" -> the stock window is shown":what==VoiceQuietRule.CLOSE?" -> closing":""));
        if(what==VoiceQuietRule.REVEAL)reveal(a);
        else if(what==VoiceQuietRule.CLOSE)close();
    }
    /** The stock window after all, as it was: there is something on it the driver has to answer. */
    private static void reveal(Activity a){
        now=null;
        unwatch(true);
        try{
            Window w=a.getWindow();WindowManager.LayoutParams p=w.getAttributes();
            int mask=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_FULLSCREEN|WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            p.alpha=alphaWas;p.dimAmount=dimWas;p.flags=(p.flags&~mask)|(flagsWas&mask);
            w.setAttributes(p);
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"quiet voice search: "+failure);}
        tell(a,0,null,true);
    }
    /** The screen went away (onStop). */
    static void gone(Activity a){
        if(a!=now)return;
        now=null;
        unwatch(true);
        tell(a,0,sent?null:heard,false);
        Log.i(TAG,"quiet voice search: over");
    }
    /** From the voice engine (any thread): the dialog goes on with these recognised words. */
    static void said(final String recognition,final String display,final String to){
        UI.post(new Runnable(){public void run(){
            try{
                if(now==null)return;
                String t=VoiceQuietRule.said(recognition,display,to);
                Log.i(TAG,"quiet voice search: dialog -> "+to+", "+(t==null?"no words":t.length()+" letters"));
                if(t==null || heard!=null)return;
                heard=t;sent=true;tell(now,0,t,false);
                close();
            }catch(RuntimeException | LinkageError ignored){}
        }});
    }
    /** For the car's log only: what the voice engine puts on its screen during a quiet session (lengths, not the words). */
    static void screen(final String dialog,final String event,final String text){
        if(now==null)return;
        Log.i(TAG,"quiet voice search: screen "+dialog+" "+event+" "+(text==null?0:text.length())+" letters");
    }



    private static final int SURE=350;
    private static void close(){
        final Activity a=now;
        if(a==null)return;
        try{
            View decor=a.getWindow()==null?null:a.getWindow().getDecorView();
            int rid=a.getResources().getIdentifier("layout_right_btn","id",a.getPackageName());
            View button=decor==null || rid==0?null:decor.findViewById(rid);
            if(button==null || !button.performClick())a.onBackPressed();
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"quiet voice search: closing: "+failure);}
        UI.postDelayed(new Runnable(){int step;public void run(){
            try{
                if(now!=a || a.isFinishing())return;
                if(step++==0){Log.i(TAG,"quiet voice search: still up, back");a.onBackPressed();UI.postDelayed(this,SURE);}
                else{Log.i(TAG,"quiet voice search: still up, finished");a.finish();}
            }catch(RuntimeException | LinkageError failure){
                try{a.finish();}catch(RuntimeException ignored){}
            }
        }},SURE);
    }
    private static void tell(Context c,int state,String text,boolean shown){
        try{
            Intent i=new Intent(TELL).setPackage(NAVI).putExtra("id",nowId).putExtra("state",state).putExtra("shown",shown);
            if(text!=null)i.putExtra("text",text);
            if(c!=null)c.sendBroadcast(i);
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"quiet voice search: telling: "+failure);}
    }
}
