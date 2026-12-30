/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.merged;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.io.File;
import java.io.FileInputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import org.json.JSONObject;

/**
 * The choice "NAV 버튼으로 검색을 열 때 음성인식" (navi_voice_start: 바로 시작 = true, what the theme always did; 시작 안 함 = false).
 * With "NAV 버튼 반전 및 음성 검색" on, the theme part opens the stock search for a short press of NAV and, when that screen has
 * come, presses the stock microphone button with a finger at its stock place (NavKeySwap.tapMicrophone). The stock itself starts
 * no voice recognition for the NAV key. This stands before that press, and only there: the search button on the map, the
 * microphone button itself and the key on the steering wheel never come this way.
 *  - 시작 안 함: no press.
 *  - Another window than the navigation has the keys (the camera of the reverse gear, a warning, the screen of a call): no
 *    press. The finger would go to that window.
 *  - The navigation in its ccNC look (mod navi-ccnc): the button stands elsewhere and the surface may be shown moved
 *    or narrower, so that package presses its own button; it is only asked. A package that does not answer is an older one
 *    with the stock search screen: then the finger, as before.
 * In every case it is the stock button that is pressed, so the stock's own refusals stay as they are (a call, an emergency
 * call, a voice memo, the terms of use not agreed). Without this mod, or with it off, nothing of this happens.
 */
final class NavVoice {
    static final String KEY="navi_voice_start",ASK="neevc5g.theme.NAV_VOICE",NAVI="com.mnsoft.navi",SCREEN=NAVI+"/"+NAVI+".NaviApp",LOOK="neevc5g.navi.ccnc";
    static final int HEARD=1;
    enum Step{NONE,FINGER,ASK}
    private static boolean again;
    private NavVoice(){}

    /** focus: the window that has the keys, as Android names it; null when that could not be read. look: the navigation's ccNC look is on. */
    static Step step(boolean wanted,String focus,boolean look){
        if(!wanted||focus==null||!focus.contains(SCREEN+"}"))return Step.NONE;
        return look?Step.ASK:Step.FINGER;
    }





    static boolean wanted(String state,String id,boolean other){
        try{
            JSONObject mod=new JSONObject(state).getJSONObject("mods").optJSONObject(id),s=mod==null?null:mod.optJSONObject("settings");
            String v=s==null?null:s.optString(KEY,null);
            return "true".equals(v)?true:"false".equals(v)?false:other;
        }catch(Exception unreadable){return other;}
    }
    private static boolean wanted(ModContext mod){
        boolean other=mod.settingBoolean(KEY,true);
        try{
            File f=new File(mod.dir.getParentFile().getParentFile(),"public/state.json");
            if(!f.isFile())f=new File("/data/ngcore/public/state.json");
            if(f.length()>262144)return other;
            byte[] b=new byte[(int)f.length()];FileInputStream in=new FileInputStream(f);
            try{int n=0;for(int k;n<b.length&&(k=in.read(b,n,b.length-n))>0;)n+=k;return wanted(new String(b,0,n,"UTF-8"),mod.id,other);}finally{in.close();}
        }catch(Exception|LinkageError unreadable){return other;}
    }

    static void install(final ModContext mod){
        try{
            final Method tap=Class.forName("dev.neev.ccnc_media.NavKeySwap").getDeclaredMethod("tapMicrophone",Context.class);
            tap.setAccessible(true);
            Bridge.hookMethod(tap,new MethodHook(){@Override protected void beforeHookedMethod(final Param p){
                if(again){again=false;return;}
                try{
                    final Context context=p.args!=null&&p.args.length==1&&p.args[0] instanceof Context?(Context)p.args[0]:null;
                    boolean wanted=wanted(mod);String focus=focus();
                    Step step=context==null?Step.NONE:step(wanted,focus,look());
                    if(step==Step.FINGER)return;
                    p.setResult(null);
                    if(step==Step.NONE){mod.log("NAV voice: not started ("+(!wanted?"the owner's choice":focus==null?"the window in front is not known":"in front: "+focus)+")");return;}
                    final Object swap=p.thisObject;
                    Intent ask=new Intent(ASK).setPackage(NAVI).addFlags(Intent.FLAG_RECEIVER_FOREGROUND|Intent.FLAG_RECEIVER_REGISTERED_ONLY).putExtra("time",SystemClock.elapsedRealtime());
                    context.sendOrderedBroadcastAsUser(ask,android.os.Process.myUserHandle(),null,new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
                        if(getResultCode()==HEARD){mod.log("NAV voice: left to the navigation's ccNC look");return;}
                        // an older package: its search screen is the stock's
                        String now=focus();
                        if(step(wanted(mod),now,false)!=Step.FINGER){mod.log("NAV voice: not started (in front: "+now+")");return;}
                        mod.log("NAV voice: no answer of the ccNC look, the stock place");
                        again=true;try{tap.invoke(swap,context);}catch(Exception e){mod.log("NAV voice: "+e);}finally{again=false;}
                    }},new Handler(Looper.myLooper()),0,null,null);
                }catch(Throwable t){p.setResult(null);mod.log("NAV voice: not started: "+t);}
            }});
        }catch(Throwable t){mod.log("NAV voice: the choice is not available: "+t);}
    }

    private static boolean look(){
        try{return "1".equals(Class.forName("android.os.SystemProperties").getMethod("get",String.class,String.class).invoke(null,LOOK,""));}
        catch(Exception|LinkageError e){return false;}
    }
    /** In system_server the window manager is an object of this process; it keeps the window with the keys in mCurrentFocus. */
    private static String focus(){
        try{
            Object wm=Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"window");
            for(Class<?> c=wm==null?null:wm.getClass();c!=null;c=c.getSuperclass())try{
                Field f=c.getDeclaredField("mCurrentFocus");f.setAccessible(true);Object w=f.get(wm);return w==null?"":w.toString();
            }catch(NoSuchFieldException next){}
        }catch(Throwable unknown){}
        return null;
    }
}
