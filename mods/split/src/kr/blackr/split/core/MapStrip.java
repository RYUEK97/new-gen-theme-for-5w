/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;








public final class MapStrip {
    /** From the navigation, to whoever listens: map (boolean), kind (String, for the log), time (SystemClock.elapsedRealtime). */
    public static final String SCREEN="neevc5g.navi.SCREEN";
    /** A word older than this says nothing any more: the navigation repeats it every two seconds while it is in front. */
    public static final long TRUST_MS=5000;
    /** The bar's lower end, said to the navigation as "bottom": its margins of 76 hold above this line only. */
    public static final int BOTTOM=NaviLook.BAR;
    private boolean known,map,last;
    private long heard,time;
    /** time: the sender's clock, 0 when it gave none; now: ours (elapsedRealtime). A word that was overtaken is dropped. */
    public void said(boolean map,long time,long now){
        if(known && time!=0 && time<this.time && now>=heard && now-heard<TRUST_MS)return;
        known=true;this.map=map;this.time=time;heard=now;
    }
    /** Null: the navigation has said nothing that still counts. */
    public Boolean says(long now){return known && now>=heard && now-heard<TRUST_MS?Boolean.valueOf(map):null;}
    /**
     * Whether a bar may stand now. look: the navigation has its ccNC look. front: its map activity is in front, null for a
     * moment that says neither (the answer of before stays). below: our windows stand as over that map (NaviLook.below).
     */
    public boolean shows(boolean look,Boolean front,boolean below,long now){
        if(!look)return last=true;
        if(front==null)return last;
        return last=front.booleanValue() && below && !Boolean.FALSE.equals(says(now));
    }
}
