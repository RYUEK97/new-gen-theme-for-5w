/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;
import android.content.Context;import android.os.Bundle;import android.os.Handler;import android.os.HandlerThread;import android.os.Looper;import android.os.SystemClock;import android.util.Log;import hmgapi.hook.Bridge;import hmgapi.hook.MethodHook;import java.lang.reflect.Method;import kr.blackr.split.core.RingingCall;
/** Phone-process endpoint. Restores stock popup if the custom host is not ready. */
public final class StockPhoneUiProbe {
 private ConfigLink link;   // of the exchange thread
 private final Handler ui=new Handler(Looper.getMainLooper());private final StockIncomingActions actions;private final Context context;private final Class<?> popupClass;private HandlerThread thread;private Handler worker;private volatile boolean running,hostAvailable;private volatile long hostAt;private boolean hooked;
 private static final class Snapshot{final int mask;final String caller;final int privacy;final long session;Snapshot(int m,String c,int p,long s){mask=m;caller=c;privacy=p;session=s;}}


 private static final long READY_GRACE_MS=2500;private long readyAt=-READY_GRACE_MS;
 private volatile Snapshot snapshot=new Snapshot(0,"",-1,0);private int previous=-1;private final RingingCall ringing=new RingingCall((System.nanoTime()&Long.MAX_VALUE)|1);
 /**
  The stock window is held back before it is seen, for our card. While the split answers, it may take up to WAIT_MS for the card to be
  drawn (first call after a start: the card came just after the 2 s of before, so both were seen). After that, or at 2 s
  when the split has fallen silent, the stock window comes; the time runs from the first window of the call, or from when our card was last there, so new windows do not begin it again.
  */
 static final long WAIT_MS=3500,HEARD_MS=3000;private long waitFrom;
 private final Runnable expire=new Runnable(){public void run(){
  ui.removeCallbacks(this);long left=actions.provisionalLeft();
  if(!actions.waiting())return;
  long now=SystemClock.elapsedRealtime(),more=WAIT_MS-(now-Math.max(waitFrom,readyAt));
  if(hostAvailable&&now-hostAt<HEARD_MS&&left<1000&&more>left)actions.waitMore(left=Math.min(more,1000));
  if(left<=0){boolean held=waitFrom>0&&readyAt<waitFrom;actions.expireProvisional();if(held)Log.i("CustomSplitPhoneProbe","no card after "+(SystemClock.elapsedRealtime()-waitFrom)+" ms: stock window (host="+hostAvailable+" heard "+(SystemClock.elapsedRealtime()-hostAt)+" ms ago)");return;}
  ui.postDelayed(this,left>300?200:left);
 }};
 /** What rings and which buttons its window has now. The number goes with the call, not with the window (see RingingCall). */
 private void look(){
  int mask=actions.capabilities();String call=actions.ringingCall();boolean changed=ringing.look(SystemClock.elapsedRealtime(),call,mask);Snapshot was=snapshot;
  if(call==null&&ringing.session()==0&&!actions.provisional())waitFrom=0;
  // Between two windows of the same call its name stays too.
  snapshot=mask!=0?new Snapshot(ringing.mask(),actions.displayedCaller(),actions.privacyState(),ringing.session()):ringing.session()==0?new Snapshot(0,"",-1,0):new Snapshot(ringing.mask(),was.caller,was.privacy,ringing.session());
  if(snapshot.mask!=previous){previous=snapshot.mask;Log.i("CustomSplitPhoneProbe","incoming_controls="+previous);}
  Handler target=worker;if(changed&&target!=null){target.removeCallbacks(exchange);target.post(exchange);}
 }
 private final Runnable observe=new Runnable(){public void run(){if(!running)return;look();ui.postDelayed(this,400);}};
 /** Presses the stock button of the window that is up now, once; between two windows it waits for the next. */
 private final Runnable deliver=new Runnable(){public void run(){
  ui.removeCallbacks(this);if(!running)return;
  look();int button=ringing.due();if(button!=0&&actions.invoke(StockIncomingActions.Action.values()[button-1],4))ringing.done(SystemClock.elapsedRealtime());
  if(ringing.waiting())ui.postDelayed(this,100);
 }};
 private final Runnable exchange=new Runnable(){public void run(){if(!running)return;Bundle response=null;Snapshot current=snapshot;try{Bundle request=new Bundle();request.putInt("capabilities",current.mask);request.putString("caller",current.caller);request.putInt("privacy",current.privacy);request.putLong("session",current.session);response=link.call("phone_bridge_phone",request);}catch(RuntimeException ignored){}final Bundle received=response;final long responseSession=current.session;final long observed=SystemClock.elapsedRealtime();hostAvailable=received!=null&&received.getBoolean("host_available",false);hostAt=observed;ui.post(new Runnable(){public void run(){if(!running){actions.setHidden(false);return;}boolean ready=received!=null&&SystemClock.elapsedRealtime()-observed<1000&&received.getBoolean("panel_ready",false)&&responseSession>0&&snapshot.session==responseSession&&snapshot.mask!=0;long nowUi=SystemClock.elapsedRealtime();if(ready){actions.setHidden(true);readyAt=nowUi;}else if(!actions.waiting()&&(received==null||!received.getBoolean("host_available",false)||nowUi-readyAt>READY_GRACE_MS))actions.setHidden(false);int command=received==null?0:received.getInt("command",0);if(command!=0){ringing.press(nowUi,command,responseSession);deliver.run();}}});Handler next=worker;if(running&&next!=null){next.removeCallbacks(this);next.postDelayed(this,snapshot.session!=current.session?0:current.session>0?250:600);}}};
 public StockPhoneUiProbe(Context context,ClassLoader loader)throws ClassNotFoundException{this.context=context;popupClass=StockShape.popup(loader);if(popupClass==null)throw new ClassNotFoundException("stock popup class");actions=new StockIncomingActions(popupClass,StockShape.popupName(loader,"alive"),StockShape.popupName(loader,"privacy"));}
 private void installHook(){if(hooked)return;try{Method resume=popupClass.getDeclaredMethod("onResume");if(resume.getReturnType()!=Void.TYPE)return;resume.setAccessible(true);Bridge.hookMethod(resume,new MethodHook(){@Override protected void beforeHookedMethod(Param p){long now=SystemClock.elapsedRealtime();boolean heard=hostAvailable&&now>=hostAt&&now-hostAt<HEARD_MS,time=waitFrom==0||now-Math.max(waitFrom,readyAt)<WAIT_MS;
  if(running&&heard&&time&&actions.preHide(p.thisObject)){if(waitFrom==0)waitFrom=now;actions.waitMore(Math.min(2000,WAIT_MS-(now-Math.max(waitFrom,readyAt))));ui.removeCallbacks(expire);ui.postDelayed(expire,200);}
  else Log.i("CustomSplitPhoneProbe","stock window not held back: host="+hostAvailable+" heard "+(now-hostAt)+" ms ago, time="+time);}@Override protected void afterHookedMethod(Param p){actions.afterAttach();if(running){ui.removeCallbacks(observe);ui.post(observe);}}});hooked=true;}catch(Exception ignored){}catch(LinkageError ignored){}}
 public void start(){if(running)return;running=true;installHook();thread=new HandlerThread("customsplit-phone-bridge");thread.start();worker=new Handler(thread.getLooper());ui.post(observe);link=new ConfigLink(context);worker.post(exchange);}
 private void restoreAfterStop(final int attempts){if(actions.setHidden(false)||attempts<=1)return;ui.postDelayed(new Runnable(){public void run(){if(!running)restoreAfterStop(attempts-1);}},250);}
 public void stop(){running=false;hostAvailable=false;final ConfigLink open=link;Handler last=worker;if(last!=null&&open!=null)last.post(new Runnable(){public void run(){open.close();}});ui.removeCallbacks(observe);ui.removeCallbacks(deliver);ui.removeCallbacks(expire);ui.post(new Runnable(){public void run(){restoreAfterStop(3);}});if(thread!=null){thread.quitSafely();thread=null;}worker=null;snapshot=new Snapshot(0,"",-1,0);previous=-1;}
}
