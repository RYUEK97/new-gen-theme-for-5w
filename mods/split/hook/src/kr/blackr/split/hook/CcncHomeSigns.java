/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * The signs of the tiles on the ccNC home's later pages: thin lines in a pale colour each, as the real page's signs
 * (CcncHomeShapes: their edges, read off the real pictures on the desk; none of the car maker's files travels).
 * A sign lies around the middle of a tile's upper part (146, 185.5 of its 292 x 371).
 */
final class CcncHomeSigns {
    static final int WIDE=200,HIGH=160;
    private CcncHomeSigns(){}
    static int color(int kind){return CcncHomeShapes.color(kind);}
    static boolean has(int kind){return kind==HomeTiles.N||kind==HomeTiles.BLUELINK||CcncHomeShapes.of(kind)!=null;}
    /** The sign alone on nothing, its middle in the middle: drawn once, then only copied (a line of many points is slow to draw anew). */
    static Bitmap bitmap(int kind){
        Bitmap b=Bitmap.createBitmap(WIDE,HIGH,Bitmap.Config.ARGB_8888);draw(new Canvas(b),kind,WIDE/2f,HIGH/2f);return b;
    }
    static void draw(Canvas c,int kind,float x,float y){
        int save=c.save();c.translate(x,y);
        try{CcncHomeShapes.draw(c,kind);}finally{c.restoreToCount(save);}
    }
}
