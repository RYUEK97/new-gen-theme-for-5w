/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;






final class PictureSlide extends Drawable implements Runnable {
    private static final int LATE=1000,ROUND=12;
    private final Paint none=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF hole=new RectF();
    private final AccelerateDecelerateInterpolator curve=new AccelerateDecelerateInterpolator();
    private final Runnable done;
    private ViewGroup root;private boolean in,moving;private long at;private int ms,left,top,right,bottom,x,y;
    PictureSlide(Runnable done){this.done=done;none.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));}
    /** box: the picture on the screen. card: ours is on the glass now; when it comes back it must have been covered by us. */
    void go(boolean in,View window,int[] box,long at,int ms,boolean card){
        long now=SystemClock.uptimeMillis();
        if(!(window instanceof ViewGroup) || box==null || box.length!=4 || box[2]<=box[0] || at>now+LATE || now>at+ms || (in?!card:root!=window)){stop();return;}
        if(root!=window){stop();root=(ViewGroup)window;setBounds(0,0,root.getWidth(),root.getHeight());root.getOverlay().add(this);}
        int[] place=new int[2];window.getLocationOnScreen(place);x=place[0];y=place[1];
        this.in=in;this.at=at;this.ms=ms;left=box[0];top=box[1];right=1920;bottom=box[3];
        moving=true;root.removeCallbacks(this);invalidateSelf();root.postOnAnimation(this);
    }
    /** The picture is on its way over the card in this window. */
    boolean coming(View window){return moving && in && window==root;}
    boolean going(){return moving && !in;}
    void stop(){
        moving=false;if(root==null)return;
        root.removeCallbacks(this);root.getOverlay().remove(this);root=null;
    }
    private float part(){float t=(SystemClock.uptimeMillis()-at)/(float)ms;return curve.getInterpolation(t<0?0:t>1?1:t);}
    @Override public void run(){
        if(!moving || root==null)return;
        invalidateSelf();
        if(SystemClock.uptimeMillis()<at+ms){root.postOnAnimation(this);return;}
        moving=false;if(!in)stop();done.run();
    }
    @Override public void draw(Canvas c){
        float way=(right-left)*(moving?in?1-part():part():in?0:1);
        hole.set(left+way-x,top-y,right+ROUND-x,bottom-y);
        if(hole.left<right-x)c.drawRoundRect(hole,ROUND,ROUND,none);
    }
    @Override public void setAlpha(int alpha){}
    @Override public void setColorFilter(ColorFilter filter){}
    @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
}
