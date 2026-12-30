/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * The way of 76 px that the climate bar makes when it comes or goes over the ccNC map, and with it the card beside it, the
 * navigation's clock and its turn boxes. Each of them looks at the same clock (SystemClock.uptimeMillis) for where it has to
 * stand, so they move together although two programs draw them. Slowing down towards the end: 1-(1-t)(1-t).
 */
public final class RightMove {
    public static final int MS=280;
    /** From the word to the start: the word has to be with the navigation by then. */
    public static final int LEAD=60;
    private RightMove(){}
    /** 0 before and at the start, 1 from the end on. start 0: there is no way to go, it stands at its end. */
    public static float part(long start,long now){
        if(start<=0 || now>=start+MS)return 1f;
        if(now<=start)return 0f;
        float left=1f-(now-start)/(float)MS;
        return 1f-left*left;
    }
    /** How far, in whole pixels, something still stands from its place that had to go this far. */
    public static int off(int from,long start,long now){return Math.round(from*(1f-part(start,now)));}
    public static boolean over(long start,long now){return start<=0 || now>=start+MS;}
}
