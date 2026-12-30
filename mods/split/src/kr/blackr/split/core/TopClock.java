/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

import android.graphics.Canvas;
import android.graphics.Paint;













public final class TopClock {
    private TopClock(){}
    /** Where the cell of the last letter ends: of AM/PM (or of the digits without it), and of the digits before AM/PM. */
    public static final float END=1899.5f,DIGITS_END=1843.5f;
    public static final float BASELINE=66,DIGITS=54,HALF=31;
    /** The middle of the first sign is this far before the digits, the next one this far before it; their middle line. */
    public static final float SIGN=44,NEXT=46,MIDDLE=47;
    /** The width of the climate strip: the only thing the clock steps aside for, and only while it stands at this edge. */
    public static final int STRIP=76;

    /**
     * time: "9:05"; half: "AM", "PM" or "" (24 h); aside: 0, or 76 while the climate strip stands at the right edge.
     * Text align must be LEFT. Returns where the digits begin (their first cell): the signs go to the left of that.
     */
    public static float draw(Canvas c,Paint p,String time,String half,float aside){
        boolean whole=half==null||half.length()==0;
        if(!whole){p.setTextSize(HALF);c.drawText(half,END-aside-p.measureText(half),BASELINE,p);}
        p.setTextSize(DIGITS);
        float left=(whole?END:DIGITS_END)-aside-p.measureText(time);
        c.drawText(time,left,BASELINE,p);
        return left;
    }
}
