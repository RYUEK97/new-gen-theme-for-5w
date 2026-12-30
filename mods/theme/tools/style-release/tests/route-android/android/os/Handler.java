/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package android.os;
import java.util.*;
/** One queue for every handler, driven by SystemClock.now. */
public class Handler {
    static final class Job { final long at; final Runnable work; Job(long a,Runnable w){at=a;work=w;} }
    static final List<Job> JOBS=new ArrayList<>();
    public Handler(){} public Handler(Looper l){}
    public boolean post(Runnable r){return postDelayed(r,0);}
    public boolean postDelayed(Runnable r,long ms){JOBS.add(new Job(SystemClock.now+ms,r));return true;}
    public void removeCallbacks(Runnable r){JOBS.removeIf(j->j.work==r);}
    public static void runUntil(long end){
        while(true){
            Job next=null;for(Job j:JOBS)if(j.at<=end&&(next==null||j.at<next.at))next=j;
            if(next==null)break;
            JOBS.remove(next);SystemClock.now=Math.max(SystemClock.now,next.at);next.work.run();
        }
        SystemClock.now=end;
    }
}
