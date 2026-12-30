/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.List;

/** Changes to the views of a stock window, each with its way back written down first: all of them hold, or none. */
final class StartUndo {
    private final List<Runnable> back=new ArrayList<Runnable>();
    /** Puts everything back, the last change first. */
    void all(){
        for(int i=back.size()-1;i>=0;i--)try{back.get(i).run();}catch(RuntimeException | LinkageError one){StartScreens.say("not put back: "+one);}
        back.clear();
    }
    void background(final View v,Drawable now){
        final Drawable old=v.getBackground();final int l=v.getPaddingLeft(),t=v.getPaddingTop(),r=v.getPaddingRight(),b=v.getPaddingBottom();
        back.add(()->{v.setBackground(old);v.setPadding(l,t,r,b);});
        v.setBackground(now);v.setPadding(l,t,r,b);
    }
    /** Shown so far to the right of where it lies (to the left below zero); its place in its parent stays. */
    void shift(final View v,float by){
        if(v.getTranslationX()==by)return;
        final float old=v.getTranslationX();back.add(()->v.setTranslationX(old));v.setTranslationX(by);
    }
    void padding(final View v,int left,int top,int right,int bottom){
        final int l=v.getPaddingStart(),t=v.getPaddingTop(),r=v.getPaddingEnd(),b=v.getPaddingBottom();
        back.add(()->v.setPaddingRelative(l,t,r,b));v.setPaddingRelative(left,top,right,bottom);
    }
    void image(final ImageView v,Drawable now){
        final Drawable old=v.getDrawable();final ImageView.ScaleType type=v.getScaleType();
        back.add(()->{v.setImageDrawable(old);v.setScaleType(type);});
        v.setScaleType(ImageView.ScaleType.FIT_XY);v.setImageDrawable(now);
    }
    void text(final TextView v,float px,ColorStateList color){
        final float size=v.getTextSize();final ColorStateList old=v.getTextColors();
        back.add(()->{v.setTextSize(TypedValue.COMPLEX_UNIT_PX,size);v.setTextColor(old);});
        v.setTextSize(TypedValue.COMPLEX_UNIT_PX,px);v.setTextColor(color);
    }
    void face(final TextView v,Typeface now){final Typeface old=v.getTypeface();final boolean bold=v.getPaint().isFakeBoldText();back.add(()->{v.setTypeface(old);v.getPaint().setFakeBoldText(bold);});v.getPaint().setFakeBoldText(false);v.setTypeface(now);}
    void row(final LinearLayout v,int orientation,int gravity){
        final int o=v.getOrientation(),g=gravity(v);final boolean aligned=v.isBaselineAligned();
        back.add(()->{v.setOrientation(o);v.setGravity(g);v.setBaselineAligned(aligned);});
        v.setOrientation(orientation);v.setGravity(gravity);v.setBaselineAligned(false);
    }
    /** Android 4.4 has no getGravity here: taken from the field, else nothing is changed at all. */
    static int gravity(LinearLayout v){
        try{java.lang.reflect.Field f=LinearLayout.class.getDeclaredField("mGravity");f.setAccessible(true);return f.getInt(v);}
        catch(Exception unknown){throw new IllegalStateException("gravity",unknown);}
    }
    void place(View v,int width,int height,int start,int top){place(v,width,height,start,top,Gravity.TOP|Gravity.START);}
    /** Size, distance from the start and the top, nothing at the other sides. The layout parameters stay the stock's own object. */
    void place(final View v,int width,int height,int start,int top,int gravity){
        final ViewGroup.MarginLayoutParams p=(ViewGroup.MarginLayoutParams)v.getLayoutParams();
        final int w=p.width,h=p.height,s=p.getMarginStart(),t=p.topMargin,e=p.getMarginEnd(),b=p.bottomMargin;
        final LinearLayout.LayoutParams line=p instanceof LinearLayout.LayoutParams?(LinearLayout.LayoutParams)p:null;
        final FrameLayout.LayoutParams frame=p instanceof FrameLayout.LayoutParams?(FrameLayout.LayoutParams)p:null;
        final float weight=line==null?0:line.weight;final int g=line!=null?line.gravity:frame!=null?frame.gravity:0;
        back.add(()->{p.width=w;p.height=h;margins(p,s,t,e,b);if(line!=null){line.weight=weight;line.gravity=g;}if(frame!=null)frame.gravity=g;v.setLayoutParams(p);});
        p.width=width;p.height=height;margins(p,start,top,0,0);
        if(line!=null){line.weight=0;line.gravity=gravity;}
        if(frame!=null)frame.gravity=gravity;
        v.setLayoutParams(p);
    }
    private static void margins(ViewGroup.MarginLayoutParams p,int start,int top,int end,int bottom){p.setMarginStart(start);p.setMarginEnd(end);p.topMargin=top;p.bottomMargin=bottom;}
}
