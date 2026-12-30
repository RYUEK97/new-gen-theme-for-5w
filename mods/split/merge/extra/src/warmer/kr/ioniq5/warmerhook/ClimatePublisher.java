/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.content.Context;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import java.util.Arrays;
import java.util.UUID;
import kr.ioniq5.warmerui.ResearchOverlay;
import kr.blackr.split.core.ClimateWishes;

/** Publish confirmed climate state and dispatch split-panel requests once. */
final class ClimatePublisher {
    private static final Uri PROVIDER=ConfigLink.CONFIG;
    private static final Uri COMMAND_URI=Uri.withAppendedPath(PROVIDER,"climate-command");
    private final Context context;
    private final ConfigLink link;   // of the worker thread
    private final AsyncCandidateController controller;
    private final HandlerThread thread;
    private final Handler worker;
    private final Handler main=new Handler(Looper.getMainLooper());
    private final long session;
    private volatile boolean running=true;
    /** The provider keeps a state for 2000 ms. An unchanged one is repeated this often, so that two failed readings in a row (1240 ms) never lose it. */
    private static final long REPEAT_MS=600;
    // Worker thread only: last state the provider took, a command notice not answered yet, and whether such notices arrive at all.
    private int[] sent;private long sentAt;private boolean commandWaiting;
    private volatile boolean noticesArrive=true;
    /** Whether the split could show the card, as of the last answer; an answer older than this says nothing. */
    private static final long OPENS_MS=1500;
    private volatile boolean opens=true;private volatile long opensAt;
    private final ContentObserver commandObserver;
    /** Worker thread only: what the split asked for, until the car has it. */
    private final ClimateWishes wishes=new ClimateWishes(false);
    private final ClimateWishes.Car sender=new ClimateWishes.Car(){
        public boolean seat(int seat,boolean heat,int target){return seat<2?controller.setSeat(seat==0,target):controller.setRearSeat(seat==2,heat,target);}
        public boolean wheel(){
            if(!controller.wheelPress())return false;
            if(!main.postDelayed(new Runnable(){public void run(){controller.wheelRelease();}},100))controller.wheelRelease();
            return true;
        }
    };

    ClimatePublisher(Context context,AsyncCandidateController controller) {
        this.context=context;this.controller=controller;link=new ConfigLink(context);
        long value=UUID.randomUUID().getLeastSignificantBits()&Long.MAX_VALUE;
        session=value==0?1:value;
        thread=new HandlerThread("climate-widget-feed");thread.start();worker=new Handler(thread.getLooper());
        commandObserver=new ContentObserver(worker){@Override public void onChange(boolean selfChange){
            if(!running)return;
            commandWaiting=true;noticesArrive=true;
            pollNow();
        }};
        controller.listen(new Runnable(){public void run(){pollNow();}});
        try{context.getContentResolver().registerContentObserver(COMMAND_URI,false,commandObserver);}
        catch(RuntimeException ignored){noticesArrive=false;} // Periodic polling remains available.
        worker.post(poll);
    }
    /** False only when the split said so a moment ago. */
    boolean panelOpens(){long now=SystemClock.elapsedRealtime();return opens||now<opensAt||now-opensAt>OPENS_MS;}
    private void pollNow(){worker.removeCallbacks(poll);worker.post(poll);}
    private final Runnable poll=new Runnable(){public void run(){
        if(!running)return;
        boolean more=false;
        try {
            controller.prime();
            ResearchOverlay.Snapshot snapshot=controller.snapshot();
            if(controller.controlsAvailable()&&snapshot!=null&&controller.snapshotValidated(snapshot)) {
                int[] state=snapshot.packed();long now=SystemClock.elapsedRealtime();
                wishes.car(state,now);
                if(due(state,now)) {
                    Bundle request=new Bundle();request.putLong("session",session);request.putIntArray("state",state);
                    Bundle response=link.call("climate_bridge_publish",request);
                    if(response!=null) {
                        opens=response.getBoolean("can_open",true);opensAt=SystemClock.elapsedRealtime();
                        int command=response.getInt("command",0);
                        // A command nobody announced: ask every 150 ms as before until a notice arrives again.
                        if(command!=0&&!commandWaiting)noticesArrive=false;
                        // One at a time: whether another one waits only the next question says.
                        sent=state;sentAt=now;commandWaiting=more=command!=0;
                        if(command==10)main.post(new Runnable(){public void run(){if(running)controller.showWarmer();}});
                        else if(command!=0)wishes.want(command,SystemClock.elapsedRealtime());
                    }
                }
                wishes.send(SystemClock.elapsedRealtime(),sender);
            }
        }catch(RuntimeException ignored) { }
        if(running){worker.removeCallbacks(this);worker.postDelayed(this,more?0:wishes.pending(SystemClock.elapsedRealtime())?50:150);}
    }};
    /** An answer that failed leaves sent and commandWaiting as they were, so the next poll asks again. */
    private boolean due(int[] state,long now) {
        return commandWaiting||!noticesArrive||sent==null||now<sentAt||now-sentAt>=REPEAT_MS||!Arrays.equals(state,sent);
    }
    void close(){
        running=false;worker.removeCallbacks(poll);
        try{context.getContentResolver().unregisterContentObserver(commandObserver);}catch(RuntimeException ignored){}
        if(!worker.post(new Runnable(){public void run(){
            try{Bundle request=new Bundle();request.putLong("session",session);link.call("climate_bridge_retire",request);}
            catch(RuntimeException ignored){}finally{link.close();thread.quit();}
        }}))thread.quit();
    }
}
