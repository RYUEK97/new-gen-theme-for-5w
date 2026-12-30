/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Handler;
import android.os.SystemClock;

/**
 * CarPlay / Android Auto connects while this process is still starting (car start): the stock "connected" call waits a
 * bounded time for the notice host, then goes to stock. UI thread only.
 */
final class ConnectedWait {
    static final int NOT_YET=0,READY=1,STOCK=2;
    interface Look { int state(); }
    static final long HOLD_MS=5000,STEP_MS=150;
    private final Handler ui;private int turn;
    ConnectedWait(Handler ui){this.ui=ui;}
    /** Runs exactly one of the two, or none when it is cancelled or another call takes its place. */
    void show(Look look,Runnable card,Runnable stock){step(++turn,SystemClock.elapsedRealtime()+HOLD_MS,look,card,stock);}
    void cancel(){turn++;}
    private void step(final int mine,final long until,final Look look,final Runnable card,final Runnable stock){
        if(mine!=turn)return;
        int state=look.state();
        if(state==READY)card.run();
        else if(state==STOCK || SystemClock.elapsedRealtime()>=until || !ui.postDelayed(()->step(mine,until,look,card,stock),STEP_MS))stock.run();
    }
}
