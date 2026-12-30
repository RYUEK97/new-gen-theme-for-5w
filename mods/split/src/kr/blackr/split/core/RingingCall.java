/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * The call that rings now, as the phone's process sees it: one number for the whole call, whatever window the stock shows
 * for it, and the one press on our card that waits for such a window. The number used to belong to the window, and the stock
 * closes and opens it again during one call (messages connected, another call over, language changed), so the card had to
 * agree anew each time. One thread only: the phone process's UI thread.
 */
public final class RingingCall {
 /** This long the call keeps its number, its buttons and a waiting press without a window. */
 public static final long GAP_MS=2500;
 /** The stock window takes no second press for two seconds; a new window for the same call would. */
 public static final long AGAIN_MS=2000;
 private long last,number,pressed,seenAt,pressAt,doneAt;
 private String call;
 private int live,kept,action;
 public RingingCall(long first){last=first;}
 /**
  * call names what rings (null: nothing does), mask are the buttons its window offers now (0: no window).
  * True when another call, or none, has the number now.
  */
 public boolean look(long now,String ringing,int mask){
  long before=session();
  if(ringing==null){call=null;number=0;kept=0;}
  else if(named(call,ringing))call=ringing;
  else if(!ringing.equals(call)){call=ringing;kept=0;number=last=last==Long.MAX_VALUE?1:last+1;}
  live=ringing==null?0:mask;
  if(live!=0){kept=live;seenAt=now;}
  else if(kept!=0&&(now<seenAt||now-seenAt>GAP_MS))kept=0;
  if(action!=0&&(pressed!=number||now<pressAt||now-pressAt>GAP_MS))action=0;
  return before!=session();
 }
 /** The phone may tell the caller's number a moment after the ringing ("4/1/ ", then "4/1/number "): still the same call. */
 private static boolean named(String before,String now){return before!=null&&before.endsWith("/ ")&&now.startsWith(before.substring(0,before.length()-1));}
 /** Never 0 while a call can be answered from our card, 0 otherwise. */
 public long session(){return kept==0?0:number;}
 public int mask(){return kept;}
 /** A press on our card that was meant for this call. The first one counts; the call is asked for again before it is passed on. */
 public void press(long now,int button,long session){
  if(button<1||button>4||session<=0||session!=session()||action!=0)return;
  if(button!=4&&doneAt!=0&&pressed==session&&now>=doneAt&&now-doneAt<AGAIN_MS)return;
  action=button;pressed=session;pressAt=now;
 }
 /** The button to press in the window that is up now, or 0. Ask right after look(). */
 public int due(){return action!=0&&pressed==session()&&(live&(1<<(action-1)))!=0?action:0;}
 public boolean waiting(){return action!=0;}
 /** The button has been pressed: not again, whatever came of it. */
 public void done(long now){if(action!=4)doneAt=now;action=0;}
}
