/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;







public final class PictureAside {
    public static final String WORD="neevc5g.navi.PICTURE";
    /** The word is repeated every 2 s. After this long without one the navigation is gone, and its picture too. */
    public static final long LEASE=5000;
    /** The next picture may follow the last one at once: for so long the card does not come back in between. */
    public static final long NEXT=2000;
    private long run,time,over;
    private boolean shown,owner,aside;

    /**
     * What the navigation says. run: its start, sent: when it said so, more: the guidance itself took the picture away, so
     * another may follow; false when a finger did, the map was left, or the next turn is far (this may come as a second
     * word a moment later, and ends the waiting). False for an old word that came late.
     */
    public boolean word(long run,long sent,boolean shown,boolean more,long now){
        if(run<=0 || sent<run || sent>now || now-sent>LEASE || run<this.run || sent<time)return false;
        if(run!=this.run)forget();   // the navigation has started anew, and its old picture went with it
        this.run=run;time=sent;
        if(shown)over=0;
        else {
            if(!more || !aside)over=0;else if(this.shown)over=now+NEXT;
            owner=false;
        }
        this.shown=shown;
        return true;
    }

    public void owner(){if(shown)owner=true;over=0;}
    /** A picture is on the screen now. */
    public boolean shown(long now){if(shown && now-time>LEASE)forget();return shown;}
    /** free: the split is open over the map in the new look, and nothing in it goes before a picture (a call, a voice answer, climate, a warning, the camera). */
    public boolean aside(boolean free,long now){
        if(!free)over=0;
        aside=free && (shown(now)?!owner:now<over);
        return aside;
    }
    private void forget(){shown=false;owner=false;over=0;}
}
