/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;





public final class DrawerGate {
    private DrawerGate(){}
    public static final int LEFT=768,TOP=684,WIDE=384,DEEP=36;
    static final int SLOP=6,ASIDE=12;
    /** A finger that rests this long means what lies below: a long press there. */
    public static final int HOLD_MS=250;
    public static final int WAIT=0,PULL=1,OTHER=2;
    /** Up is a pull from the first few dots on; aside or down belongs to the bar below. */
    public static int way(float dx,float dy){
        if(-dy>=SLOP && -dy>Math.abs(dx))return PULL;
        return Math.abs(dx)>=ASIDE || Math.abs(dy)>=ASIDE?OTHER:WAIT;
    }
    /** Of what a look at the screen found (QuickGate): what the drawer keeps away from. Over CarPlay it comes, as the swipe always did. */
    public static String against(String front,String over){return front!=null && !front.equals("projection")?front:over;}
}
