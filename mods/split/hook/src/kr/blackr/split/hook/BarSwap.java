/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;










final class BarSwap {
    interface Port {
        /** Puts the picture up. False: it cannot be done now, nothing was added. */
        boolean putStill();
        /** The bar has been given another width and is not laid out in it yet: a picture can be taken in a moment. */
        boolean barResizing();
        boolean stillDrawn();
        void dropStill();
        /** The bar is on screen at the place the picture was taken from. */
        boolean barInPlace();
        /** Off and on again in its new place; keeps the bar whatever happens. */
        void move();
        /** The bar has drawn since move(). */
        boolean barDrawn();
    }






    static final long ON_GLASS=80,STILL_WAIT=150,BAR_WAIT=800,BAR_ON_GLASS=200,LOOK=20,DONE=-1;
    static final long RETAKE=130,NEW_WIDTH=170,ALL_DRAWN=230;
    private static final int IDLE=0,DRAWING=1,COVERED=2,MOVED=3,BOTH=4,RESIZED=5;
    private final Port port;
    private int state=IDLE;
    private long since,begun;
    BarSwap(Port port){this.port=port;}

    boolean busy(){return state!=IDLE;}
    /** Returns ms until step() is due, or DONE. */
    long start(long now){
        if(busy())finish();
        begun=now;
        if(port.putStill())return to(DRAWING,now);
        if(port.barResizing())return to(RESIZED,now);
        port.move();return DONE;
    }
    long step(long now){
        if(state==IDLE)return DONE;
        long passed=now-since,all=now-begun;
        if(state==RESIZED){
            // The bar itself is on the glass here, no picture: no gap while it takes its new width.
            if(port.putStill())return to(DRAWING,now);
            if(all>=NEW_WIDTH){finish();return DONE;}
            return LOOK;
        }
        if(!port.barInPlace()){
            if(state==DRAWING || state==COVERED){
                if(all>RETAKE){finish();return DONE;}
                port.dropStill();return to(RESIZED,now);
            }
            // Already moved: the old picture only waits for the bar's first frame.
            if(passed>=(state==MOVED?STILL_WAIT:ON_GLASS)){finish();return DONE;}
        }
        switch(state){
            case DRAWING:
                if(port.stillDrawn())return to(COVERED,now);
                if(passed>=STILL_WAIT || all>=ALL_DRAWN){finish();return DONE;}
                return LOOK;
            case COVERED:
                if(passed<ON_GLASS)return LOOK;
                port.move();
                return to(MOVED,now);
            case MOVED:
                if(port.barDrawn())return to(BOTH,now);
                if(passed>=BAR_WAIT){finish();return DONE;}
                return LOOK;
            default:
                if(passed<BAR_ON_GLASS)return LOOK;
                finish();return DONE;
        }
    }
    /** Ends it now: the picture goes and a move that is still owed is made. */
    void finish(){if(drop())port.move();}
    /** Ends it now without the owed move: the bar stays where it is. */
    void abandon(){drop();}
    private boolean drop(){
        if(state==IDLE)return false;
        boolean owed=state==DRAWING||state==COVERED||state==RESIZED;
        state=IDLE;port.dropStill();
        return owed;
    }
    private long to(int next,long now){state=next;since=now;return LOOK;}
}
