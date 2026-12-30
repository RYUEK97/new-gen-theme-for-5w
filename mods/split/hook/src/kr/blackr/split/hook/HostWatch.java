/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.database.ContentObserver;
import android.content.Context;
import android.net.Uri;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Asks once, then only when the settings app says that its answer has changed (PanelConfigProvider.NOTICE_URI), instead of
 * once a second. The provider says so when the split's receiver, the mod's switch or a notice option changes, and whenever
 * its process starts. Android delivers that also when the provider's process is not running, and listening starts nothing.
 *   an answer that failed   asked again after a second, as before, until there is one
 *   nothing heard           asked once a minute all the same
 *   not able to listen      asked once a second, as before
 * One question at a time and never two threads: the relay's pool has a second one for its time limits.
 */
final class HostWatch {
    interface Question {
        /** False while the mod is off: then only what the provider itself says leads to a question. */
        boolean wanted();
        /** True when the provider answered. */
        boolean ask();
    }
    static final long RETRY_MS=1000,SAFETY_MS=60000;
    private final Question question;private final ScheduledExecutorService worker;
    private boolean asking,again,retrying;
    HostWatch(Question question,ScheduledExecutorService worker){this.question=question;this.worker=worker;}
    void start(Context context,Uri uri){
        boolean listening=true;
        // First listen, then ask: a change in between is not lost.
        try{context.getContentResolver().registerContentObserver(uri,false,new ContentObserver(null){@Override public void onChange(boolean selfChange){changed();}});}
        catch(RuntimeException | LinkageError unavailable){listening=false;}
        long every=listening?SAFETY_MS:RETRY_MS;
        worker.scheduleWithFixedDelay(this::byItself,0,every,TimeUnit.MILLISECONDS);
    }
    private void byItself(){if(question.wanted())changed();}
    /** From any thread, never waits. */
    void changed(){
        synchronized(this){if(asking){again=true;return;}asking=true;}
        try{worker.execute(this::run);}
        catch(RuntimeException rejected){synchronized(this){asking=false;}}
    }
    private void run(){
        for(;;){
            synchronized(this){again=false;}   // what was said until now is in the answer to come
            boolean answered=false;
            try{answered=question.ask();}catch(RuntimeException | LinkageError failed){/* asked again below */}
            boolean retry=false;
            synchronized(this){
                if(again)continue;
                asking=false;
                if(!answered && !retrying){retrying=true;retry=true;}
            }
            if(retry)try{worker.schedule(()->{synchronized(HostWatch.this){retrying=false;}byItself();},RETRY_MS,TimeUnit.MILLISECONDS);}
            catch(RuntimeException rejected){synchronized(this){retrying=false;}}
            return;
        }
    }
}
