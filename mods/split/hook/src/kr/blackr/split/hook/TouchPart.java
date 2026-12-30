/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Rect;
import android.view.View;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;

/**
 * Lets only a part of a window take touches; the rest of it, a shadow or the room for a movement, lets them through to what lies
 * below. The system bars do it the same way (InternalInsetsInfo), no app may name it. Where it is missing the whole window takes them.
 */
final class TouchPart {
    /** {left, top, right, bottom} in the window, asked at every layout of it; null: the whole window. */
    interface Part { int[] now(); }
    private TouchPart(){}
    private static final int REGION=3;   // InternalInsetsInfo.TOUCHABLE_INSETS_REGION
    static void only(View root,final int[] part){only(root,new Part(){public int[] now(){return part;}});}
    /** False: this system has no such thing. */
    static boolean only(View root,final Part part){
        try{
            Object observer=root.getViewTreeObserver();
            Class<?> listener=Class.forName("android.view.ViewTreeObserver$OnComputeInternalInsetsListener");
            Object says=java.lang.reflect.Proxy.newProxyInstance(TouchPart.class.getClassLoader(),new Class<?>[]{listener},new InvocationHandler(){
                @Override public Object invoke(Object self,Method method,Object[] args){
                    String name=method.getName();
                    if("equals".equals(name))return self==args[0];
                    if("hashCode".equals(name))return System.identityHashCode(self);
                    if("toString".equals(name))return "TouchPart";
                    // Nothing said is "the whole window": the system empties the answer before it asks.
                    if(args!=null && args.length==1 && args[0]!=null)try{
                        int[] now=part.now();
                        if(now==null)return null;
                        Class<?> info=args[0].getClass();
                        info.getMethod("setTouchableInsets",int.class).invoke(args[0],REGION);
                        Object region=info.getField("touchableRegion").get(args[0]);
                        region.getClass().getMethod("set",Rect.class).invoke(region,new Rect(now[0],now[1],now[2],now[3]));
                    }catch(Exception | LinkageError unavailable){}
                    return null;
                }
            });
            observer.getClass().getMethod("addOnComputeInternalInsetsListener",listener).invoke(observer,says);
            return true;
        }catch(Exception | LinkageError unavailable){android.util.Log.w("CustomSplitNotice","touch part: "+unavailable);return false;}
    }

    /**
     * For a window that is not ours and stays while the part changes (the stock split): the answer is asked anew when it is
     * another one than the last. The listener is never taken off again: without one the system keeps the last answer. UI thread.
     */
    static final class Changing {
        private final Part part;
        private View root;private Object observer;private int[] last;
        Changing(Part part){this.part=part;}
        /** At every look, and at once after a change. next: null when our card has left it. */
        void look(View next){
            View window=next!=null?next:root;
            if(window==null || !window.isAttachedToWindow())return;
            int[] now=part.now();
            Object here=window.getViewTreeObserver();
            // A window that was away and came back has a new observer without us.
            if(window!=root || here!=observer){
                if(now==null)return;   // never asked for: the window stays as the stock app made it
                if(!only(window,part))return;
                root=window;observer=here;last=null;
            }
            if(java.util.Arrays.equals(now,last))return;
            last=now;window.requestLayout();
        }
    }
}
