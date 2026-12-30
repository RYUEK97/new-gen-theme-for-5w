/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.view.Gravity;
import android.view.ViewGroup;
import android.view.WindowManager;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;
import kr.blackr.split.core.NaviLook;








final class OpenGripShift {
    static final int SHIFT=28,OPEN_LEFT=1196,SCREEN=1920,WIDTH=80;
    /** Where the handle of the open split stands beside our card, on the screen. */
    static final int BESIDE_CARD=OPEN_LEFT+SHIFT;
    private static volatile int target=BESIDE_CARD;
    private static boolean installed;
    private OpenGripShift(){}

    static void install(ModContext mod){
        if(installed)return;
        try{
            Class<?> impl=Class.forName("android.view.WindowManagerImpl");
            MethodHook hook=new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{if(p.args!=null&&p.args.length>=2&&p.args[1] instanceof WindowManager.LayoutParams)adjust((WindowManager.LayoutParams)p.args[1]);}
                    catch(RuntimeException | LinkageError ignored){}
                }
            };
            Method update=impl.getDeclaredMethod("updateViewLayout",android.view.View.class,ViewGroup.LayoutParams.class);
            Method add=impl.getDeclaredMethod("addView",android.view.View.class,ViewGroup.LayoutParams.class);
            Bridge.hookMethod(update,hook);Bridge.hookMethod(add,hook);
            installed=true;
        }catch(Exception | LinkageError failure){
            try{mod.log("open grip shift unavailable: "+failure);}catch(RuntimeException | LinkageError ignored){}
        }
    }
    private static boolean handle(WindowManager.LayoutParams p){
        CharSequence title=p.getTitle();

        return title!=null&&"SS_Button_Window".contentEquals(title)&&(p.width==WIDTH||p.width==ViewGroup.LayoutParams.WRAP_CONTENT);
    }
    private static boolean right(WindowManager.LayoutParams p){return (p.gravity&Gravity.HORIZONTAL_GRAVITY_MASK)==Gravity.RIGHT;}
    private static int left(WindowManager.LayoutParams p){return right(p)?SCREEN-WIDTH-p.x:p.x;}
    private static void left(WindowManager.LayoutParams p,int value){p.x=right(p)?SCREEN-WIDTH-value:value;}
    /** Shifts only the stock open spot; any other position (closed, already shifted) is left alone. */
    static boolean adjust(WindowManager.LayoutParams p){
        if(!handle(p)||left(p)!=OPEN_LEFT)return false;
        left(p,target);return true;
    }
    /** place: where the open handle has to stand from now on. at: where it is now on its way there. True: p has changed and has to be handed to the system. */
    static boolean stand(WindowManager.LayoutParams p,int place,int at){
        target=place;
        // Beside a card of whatever width or on its way, but not at the edge of the screen, where the closed split has it.
        if(p==null||!handle(p)||left(p)<OPEN_LEFT||left(p)>NaviLook.handle(false)||left(p)==at)return false;
        left(p,at);return true;
    }
}
