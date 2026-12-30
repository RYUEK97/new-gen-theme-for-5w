/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import kr.ioniq5.warmeripc.BoundedSnapshotCache;
import kr.ioniq5.warmeripc.SingleDaemonWorker;
import kr.ioniq5.warmeripc.SerialIpcDispatcher;
import kr.ioniq5.warmerui.ResearchOverlay;
/** Async UI-facing adapter. CandidateController is used only on the worker.
 * 1000ms TTL and 800ms timeout are experimental fail-closed budgets, not
 * measured guarantees. A returned command result means scheduling only. */
final class AsyncCandidateController implements ResearchOverlay.Controller {
 private final Object owner,session;private final CandidateController delegate;
 private final SingleDaemonWorker worker;private final Runnable closedCallback;private final BoundedSnapshotCache cache;private final SerialIpcDispatcher commands;
 private final Handler releaseHandler=new Handler(Looper.getMainLooper());
 private int releaseRetryRemaining;
 private final Runnable releaseRetry=new Runnable(){public void run(){
  if(!commands.unsentReleasePending())return;
  if(commands.release())return;
  if(commands.unsentReleasePending()&&releaseRetryRemaining-->0)releaseHandler.postDelayed(this,100);
  else CandidateController.diagnostic("wheel_release=queue_unavailable");
 }};
 private boolean scheduleUnsentReleaseRetry(){
  if(!commands.unsentReleasePending())return false;
  releaseHandler.removeCallbacks(releaseRetry);releaseRetryRemaining=20;
  if(releaseHandler.postDelayed(releaseRetry,100))return true;
  CandidateController.diagnostic("wheel_release=retry_schedule_failed");return false;
 }
 private volatile ResearchOverlay.Snapshot lastPaint;private volatile boolean active=true,panelClosed,dirty;private volatile long paintAt=-1;private long lastRefresh=-1;
 /** Told when the car says something new: the popup and the band do not wait for their next look. */
 private final java.util.concurrent.CopyOnWriteArrayList<Runnable> listeners=new java.util.concurrent.CopyOnWriteArrayList<Runnable>();private int[] heard;
 public void listen(Runnable changed){listeners.add(changed);}
 private void heard(){
  BoundedSnapshotCache.Sample v=cache.view(owner,session);if(v==null||java.util.Arrays.equals(heard,v.state()))return;
  heard=v.state();for(Runnable r:listeners)try{r.run();}catch(Throwable ignored){}
 }
 private static final int SEAT_TRIES=3;private static final long AGAIN_MS=40;
 AsyncCandidateController(final Object o,final Object s,final CandidateController d,final SingleDaemonWorker w,final Runnable onClosed){owner=o;session=s;delegate=d;worker=w;closedCallback=onClosed;
  cache=new BoundedSnapshotCache(new BoundedSnapshotCache.Clock(){public long elapsedMillis(){return SystemClock.elapsedRealtime();}},
   new BoundedSnapshotCache.Submitter(){public boolean submit(final Runnable task){return worker.submit(new Runnable(){public void run(){task.run();heard();}});}},
   // Read once: a word of the car in between throws the answer away as it is (invalidate).
   new BoundedSnapshotCache.Probe(){public BoundedSnapshotCache.Sample read(Object a,Object b){ResearchOverlay.Snapshot v=delegate.snapshot();return v==null?null:new BoundedSnapshotCache.Sample(true,v.packed());}},12,1000,800);
  cache.start(o,s);
  commands=new SerialIpcDispatcher(new SerialIpcDispatcher.Worker(){public boolean submit(Runnable r){return worker.submit(r);}},
   new SerialIpcDispatcher.Gate(){public boolean maySend(){return active;} /* delegate asks the car itself before every command */},
   new SerialIpcDispatcher.Transport(){public void seat(int i,int target)throws Exception{
     // The car speaking just then makes it refuse for a moment. A step sent twice is the same step.
     for(int left=SEAT_TRIES;active;SystemClock.sleep(AGAIN_MS)){
      if(i<2?delegate.setSeat(i==0,target):delegate.setRearSeat(i==2||i==4,i<4,target))return;
      if(--left==0)break;
     }
     throw new IllegalStateException("seat transport unavailable");}
    public void wheelDown()throws Exception{
     for(int left=SEAT_TRIES;!delegate.wheelPress();SystemClock.sleep(AGAIN_MS))
      if(--left==0||!delegate.wheelUntouched()||!alive())throw new IllegalStateException("down unavailable");}
    public void wheelUp()throws Exception{if(!delegate.wheelRelease())throw new IllegalStateException("up unavailable");}},
   new SerialIpcDispatcher.Observer(){public void result(String op,boolean ok){if("wheel_down".equals(op)||"wheel_up".equals(op)||"down".equals(op)||"up".equals(op))CandidateController.diagnostic("wheel_transport="+op+"_"+(ok?"returned":"failed")); /* Not a hardware ACK. */}});
 }
 private static ResearchOverlay.Snapshot unpack(int[] a){if(a==null||a.length!=12)return null;return new ResearchOverlay.Snapshot(SystemClock.elapsedRealtime(),a[0],a[1],a[2],a[3],a[4]==1,a[5]==1,a[6]==1,a[7]==0?null:new int[]{a[8],a[9],a[10],a[11]});}
 private volatile long fastUntil;
 /** The car said something while the worker was at work. */
 private final Runnable primeSoon=new Runnable(){public void run(){prime();}};
 synchronized void prime(){if(!active)return;if(commands.busy()||worker.busy()){if(paintGrace()){releaseHandler.removeCallbacks(primeSoon);releaseHandler.postDelayed(primeSoon,10);}return;}long now=SystemClock.elapsedRealtime();if(lastRefresh>=0&&now>=lastRefresh&&now-lastRefresh<(now>=fastUntil&&!paintGrace()?600:cache.view(owner,session)==null?80:250))return;if(cache.requestRefresh(owner,session))lastRefresh=now;}
 boolean alive(){return active&&!panelClosed;}
 /** Known now, or a moment ago and only being read anew because the car spoke. */
 boolean ready(){return active&&(cache.view(owner,session)!=null||paintGrace());}
 private boolean paintGrace(){long now=SystemClock.elapsedRealtime();return active&&!panelClosed&&dirty&&lastPaint!=null&&paintAt>=0&&now>=paintAt&&now-paintAt<=800;}
 public boolean safeNow(){if(ready())return true;prime();CandidateController.diagnostic("async_safe_reject="+cache.diagnosticState(owner,session)+(commands.busy()?"_command_busy":worker.busy()?"_worker_busy":""));return false;}
 public boolean overlayVerified(View root){return root!=null&&root.getWindowToken()!=null&&root.isShown()&&ready();}
 /** Not while invalidate() runs: the car's word in between would be forgotten (dirty). */
 public synchronized ResearchOverlay.Snapshot snapshot(){if(SystemClock.elapsedRealtime()<fastUntil)prime();BoundedSnapshotCache.Sample v=cache.view(owner,session);
  if(v==null){prime();if(!paintGrace()){CandidateController.diagnostic("async_reject="+cache.diagnosticState(owner,session)+(commands.busy()?"_command_busy":worker.busy()?"_worker_busy":""));return null;}return lastPaint;}
  ResearchOverlay.Snapshot s=unpack(v.state());lastPaint=s;paintAt=SystemClock.elapsedRealtime();dirty=false;return s;
 }
 public boolean snapshotValidated(ResearchOverlay.Snapshot s){if(s==null)return false;BoundedSnapshotCache.Sample v=cache.view(owner,session);ResearchOverlay.Snapshot p=lastPaint;return java.util.Arrays.equals(s.packed(),v!=null?v.state():paintGrace()?p.packed():null);}
 private boolean authorize(){if(!controlsAvailable())return false;fastUntil=SystemClock.elapsedRealtime()+1500;return true;}
 public boolean refusalDefinitelyNotSent(){return true;}
 public boolean controlsAvailable(){return alive()&&ready();}
 public boolean setSeat(boolean driver,int target){return authorize()&&commands.seat(driver?0:1,target);}
 public boolean setRearSeat(boolean left,boolean heat,int target){if((heat&&target>=3&&target<=5)||(!heat&&target>=6))return false;return authorize()&&commands.seat(heat?(left?2:3):(left?4:5),target);}
 public boolean wheelPress(){return authorize()&&commands.press();}
 public boolean wheelRelease(){boolean accepted=commands.release();return accepted||scheduleUnsentReleaseRetry();}
 void showWarmer(){
  if(!alive()||owner==null||Looper.myLooper()!=Looper.getMainLooper())return;
  try{
   java.lang.reflect.Method method=owner.getClass().getDeclaredMethod(kr.ioniq5.warmerui.StockNames.now().open);
   if(method.getReturnType()!=Void.TYPE||java.lang.reflect.Modifier.isStatic(method.getModifiers()))return;
   method.setAccessible(true);method.invoke(owner);
  }catch(ReflectiveOperationException | RuntimeException ignored){}catch(LinkageError ignored){}
 }
 public void onPanelFailure(){}
 synchronized void invalidate(){dirty=true;cache.invalidate(owner,session);lastRefresh=-1;}
 public void onClosed(){panelClosed=true;commands.close();scheduleUnsentReleaseRetry();if(closedCallback!=null)try{closedCallback.run();}catch(Throwable ignored){} /* keep cache for guarded one-shot OEM recovery */}
 void close(){active=false;cache.stop();commands.close();scheduleUnsentReleaseRetry();}
}
