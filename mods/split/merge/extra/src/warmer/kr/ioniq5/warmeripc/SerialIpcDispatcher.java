/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmeripc;
/** Single-flight command dispatcher. All vehicle I/O runs on the supplied
 * worker, never under a lock or on the caller. A successful submit is queue
 * acceptance, not MICOM/actuator acknowledgement. One session only.
 * What comes while another command is on its way waits here: of each seat only
 * the newest, and one press of the wheel. */
public final class SerialIpcDispatcher {
 public interface Worker{boolean submit(Runnable task);}
 public interface Gate{boolean maySend();}
 public interface Transport{void seat(int index,int target)throws Exception;void wheelDown()throws Exception;void wheelUp()throws Exception;}
 public interface Observer{void result(String op,boolean transportReturned);}
 private static final int NONE=-1,DOWN=-2,UP=-3;   // any other: a seat's index and target
 private final Worker worker;private final Gate gate;private final Transport transport;private final Observer observer;
 private final int[] waiting={NONE,NONE,NONE,NONE};
 private boolean closed,busy,pressReserved,downWaiting,downAttempted,releaseWanted,upIssued,wheelLocked;
 public SerialIpcDispatcher(Worker w,Gate g,Transport t,Observer o){if(w==null||g==null||t==null||o==null)throw new IllegalArgumentException();worker=w;gate=g;transport=t;observer=o;}
 private void result(String op,boolean ok){try{observer.result(op,ok);}catch(Throwable ignored){}}
 private boolean submit(final int first){try{return worker.submit(new Runnable(){public void run(){
  for(int op=first;op!=NONE;)op=op==DOWN?down():op==UP?up():seat(op);
 }});}catch(Throwable e){return false;}}
 /** Under the lock, when one has ended: what goes out now. The release first, then a waiting press, then the seats. */
 private int next(){
  busy=true;
  if(pressReserved){
   if(downWaiting){downWaiting=false;return DOWN;}
   if(downAttempted&&releaseWanted&&!upIssued){upIssued=true;return UP;}
  }else for(int i=0;i<waiting.length;i++)if(waiting[i]!=NONE){int op=waiting[i];waiting[i]=NONE;return op;}
  busy=false;return NONE;
 }
 /** index: driver, passenger, then heat and ventilation of the two rear seats. */
 public synchronized boolean seat(int index,int target){
  if(closed||index<0||index>5||target<2||target>8)return false;
  int op=index<<4|target;
  if(busy||pressReserved){waiting[index<4?index:index-2]=op;return true;}
  busy=true;if(submit(op))return true;
  busy=false;return false;
 }

 private int seat(int op){
  boolean ok=false;try{if(gate.maySend()){transport.seat(op>>4,op&15);ok=true;}}catch(Throwable ignored){}
  result("seat",ok);synchronized(this){return next();}
 }
 public synchronized boolean press(){
  if(closed||pressReserved||wheelLocked)return false;pressReserved=true;downAttempted=false;releaseWanted=false;upIssued=false;
  if(busy){downWaiting=true;return true;}
  busy=true;if(submit(DOWN))return true;
  busy=false;pressReserved=false;return false;
 }
 private int down(){
  boolean ok=false;try{boolean allowed;synchronized(this){allowed=!closed;}if(allowed&&gate.maySend()){
    synchronized(this){allowed=!closed;if(allowed)downAttempted=true;}
    if(allowed){transport.wheelDown();ok=true;}
   }}catch(Throwable ignored){}
  result("down",ok);
  synchronized(this){if(!downAttempted)pressReserved=false;return next();}
 }
 private int up(){
  boolean ok=false;try{transport.wheelUp();ok=true;}catch(Throwable ignored){}
  result("up",ok);
  synchronized(this){pressReserved=false;if(!ok)wheelLocked=true;return next();}
 }
 /** Reserve the only release before scheduling. No duplicate automatic retry:
  * a failed Binder call can have reached the other process. */
 public synchronized boolean release(){
  if(!pressReserved)return false;releaseWanted=true;
  if(busy)return true;
  if(!downAttempted){pressReserved=false;return true;}
  if(upIssued)return true;upIssued=true;busy=true;
  if(submit(UP))return true;
  // A rejected queue submission provably sent nothing. Keep the release
  // reserved so a later submission can safely retry; no new DOWN is allowed.
  busy=false;upIssued=false;return false;
 }
 public synchronized boolean unsentReleasePending(){return pressReserved&&releaseWanted&&!upIssued&&!busy;}
 public synchronized boolean busy(){return busy||pressReserved;}
 public synchronized void close(){closed=true;if(pressReserved)release();}
}
