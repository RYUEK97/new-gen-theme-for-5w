/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;

/** The theme's choice "NAV 버튼으로 검색을 열 때 음성인식": the stock starts no voice recognition for the NAV key; the theme does,
 * by pressing the microphone button of the search screen when NAV has opened it. In the ccNC look that button stands at the
 * left, and the surface may be shown moved or narrower, so the theme asks us and the press is given to the engine here, at the
 * place our screen file has for the button (Mic).
 * It is the stock's button and the stock's way from there on (Search_VoiceRecognition), with all its own refusals (a call,
 * an emergency call, a voice memo). Nothing is pressed unless the search screen is in front with nothing over it: no window
 * of the engine, no window of another program that has the keys (the camera of the reverse gear, a warning).
 * Only the system may ask (it needs the permission to press keys anyway); we hold nothing new for it. */
final class Voice extends BroadcastReceiver {
 static final String ASK = "neevc5g.theme.NAV_VOICE", MAY = "android.permission.INJECT_EVENTS";
 static final int HEARD = 1, PRESS = 60;
 private static volatile String top = ""; private static volatile boolean window, taken; private static volatile int given;   // given: presses since the theme asked, 0 when nothing is waited for
 private final Activity owner; private final Context app; private final Handler ui; private boolean front, closed; private Listen listen;
 /** The search screen is in front in the engine, none of its windows on it. */
 static boolean search() { return Mic.SEARCH.equals(top) && !window; }
 /** With it the stock's voice window is not seen when the search listens (Listen). */
 void listen(Listen l) { listen = l; }

 /** From the engine's log (Scene): the screen in front, and whether one of its windows is open on it. */
 static void screen(String name, boolean open) { top = name; window = open; }

 Voice(Activity a, Handler ui) { owner = a; app = a.getApplicationContext(); this.ui = ui; app.registerReceiver(this, new IntentFilter(ASK), MAY, ui); }
 void front(boolean yes) { front = yes; }
 void close() { closed = true; given = 0; ui.removeCallbacks(look); try { app.unregisterReceiver(this); } catch (RuntimeException e) { Log.w(Entry.TAG, "voice", e); } }

 /** A line of the engine's log (Scene's thread): the press reached the button. */
 static void line(String l) { if (given != 0 && l.contains(Mic.TAKEN)) taken = true; }

 @Override public void onReceive(Context c, Intent i) {
  if (closed) return;
  if (isOrderedBroadcast()) setResultCode(HEARD);   // the theme leaves it to us, whatever comes of it
  ui.removeCallbacks(look); given = 0; taken = false;
  final long age = SystemClock.elapsedRealtime() - i.getLongExtra("time", 0);
  if (listen != null && listen.ready() && Mic.no(top, window, front, owner.hasWindowFocus(), age) == null) listen.ask(new Runnable() { public void run() { if (!closed) press(age); } });   // as a press on the sign: no window
  else press(age);
 }
 private void press(long age) {
  String no = Mic.no(top, window, front, owner.hasWindowFocus(), age);
  if (no != null) { Log.i(Entry.TAG, "voice recognition not started: " + no); given = 0; return; }
  final long t = SystemClock.uptimeMillis(); given++; Log.i(Entry.TAG, "the microphone button is pressed for the NAV key" + (given > 1 ? ", " + given + ". time" : ""));
  give(t, t, MotionEvent.ACTION_DOWN);
  ui.postDelayed(new Runnable() { public void run() { if (!closed) give(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP); } }, PRESS);
  ui.postDelayed(look, Mic.WAIT);
 }
 private final Runnable look = new Runnable() { public void run() {
  if (closed) return;
  if (Mic.again(given, taken)) press(0); else { if (!taken) Log.i(Entry.TAG, "the button took none of " + given + " presses"); given = 0; }
 } };
 private void give(long t, long now, int action) { MotionEvent e = MotionEvent.obtain(t, now, action, Mic.X, Mic.Y, 0); try { owner.onTouchEvent(e); } finally { e.recycle(); } }
}
