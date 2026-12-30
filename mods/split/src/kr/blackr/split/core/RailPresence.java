/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;





public final class RailPresence {
    public static final long KEEP_MS=3500,HANDLE_KEEP_MS=200;
    private Boolean navigation;
    private long askedAt=Long.MIN_VALUE,answeredAt,awaySince=-1;

    /**
     * The map in front: yes, no, or null for a screen that belongs to neither (voice, heat / vent popup, system).
     * No answer keeps the last one for KEEP_MS; an answer older than the last one is not used.
     */
    public Boolean navigation(boolean answered,Boolean front,long at){
        if(at<askedAt)return navigation;
        askedAt=at;
        if(answered){navigation=front;answeredAt=at;}
        else if(navigation!=null&&at-answeredAt>KEEP_MS)navigation=null;
        return navigation;
    }
    /** True when the bar has to go because the stock handle is away: a closed bar or a hidden handle at once, an open bar whose handle only moved when the next look says so too. */
    public boolean handleGone(boolean away,boolean barOpen,long now){
        if(!away){awaySince=-1;return false;}
        if(awaySince<0||now<awaySince)awaySince=now;
        return !barOpen||now-awaySince>=HANDLE_KEEP_MS;
    }
}
