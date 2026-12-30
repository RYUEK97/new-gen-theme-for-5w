/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;






final class VoiceAnswerWindow {
    private static final int VEHICLE_OSD_TYPE=2046;
    static final long DISPLAY_MS=12000;
    private final Context context;private final Handler ui;private final WindowManager manager;
    private FrameLayout root;private kr.blackr.split.voice.VoiceAnswerCard card;
    private int generation;private boolean light,rounded;private int surface;
    private BluetoothConnectionNotice.Layout placedLayout;private boolean placedPicture;




    private final Runnable follow=new Runnable(){public void run(){
        if(root==null || manager==null || placedLayout==null)return;
        try{
            int[] b=bounds(placedLayout,placedPicture,BluetoothConnectionNotice.stackedHeight(BluetoothConnectionNotice.stacked()));
            final WindowManager.LayoutParams p=(WindowManager.LayoutParams)root.getLayoutParams();
            if(b!=null && p!=null && (p.y!=b[1] || p.height!=b[3]-b[1]) && !moving){
                final FrameLayout moved=root;final int toY=b[1],toHeight=b[3]-b[1],fromY=p.y;
                // Grow first when moving up, shrink last when moving down, so the card is never cut off on the way.
                if(toHeight>p.height){p.height=toHeight;}
                moving=true;
                android.animation.ValueAnimator slide=android.animation.ValueAnimator.ofInt(fromY,toY);slide.setDuration(220);
                slide.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener(){public void onAnimationUpdate(android.animation.ValueAnimator a){
                    if(root!=moved)return;
                    p.y=(Integer)a.getAnimatedValue();
                    try{manager.updateViewLayout(moved,p);}catch(RuntimeException | LinkageError ignored){}
                }});
                slide.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){
                    moving=false;
                    if(root!=moved)return;
                    p.y=toY;p.height=toHeight;
                    try{manager.updateViewLayout(moved,p);}catch(RuntimeException | LinkageError ignored){}
                }});
                slide.start();
            }
        }catch(RuntimeException | LinkageError ignored){moving=false;}
        ui.postDelayed(this,250);
    }};
    private boolean moving;

    VoiceAnswerWindow(Context context,Handler ui){
        this.context=context;this.ui=ui;
        Object service=context==null?null:context.getSystemService(Context.WINDOW_SERVICE);
        manager=service instanceof WindowManager?(WindowManager)service:null;
    }
    boolean showing(){return root!=null;}
    /** Position in the 640 px right area: below the notice banners (the height they take), otherwise at the top. */
    static int[] bounds(BluetoothConnectionNotice.Layout layout,boolean picture,int banners){
        if(BluetoothConnectionNotice.stock()){int[] b=CcncShape.answer(layout.railWidth);return new int[]{b[0]-1280,b[1],b[2]-1280,b[3]};}
        int[] banner=BluetoothConnectionNotice.bannerGeometry(layout);
        if(banner==null)return null;
        int top=banner[1]+banners;
        int bottomLimit=layout.panelHeight-(layout.rounded?22:10);
        int height=Math.min(picture?560:300,bottomLimit-top);
        if(height<200)return null;
        return new int[]{banner[0],top,banner[2],top+height};
    }
    boolean show(Bundle answer,BluetoothConnectionNotice.Layout layout){
        if(manager==null || answer==null || layout==null || !layout.valid())return false;
        byte[] png=answer.getByteArray("image");
        int[] b=bounds(layout,png!=null&&png.length>0,BluetoothConnectionNotice.stackedHeight(BluetoothConnectionNotice.stacked()));
        if(b==null)return false;
        boolean stock=BluetoothConnectionNotice.stock();
        int nextSurface=stock?CcncShape.CARD:UiColors.card(layout.light);
        try{
            if(root!=null && card!=null && light==layout.light && rounded==layout.rounded && surface==nextSurface){
                // Already up: the fuller answer (picture after the words) replaces what is shown.
                card.render(answer);
                WindowManager.LayoutParams p=(WindowManager.LayoutParams)root.getLayoutParams();
                if(p!=null && (p.height!=b[3]-b[1] || p.y!=b[1])){p.height=b[3]-b[1];p.y=b[1];manager.updateViewLayout(root,p);}
            }else{
                hide();
                light=layout.light;rounded=layout.rounded;surface=nextSurface;
                card=new kr.blackr.split.voice.VoiceAnswerCard(context,surface);
                GradientDrawable background=new GradientDrawable();UiColors.card(background,light);
                if(stock){background.setColor(CcncShape.CARD);background.setStroke(2,CcncShape.LINE);}
                background.setCornerRadius(stock?CcncShape.corner(rounded,true):rounded?BluetoothConnectionNotice.CORNER:0);card.setBackground(background);
                card.render(answer);
                card.setOnClickListener(new View.OnClickListener(){public void onClick(View v){hide();}});
                FrameLayout next=new FrameLayout(context);
                next.addView(card,new FrameLayout.LayoutParams(-1,-1));
                WindowManager.LayoutParams p=new WindowManager.LayoutParams(b[2]-b[0],b[3]-b[1],VEHICLE_OSD_TYPE,
                        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                        PixelFormat.TRANSLUCENT);
                p.gravity=Gravity.TOP|Gravity.LEFT;p.x=1280+b[0];p.y=b[1];p.setTitle("CustomSplitVoiceAnswer");
                manager.addView(next,p);root=next;
                card.setTranslationX(b[2]-b[0]);card.animate().translationX(0).setDuration(260).start();
            }
        }catch(RuntimeException | LinkageError failure){
            android.util.Log.w("CustomSplitVoice","answer window failed: "+failure);
            hide();return false;
        }
        placedLayout=layout;placedPicture=png!=null&&png.length>0;
        ui.removeCallbacks(follow);if(!stock)ui.postDelayed(follow,250);
        final int id=++generation;
        ui.postDelayed(new Runnable(){public void run(){if(id==generation)hide();}},DISPLAY_MS);
        return true;
    }
    void hide(){
        generation++;
        ui.removeCallbacks(follow);placedLayout=null;moving=false;
        FrameLayout old=root;root=null;card=null;
        if(old!=null && manager!=null)try{manager.removeViewImmediate(old);}catch(RuntimeException | LinkageError ignored){}
    }
}
