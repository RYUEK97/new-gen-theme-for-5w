/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import kr.ioniq5.warmerasync.AsyncOpenCoordinator;

/**
 * Opens a transient climate card in the right panel and observes its lifetime. A card that cannot come up is reported at
 * once (request 0, or "failed" from the split), so the stock popup does not wait for the coordinator's timeout.
 */
final class AsyncSplitPanel implements AsyncOpenCoordinator.Panel {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private static final long LEAVING_MS=1500;
    private static final Uri PANEL_URI=Uri.withAppendedPath(CONFIG,"climate-panel");
    private final Context context;private final Handler main=new Handler(Looper.getMainLooper());
    private HandlerThread thread;private Handler worker;private volatile boolean running,shown,disposed;
    private volatile long shownAt,requestId;private AsyncOpenCoordinator.Listener listener;
    private android.database.ContentObserver panelObserver;
    AsyncSplitPanel(Context context){this.context=context;}
    public synchronized boolean attach(AsyncOpenCoordinator.Listener listener){
        if(disposed||thread!=null||listener==null)return false;
        this.listener=listener;running=true;thread=new HandlerThread("climate-split-request");thread.start();worker=new Handler(thread.getLooper());
        if(!worker.post(new Runnable(){public void run(){open();}})){running=false;thread.quit();return false;}
        return true;
    }
    private void open(){
        long id=0;
        panelObserver=new android.database.ContentObserver(worker){@Override public void onChange(boolean selfChange){if(running){worker.removeCallbacks(poll);worker.post(poll);}}};
        try{context.getContentResolver().registerContentObserver(PANEL_URI,false,panelObserver);}catch(RuntimeException ignored){}
        // The card before this one may still be sliding out (0.3 s, and the panel after it): ask again until it has left.
        for(final long until=SystemClock.elapsedRealtime()+LEAVING_MS;running;SystemClock.sleep(50)){
            boolean busy=false;
            try{Bundle result=ConfigGate.call(context,"climate_bridge_open",null);if(result!=null){id=result.getLong("request",0);busy=result.getBoolean("busy",false);}}
            catch(RuntimeException ignored) { }
            if(id>0||!busy||SystemClock.elapsedRealtime()>=until)break;
        }
        requestId=id;
        if(!running)return;
        if(id<=0){notifyFailure();return;}
        worker.post(poll);
    }
    private final Runnable poll=new Runnable(){public void run(){
        if(!running)return;
        try{
            Bundle query=new Bundle();query.putLong("request",requestId);
            Bundle result=ConfigGate.call(context,"climate_bridge_panel_status",query);
            if(result!=null&&result.getBoolean("failed",false)){notifyFailure();return;}
            if(result!=null&&result.getBoolean("closed",false)){running=false;main.post(new Runnable(){public void run(){if(!disposed)listener.closedByUser();}});return;}
            boolean visible=result!=null&&result.getBoolean("shown",false);
            if(visible){shownAt=SystemClock.elapsedRealtime();if(!shown){shown=true;main.post(new Runnable(){public void run(){if(running)listener.attached();}});}}
            else if(shown){shown=false;notifyFailure();return;}
        }catch(RuntimeException error){if(shown){shown=false;notifyFailure();return;}}
        if(running)worker.postDelayed(this,200);
    }};
    private void notifyFailure(){main.post(new Runnable(){public void run(){if(running)listener.failed();}});}
    public boolean usable(){long now=SystemClock.elapsedRealtime();return running&&shown&&shownAt>0&&now>=shownAt&&now-shownAt<=1500;}
    public synchronized void dispose(){
        if(disposed)return;
        disposed=true;
        running=false;shown=false;
        final Handler target=worker;final HandlerThread owner=thread;
        if(target!=null){target.removeCallbacks(poll);if(!target.post(new Runnable(){public void run(){try{if(panelObserver!=null)context.getContentResolver().unregisterContentObserver(panelObserver);}catch(RuntimeException ignored){}if(requestId>0)closeRequest(requestId);owner.quit();}}))owner.quit();}
    }
    private void closeRequest(long id){try{Bundle value=new Bundle();value.putLong("request",id);ConfigGate.call(context,"climate_bridge_close",value);}catch(RuntimeException ignored){}}
}
