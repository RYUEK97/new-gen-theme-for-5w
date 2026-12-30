/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.climate;

import android.os.SystemClock;
import android.util.Log;

/** What the climate bar did and what was pressed on it, under a tag the C5G engine keeps across restarts (core.log). */
public final class RailLog {
    private static final String TAG="CcncMerged";
    private static final int A_MINUTE=60;
    private static String state="";
    private static long minute;
    private static int lines;
    private RailLog(){}
    /** The bar's own state: once per change. */
    public static synchronized void state(String now){if(!now.equals(state)){state=now;line(now);}}
    public static synchronized void line(String text){
        long now=SystemClock.elapsedRealtime();
        if(now-minute>=60000||now<minute){minute=now;lines=0;}
        if(++lines<=A_MINUTE)Log.i(TAG,"climate bar: "+text);
    }
}
