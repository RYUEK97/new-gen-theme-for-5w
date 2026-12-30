/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;






final class MediaHomeArt {
    static final int FM=2,AM=4,DMB=22,USB_MUSIC=49,USB_VIDEO=50,BLUETOOTH=54,CARPLAY=115,ANDROID_AUTO=116,NATURE=129,STREAMING=130,GENIE=131,MELON=132;
    static final int INK=MediaArt.INK,OFF=MediaArt.OFF_TEXT,SMALL=MediaArt.SMALL_TEXT,TAB=MediaArt.TAB;
    private static final int S=MediaHomePlaces.SIDE;
    private MediaHomeArt(){}
    /** Whether we have a sign of our own for it. */
    static boolean own(int kind){return MediaArt.entry(kind)!=null;}
    /** Whether the lines under its name are a station (one line) or a piece and who plays it (two). 0: it has none. */
    static int lines(int kind){return kind==FM||kind==AM?1:kind==USB_MUSIC||kind==BLUETOOTH?2:0;}

    /** One tile, made once on the worker. icon: the stock's picture where there is no sign of ours, or null. */
    static Bitmap tile(int kind,boolean on,Bitmap icon){
        Bitmap b=Bitmap.createBitmap(S,S,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);String entry=MediaArt.entry(kind);
        Bitmap ground=MediaArtBaked.ground(MediaArt.background(entry));
        if(ground!=null)c.drawBitmap(ground,null,new RectF(0,0,S,S),new Paint(Paint.FILTER_BITMAP_FLAG));else c.drawColor(PLAIN);
        MediaArt.over(c,entry,S,!on);
        if(entry==null)MediaArt.icon(c,icon,S,!on);
        return b;
    }
    /** Until the picture is there, and where it cannot be read. */
    static final int PLAIN=0xff10141c;

    /** A source in the bar, 120 x 66 from x,y. False: no sign of ours. */
    static boolean tab(Canvas c,int kind,float x,float y,boolean pressed){
        String entry=MediaArt.entry(kind);if(entry==null)return false;
        int save=c.save();c.translate(x,y);MediaArt.tab(c,entry,pressed?INK:TAB,MediaArt.BAR_MIDDLE);c.restoreToCount(save);return true;
    }

    static void record(Canvas c,float x,float y){
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(MediaArt.BOX);c.drawRect(x,y,x+90,y+90,p);
        int save=c.save();c.translate(x+45-60*.9f,y+45-33*.9f);c.scale(.9f,.9f);MediaArt.mediaSign(c,INK,MediaArt.BOX);c.restoreToCount(save);
    }
}
