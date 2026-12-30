/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;








final class VoiceFold {
    /** The voice screen normally follows within a second. If it never does, the split is given back. */
    static final long WAIT_MS=4000;
    private boolean nextGen,waiting;
    /**
     * VR_START. True: fold now.
     * @param marked the message says that the next generation voice is used; the other kind opens a page in the split.
     *               Some starts do not say it, then the last voice screen counts.
     * @param may the map is in front, the split is open and nobody else needs it
     */
    boolean start(boolean marked,boolean may){
        if(waiting || !may || !(marked||nextGen))return false;
        waiting=true;return true;
    }
    /** VR_ACTIVITY_BEGIN from the voice app itself. */
    void begin(boolean marked){nextGen=marked;waiting=false;}
    void finish(){waiting=false;}
    /** WAIT_MS after a fold. True: no voice screen came, undo it. */
    boolean overdue(){boolean late=waiting;waiting=false;return late;}
}
