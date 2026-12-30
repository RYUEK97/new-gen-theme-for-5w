/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.drawable.Drawable;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;






final class StockVeil {
    /** A panel that stands open under the veil this long is closed: nobody sees it, and it would take the touches. */
    static final long CLOSE_MS=2500;
    /** More than any window here: the panel grows and moves while it folds away, and no edge of it may be left. */
    private static final int ALL=4096;
    private final Drawable wipe=new Drawable(){
        private final Paint clear=new Paint();
        {clear.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));}
        @Override public void draw(Canvas canvas){canvas.drawRect(0,0,ALL,ALL,clear);}
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    };
    private View root;
    private long openSince;

    /** True when the stock page must not be seen. known: the settings answered at least once; off: they say the theme's split is off. */
    static boolean wanted(boolean enabled,boolean known,boolean off,boolean ours){
        return enabled && !ours && !(known && off);
    }
    void set(View window,boolean on){
        View next=on?window:null;
        if(root!=null && root!=next){root.getOverlay().remove(wipe);root=null;}
        if(next==null){openSince=0;return;}
        if(root==next)return;
        wipe.setBounds(0,0,ALL,ALL);
        root=next;next.getOverlay().add(wipe);next.invalidate();
    }
    boolean on(){return root!=null;}
    boolean over(View window){return root==window;}
    interface Comes { void window(View root); void grip(View root); }
    private static boolean watching;
    /** The stock program makes its window anew after each start; the look around every quarter second would come after its first pictures. */
    static void watch(ModContext mod,final Comes comes){
        if(watching)return;
        try{
            Bridge.hookMethod(Class.forName("android.view.WindowManagerImpl").getDeclaredMethod("addView",View.class,ViewGroup.LayoutParams.class),new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null || p.args.length!=2 || !(p.args[0] instanceof View) || !(p.args[1] instanceof WindowManager.LayoutParams))return;
                        WindowManager.LayoutParams at=(WindowManager.LayoutParams)p.args[1];
                        if((at.type==2045 || "com.mobis.splitscreen.right".contentEquals(at.getTitle())) && Looper.myLooper()==Looper.getMainLooper())comes.window((View)p.args[0]);
                        else if(at.type==2026 && "SS_Button_Window".contentEquals(at.getTitle()) && Looper.myLooper()==Looper.getMainLooper())comes.grip((View)p.args[0]);
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            watching=true;
        }catch(Exception | LinkageError failure){
            try{mod.log("stock window not watched: "+failure);}catch(RuntimeException | LinkageError ignored){}
        }
    }
    /** True once each CLOSE_MS that the panel stands open under the veil. */
    boolean close(boolean open,long now){
        if(root==null || !open){openSince=0;return false;}
        if(openSince==0)openSince=now;
        if(now-openSince<CLOSE_MS)return false;
        openSince=now;return true;
    }
}
