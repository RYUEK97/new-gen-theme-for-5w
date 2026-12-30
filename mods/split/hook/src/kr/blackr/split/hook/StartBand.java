/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.TextView;
import java.util.HashMap;
import java.util.Map;

/**
 * The stock status band (0..90) in the dark look while the start screens are shown: the light goes on behind it, letters and
 * signs get the light colour the stock gives them at night. The clock stands at the right as on the ccNC (and on our other
 * screens), the date is left out and the signs stand before the clock; the stock's own views are only not seen meanwhile. The band changes by itself meanwhile (the clock, a sign,
 * day and night), so it is gone over before each of its drawings, and the newest value of the stock is what comes back.
 */
final class StartBand {
    private final ViewGroup band;private boolean dark;
    private final Map<View,Drawable> backgrounds=new HashMap<View,Drawable>();
    private final Map<TextView,ColorStateList> inks=new HashMap<TextView,ColorStateList>();
    private final Map<ImageView,ColorFilter> signs=new HashMap<ImageView,ColorFilter>();
    private final Map<View,Drawable> under=new HashMap<View,Drawable>();
    /** The stock's own light colour of the night. */
    private static final int LETTERS=0xffb6c1c8;
    private final ColorFilter light=new ColorMatrixColorFilter(new float[]{
            // Dark becomes light and light dark, a colour keeps its hue: the day signs are dark, the blue of Bluetooth stays blue.
            .41f,-1.02f,-.10f,0,0xb6, -.32f,-.33f,-.11f,0,0xc1, -.33f,-1.12f,.67f,0,0xc8, 0,0,0,1,0}),corners=new PorterDuffColorFilter(0xff000000,PorterDuff.Mode.SRC_ATOP);
    private final ViewTreeObserver.OnPreDrawListener before=new ViewTreeObserver.OnPreDrawListener(){
        @Override public boolean onPreDraw(){
            if(dark)try{over();}catch(RuntimeException | LinkageError failed){StartScreens.failed("status band",failed);}
            return true;
        }
    };
    private Ground ground;private final Map<View,float[]> aside=new HashMap<View,float[]>();
    /** The light, and the clock where the ccNC has it. */
    private static final class Ground extends StartArt.Piece{
        private final StartArt.Backdrop light;private String time="",half="";private float begin=1720;private final android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG|android.graphics.Paint.SUBPIXEL_TEXT_FLAG);
        Ground(View band){light=new StartArt.Backdrop(band,0);}
        void now(View band){
            boolean all=android.text.format.DateFormat.is24HourFormat(band.getContext());java.util.Calendar c=java.util.Calendar.getInstance();int h=c.get(java.util.Calendar.HOUR_OF_DAY),m=c.get(java.util.Calendar.MINUTE);
            String t=(all?h:h%12==0?12:h%12)+(m<10?":0":":")+m,s=all?"":h<12?"AM":"PM";
            if(t.equals(time)&&s.equals(half))return;
            time=t;half=s;p.setTypeface(kr.blackr.split.core.Fonts.regular(null));begin=kr.blackr.split.core.TopClock.draw(new android.graphics.Canvas(),p,time,half,0);invalidateSelf();
        }
        @Override void paint(android.graphics.Canvas c,android.graphics.Rect b){light.paint(c,b);p.setColor(StartArt.INK);kr.blackr.split.core.TopClock.draw(c,p,time,half,0);}
        @Override public int getOpacity(){return android.graphics.PixelFormat.OPAQUE;}
    }
    /** The middle of the stock's sign furthest right. */
    private static final int LAST_SIGN=1871;
    private void aside(View v,String name){
        boolean gone=name.equals("clock")||name.equals("degree_date")||name.equals("aqi_layout")||name.equals("statusButton");
        // The signs' row has no name of its own: it is the parent of the one that has.
        if((name.equals("statusIcons")||name.equals("statusIcons2")||name.equals("statusIconsFlow"))&&v.getParent() instanceof View&&v.getParent()!=band){v=(View)v.getParent();}else if(!gone)return;
        if(!aside.containsKey(v))aside.put(v,new float[]{v.getAlpha(),v.getTranslationX()});
        if(gone){if(v.getAlpha()!=0)v.setAlpha(0);}
        else{float by=ground.begin-kr.blackr.split.core.TopClock.SIGN-LAST_SIGN;if(v.getTranslationX()!=by)v.setTranslationX(by);}
    }
    StartBand(ViewGroup band){this.band=band;}
    boolean of(Object view){return band==view;}
    ViewGroup view(){return band;}

    /** Throws when it cannot be done; the caller then puts everything back. */
    void dark(){
        if(dark)return;
        TopBand.aside(true);   // the always dark band gives the stock's own back first
        dark=true;over();
        band.getViewTreeObserver().addOnPreDrawListener(before);band.invalidate();
    }
    void stock(){
        if(!dark)return;
        dark=false;
        try{band.getViewTreeObserver().removeOnPreDrawListener(before);}catch(RuntimeException ignored){}
        for(Map.Entry<View,Drawable> e:backgrounds.entrySet())try{if(ours(e.getKey().getBackground())||e.getKey().getBackground()==null)background(e.getKey(),e.getValue());}catch(RuntimeException ignored){}
        for(Map.Entry<TextView,ColorStateList> e:inks.entrySet())try{if(e.getKey().getTextColors().getDefaultColor()==LETTERS)e.getKey().setTextColor(e.getValue());}catch(RuntimeException ignored){}
        for(Map.Entry<ImageView,ColorFilter> e:signs.entrySet())try{if(e.getKey().getColorFilter()==light||e.getKey().getColorFilter()==corners)e.getKey().setColorFilter(e.getValue());}catch(RuntimeException ignored){}
        for(Map.Entry<View,Drawable> e:under.entrySet())try{e.getValue().setColorFilter(null);e.getKey().invalidate();}catch(RuntimeException ignored){}
        for(Map.Entry<View,float[]> e:aside.entrySet())try{e.getKey().setAlpha(e.getValue()[0]);e.getKey().setTranslationX(e.getValue()[1]);}catch(RuntimeException ignored){}
        aside.clear();ground=null;backgrounds.clear();inks.clear();signs.clear();under.clear();band.invalidate();
        TopBand.aside(false);
    }
    private static boolean ours(Drawable d){return d instanceof Ground;}
    /** A new background must not bring its own inner margins along. */
    private static void background(View v,Drawable d){int l=v.getPaddingLeft(),t=v.getPaddingTop(),r=v.getPaddingRight(),b=v.getPaddingBottom();v.setBackground(d);v.setPadding(l,t,r,b);}
    private void over(){
        if(!ours(band.getBackground())){backgrounds.put(band,band.getBackground());background(band,ground=new Ground(band));}
        if(ground!=null)ground.now(band);
        // At night the stock's letters and signs are light by themselves.
        boolean day=(band.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)!=Configuration.UI_MODE_NIGHT_YES;
        for(int i=0;i<band.getChildCount();i++){
            View inner=band.getChildAt(i);
            // The band proper has a background of its own over that of its window.
            if(inner.getWidth()>=band.getWidth()&&inner.getBackground()!=null){backgrounds.put(inner,inner.getBackground());background(inner,null);}
            over(inner,day);
        }
    }
    private void over(View v,boolean day){
        if(v.getVisibility()!=View.VISIBLE)return;
        aside(v,name(v));
        if(v instanceof TextView){
            TextView t=(TextView)v;ColorStateList now=t.getTextColors();
            // The colour of the air quality number says something; the menu button has letters nobody sees and its sign as a background.
            if(day&&(now.getDefaultColor()!=LETTERS||now.isStateful())&&now.getDefaultColor()>>>24!=0&&!name(v).equals("aqi_value")){inks.put(t,now);t.setTextColor(LETTERS);}
            Drawable sign=v.getBackground();
            if(day&&sign!=null&&under.get(v)!=sign){under.put(v,sign);sign.mutate().setColorFilter(light);v.invalidate();}
        }else if(v instanceof ImageView){
            ImageView i=(ImageView)v;String name=name(v);
            // The square around the driver's round picture has the colour of the stock's flat background; behind it the light is black.
            ColorFilter want=name.equals("profile_icon_mask")?corners:!day||name.startsWith("profile_icon")||name.equals("dimCover")?null:light;
            if(want!=null&&i.getColorFilter()!=want){if(!signs.containsKey(i))signs.put(i,i.getColorFilter());i.setColorFilter(want);}
        }else if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)over(g.getChildAt(i),day);
        }
    }
    private static String name(View v){
        if(v.getId()==View.NO_ID)return "";
        try{return v.getResources().getResourceEntryName(v.getId());}catch(RuntimeException unknown){return "";}
    }
}
