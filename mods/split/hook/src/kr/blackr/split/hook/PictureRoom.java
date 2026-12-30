/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;

/**
 * Takes the split's window off the screen without closing it: the card and all around it is not drawn, and touches there go
 * to the map. The stock handle and our climate bar are windows of their own and stay; a press of the handle asks for the
 * card instead of folding the split under it. UI thread.
 */
final class PictureRoom {
    interface Windows { void update(View window,WindowManager.LayoutParams p); }
    private static final int DEAF=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
    private final Windows windows;private final Runnable asked;
    private View panel,shield;
    private float alpha;private boolean touch;   // as the stock app has them
    PictureRoom(Windows windows,Runnable asked){this.windows=windows;this.asked=asked;}
    boolean empty(){return panel!=null;}
    /** Also at every look while it lasts: the stock app may have made its window anew, or laid it out again. */
    boolean clear(View window,View handle){
        if(panel!=null && panel!=window && !back())return false;
        WindowManager.LayoutParams p=params(window);
        if(p==null || window.getParent()==null)return false;
        if(panel==null){
            if(p.alpha<=0f)return false;   // somebody else has taken it away
            panel=window;alpha=p.alpha;touch=(p.flags&DEAF)==0;
        }
        if(p.alpha!=0f || (p.flags&DEAF)==0){
            if(p.alpha!=0f)alpha=p.alpha;
            p.alpha=0f;p.flags|=DEAF;
            try{windows.update(window,p);}catch(RuntimeException failure){back();return false;}
        }
        guard(handle);
        return true;
    }
    /** False: it did not work and has to be tried again. */
    boolean back(){
        guard(null);
        if(panel==null)return true;
        WindowManager.LayoutParams p=params(panel);
        if(p!=null){
            // Also for a window that is gone from the screen: the stock app may show it again with the same values.
            if(p.alpha==0f)p.alpha=alpha;
            if(touch)p.flags&=~DEAF;
            if(panel.getParent()!=null)try{windows.update(panel,p);}catch(RuntimeException failure){if(panel.isAttachedToWindow())return false;}
        }
        panel=null;return true;
    }
    private void guard(View handle){
        if(shield!=null && shield.getParent()==handle && handle!=null)return;
        if(shield!=null){if(shield.getParent() instanceof ViewGroup)((ViewGroup)shield.getParent()).removeView(shield);shield=null;}
        if(!(handle instanceof FrameLayout) || handle.getWidth()<=0 || handle.getHeight()<=0)return;
        View next=new View(handle.getContext());
        next.setOnTouchListener(new View.OnTouchListener(){@Override public boolean onTouch(View v,MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_UP && e.getX()>=0 && e.getY()>=0 && e.getX()<v.getWidth() && e.getY()<v.getHeight())asked.run();
            return true;
        }});
        // Its own size, not "as large as the parent": that one wraps its content and would grow over the whole screen.
        ((FrameLayout)handle).addView(next,new FrameLayout.LayoutParams(handle.getWidth(),handle.getHeight()));
        shield=next;
    }
    private static WindowManager.LayoutParams params(View v){
        ViewGroup.LayoutParams p=v==null?null:v.getLayoutParams();
        return p instanceof WindowManager.LayoutParams?(WindowManager.LayoutParams)p:null;
    }
}
