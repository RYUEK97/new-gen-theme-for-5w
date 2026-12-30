/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;








public final class CallPanelOwnership {
    /** The split says "open" within this time after our press, or the press did nothing. */
    private static final long OPEN_MS=4000;
    /** The end of a call must last this long; between ringing and talking the stock state may be away for a moment. */
    private static final long SETTLE_MS=400;
    private static final long AGAIN_MS=2500, CARD_MS=5000;
    private static final int PRESSES=2;

    private static final long CLOSED_MS=1000, BACK_MS=6000;
    private boolean opening, owned, busy;
    private long openedAt, endedSince=-1, overSince=-1, openSince=-1, closedSince=-1, cameraAt=-1, pressedAt;
    private int presses;
    /** The stock's notes that said "wanted" before our press, and the one our press has set: 0, not known. */
    private int noted, note;

    /**
     * Our press on the handle went out while the split was closed.
     * @param notes the stock's notes from before the press, one bit each: 1, wanted
     */
    public void openingForCall(long now,int notes) { forget(); opening=true; openedAt=now; noted=notes; }

    /**
     * Each look at the split. True: press the handle now, and say pressed() when that went out.
     * @param state 1 open, 0 closed, anything else not known
     * @param notes the stock's notes now
     * @param ended the first sign that there is neither a ringing nor a running call any more
     * @param over  the same, and certain: the stock apps are done with it
     * @param busy  something else needs the panel or the screen (reversing, heat / vent card, voice): wait
     */
    public boolean closeNow(long now,int state,int notes,boolean ended,boolean over,boolean busy) {
        this.busy=busy;
        if (opening && now-openedAt>OPEN_MS) opening=false;
        if (opening && state==1) { opening=false; owned=true; }
        if (owned && note==0 && state==1 && Integer.bitCount(notes&~noted)==1) note=notes&~noted;
        boolean unwanted=note!=0 && (notes&note)==0;
        if (owned && unwanted && presses==0) forget();   // somebody else pressed the handle
        openSince=state==1?openSince<0?now:openSince:-1;
        closedSince=state==0?closedSince<0?now:closedSince:-1;
        if (owned && state==0 && (presses>0 || note==0 && now-closedSince>=CLOSED_MS && (cameraAt<0 || now-cameraAt>BACK_MS))) forget();
        if (!opening && !owned) return false;
        if (!ended) { endedSince=overSince=-1; presses=0; return false; }
        if (endedSince<0) endedSince=now;
        if (!over) { overSince=-1; return false; }
        if (overSince<0) overSince=now;
        if (!owned || busy || state!=1 || now-overSince<SETTLE_MS || now-openSince<SETTLE_MS) return false;
        if (presses>0 && (unwanted || now-pressedAt<AGAIN_MS)) return false;   // taken by the stock, or not yet
        if (presses>=PRESSES) { forget(); return false; }
        return true;
    }
    public void pressed(long now) { presses++; pressedAt=now; }
    /** The car reverses, or the camera has the screen. */
    public void camera(long now) { if (watching()) cameraAt=now; }


    public void used() { if (owned) forget(); }

    public boolean owned() { return owned; }
    /** Something to look after: closeNow() wants to see every state of the split. */
    public boolean watching() { return opening || owned; }
    /** The press for closing went out just now: nobody else may press the same button. */
    public boolean closing(long now) { return presses>0 && now-pressedAt<AGAIN_MS; }
    /** The call is over and the panel is on its way out: the card of the call stays on it, no other page comes up for a moment. */
    public boolean leaving(long now) { return owned && !busy && endedSince>=0 && now-endedSince<CARD_MS; }

    public void forget() { opening=owned=false; endedSince=overSince=openSince=closedSince=cameraAt=-1; presses=noted=note=0; }
}
