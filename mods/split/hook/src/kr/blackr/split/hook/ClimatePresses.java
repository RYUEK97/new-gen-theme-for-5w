/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Bundle;
import android.os.Handler;
import android.os.SystemClock;
import kr.blackr.split.core.ClimateMemory;
import kr.blackr.split.core.ClimateWishes;

/**
 * What is pressed for the seats and the wheel on the band and on the climate card: shown before request() returns, told to the
 * climate program through the settings app, and after that the car's own state again. On the main thread, except where it says so.
 */
final class ClimatePresses {
    /** The settings app's provider; asked on the worker. */
    interface Bridge { Bundle call(String method,Bundle extras); }
    /** Null: nothing is known. */
    interface Screen { void show(int[] state); }
    private static final int POPUP=10;
    private static final long LOOK_MS=100,LOOKS_MS=2800,TRY_MS=1500;
    private final Handler ui,worker;private final Bridge bridge;private final Screen screen;
    private final ClimateMemory memory=new ClimateMemory();private final ClimateWishes wishes=new ClimateWishes(true);
    private long session,heardAt;
    private long lookUntil;   // worker
    ClimatePresses(Handler ui,Handler worker,Bridge bridge,Screen screen){this.ui=ui;this.worker=worker;this.bridge=bridge;this.screen=screen;}

    /** What the settings app said at that time. One that was asked earlier than the last does not turn the picture back. */
    void answer(long at,long from,int[] state){
        if(at<heardAt)return;
        long now=SystemClock.elapsedRealtime();
        heardAt=at;session=from;memory.answer(at,from,state);wishes.car(state,now);screen.show(wishes.shown(now));
    }
    /** For a card or band made just now, until the next answer. */
    int[] now(){long now=SystemClock.elapsedRealtime();return memory.recent(now,session)==null?null:wishes.shown(now);}

    /** action: 1..8 the seats, 9 the wheel, 10 the popup. */
    void request(int action){
        if(session<=0)return;
        long now=SystemClock.elapsedRealtime();
        int command=action==POPUP?POPUP:wishes.press(action,now);if(command==0)return;
        if(action!=POPUP)screen.show(wishes.shown(now));
        tell(command,session,now+TRY_MS,0);
    }
    /** The climate program has another session when its popup was closed a moment ago: the wish is told to that one. */
    private void tell(final int command,final long to,final long until,long wait){
        worker.postDelayed(new Runnable(){public void run(){
            if(command!=POPUP&&!wishes.wants(command,SystemClock.elapsedRealtime()))return;   // a newer press goes its own way
            long next=to;
            try{
                Bundle request=new Bundle();request.putLong("session",to);request.putInt("action",command);
                Bundle result=bridge.call("climate_bridge_command",request);
                if(result!=null&&result.getLong("sequence",0)>0){
                    if(command==POPUP)return;
                    lookUntil=SystemClock.elapsedRealtime()+LOOKS_MS;worker.removeCallbacks(look);worker.postDelayed(look,LOOK_MS);return;
                }
                Bundle state=bridge.call("climate_bridge_state",null);if(state!=null)next=state.getLong("session",0);
            }catch(RuntimeException ignored){}
            if(command!=POPUP&&SystemClock.elapsedRealtime()<until)tell(command,next,until,LOOK_MS);
        }},wait);
    }
    /** Until the car has answered, or no longer will. */
    private final Runnable look=new Runnable(){public void run(){
        final long at=SystemClock.elapsedRealtime();if(at>=lookUntil)return;
        try{
            final Bundle said=bridge.call("climate_bridge_state",null);
            final long from=said==null?0:said.getLong("session",0);
            // Nobody there for a moment (the camera, a new session): only a wish that is over goes.
            ui.post(new Runnable(){public void run(){if(from>0)answer(at,from,said.getIntArray("state"));else screen.show(wishes.shown(SystemClock.elapsedRealtime()));}});
        }catch(RuntimeException ignored){}
        if(wishes.pending(at))worker.postDelayed(this,LOOK_MS);
    }};
}
