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

/** Listening on the search screen as the real ccNC does it: no window comes up and Android's bar stays away; the sign at the
 * left of the box moves while the car listens, and what was said is put into the box.
 * The stock has no recogniser that works without its screen (its own engine inside com.mobis.voicehandler). So the stock's
 * way is kept (the engine's button, Search_VoiceRecognition) and New Generation Theme, which is inside that program, keeps its
 * window from being seen for this one start: we ask it (ASK, an ordered word: its answer HEARD says it will), then press the button.
 * It tells us (TELL) when the car listens, when it is over, and what was recognised; that text is put into the box as a whole and
 * searched (Word). Only if this engine does not take it so, it is typed on the engine's keyboard (Type) and then searched.
 * The engine puts its keyboard away while the car listens; it is asked to bring it back, and the frames in which it goes and
 * comes are not shown (Glass.hold). A finger on anything but the sign ends the listening and does its own work; a word that
 * comes after that is not taken.
 * If the theme does not answer, the stock's window comes as before. A word is only taken with the number we gave when asking. */
final class Listen extends BroadcastReceiver implements Sign.Pressed {
 static final String ASK = "neevc5g.navi.VOICE_SEARCH", TELL = "neevc5g.theme.VOICE_SEARCH", VOICE = "com.mobis.voicehandler";
 static final int HEARD = 1, PRESS = 60, COME = 7000 /* longer than the theme waits for its window (5 s) */, OLD = 5000, EMPTY = 450, LONGEST = 90000, SETTLE = 200, TRIES = 15, TAKEN = 1500, SEEN = 250, STILL = 2500, BACK = 200;
 private final Activity owner; private final Context app; private final Handler ui; private final Sign sign; private final Low low;
 private long id; private volatile long promised; private volatile boolean on, ending; private boolean front = true; private int tries; private volatile boolean closed, typing; private boolean asking; private long heard; private String text;   // promised: when the theme said it keeps the window away, 0 not. ending: a finger ended it before the car listened: the theme is told as soon as it does (told earlier, it would let its window be seen)

 Listen(Activity a, Handler ui, Sign sign, Low low) {
  owner = a; app = a.getApplicationContext(); this.ui = ui; this.sign = sign; this.low = low; sign.to(this);
  app.registerReceiver(this, new IntentFilter(TELL), null, ui);
 }
 void close() { closed = true; if (now == this) now = null; ui.removeCallbacks(late); ui.removeCallbacks(late2); drop(); Glass.hold(0); try { app.unregisterReceiver(this); } catch (RuntimeException e) { Log.w(Entry.TAG, "listen", e); } }

 /** The sign lies on the page: the search is in front, from the top of the glass, nothing over it. */
 boolean ready() { return !closed && sign.shown() && Voice.search(); }
 /** The stock's voice window is not seen this time: our row below the page stays. */
 boolean quiet() { return on || promised != 0 && SystemClock.uptimeMillis() - promised < COME; }
 void front(boolean yes) {
  front = yes;
  if (yes && text != null && !old()) soon();
 }

 /** What was said lies here too long: something else was in front meanwhile. */
 private boolean old() {
  if (SystemClock.uptimeMillis() - heard < OLD) return false;
  Log.i(Entry.TAG, "what was said is too old: not searched"); text = null; return true;
 }
 /** The theme is asked to keep the window away; then (answered or not) go on. */
 void ask(final Runnable then) {
  final long mine = id = SystemClock.elapsedRealtime(); promised = 0; ending = false; now = this; drop(); asking = true;
  Log.d(Entry.TAG, "listening asked, " + id);
  Intent i = new Intent(ASK).setPackage(VOICE).putExtra("id", id).putExtra("time", id);
  try {
   app.sendOrderedBroadcast(i, null, new BroadcastReceiver() { @Override public void onReceive(Context c, Intent x) {
    if (closed) return;
    if (id != mine) { if (getResultCode() == HEARD) tell(mine); return; }   // a finger ended it, or it was asked anew
    asking = false;
    if (getResultCode() == HEARD) { promised = SystemClock.uptimeMillis(); sign.listen(true); ui.removeCallbacks(late); ui.postDelayed(late, COME); }
    else Log.i(Entry.TAG, "the theme does not keep the voice window away: the stock's window comes");
    then.run();
   } }, ui, 0, null, null);
  } catch (RuntimeException e) { Log.w(Entry.TAG, "listen", e); asking = false; then.run(); }
 }
 /** The sign was pressed. */
 public void pressed() {
  if (closed) return;
  if (asking) { unask("the sign was pressed"); return; }
  if (on || quiet() && !ending) { end("the sign was pressed"); return; }
  if (text != null || typing) { drop(); return; }
  if (ending && promised != 0) { ending = false; sign.listen(true); Log.i(Entry.TAG, "the sign was pressed: listening goes on after all"); return; }
  if (!ready()) return;
  Log.i(Entry.TAG, "the sign was pressed: listening begins");
  ask(new Runnable() { public void run() { key(Mic.X, Mic.Y); } });
 }
 /** A finger came down somewhere else than on the sign. */
 void touched() {
  if (closed) return;
  if (asking) unask("a key was pressed");
  else if (on || quiet() && !ending) end("a key was pressed");
  else if (text != null || typing) { Log.i(Entry.TAG, "a key was pressed: what was said is not searched"); drop(); }
 }
 /** A finger came down on the sign that empties the box. The engine sees a finger on its left third only, and none while the car listens. */
 boolean empty(float x, float y) {
  if (y < 8 || y > 82 || x < 1030 || x > 1116 || !ready()) return false;
  boolean busy = asking || on || quiet() && !ending; if (!busy && x < 1064) return false;   // the engine's own part
  touched();
  ui.postDelayed(new Runnable() { public void run() { if (ready()) key(Type.CLEAR_X, Type.CLEAR_Y); } }, busy ? EMPTY : 0);
  return true;
 }
 private void unask(String why) { Log.i(Entry.TAG, why + ": the car is not asked to listen"); asking = false; id = 0; }
 private void end(String why) {
  Log.i(Entry.TAG, why + ": listening ends"); Glass.hold(0); after = SystemClock.uptimeMillis() + COME;
  if (on) { stop(); over(false); } else { ending = true; sign.listen(false); }
 }
 /** The theme ends the listening. Its number is no longer ours: what comes now comes too late. */
 private void stop() {
  tell(id); id = 0; ending = false; ui.removeCallbacks(late2);
 }
 private void tell(long which) {
  try { app.sendBroadcast(new Intent(ASK).setPackage(VOICE).putExtra("id", which).putExtra("stop", true)); } catch (RuntimeException e) { Log.w(Entry.TAG, "listen", e); }
 }
 /** Nothing came of it: the sign is the microphone again; if the stock's window is in front after all, our row gives way as for any other program. */
 private final Runnable late = new Runnable() { public void run() { if (!closed && !on) { boolean ended = ending; Log.i(Entry.TAG, "the car did not begin to listen"); over(!front); ending = ended; } } };
 private void over(boolean cover) { on = ending = false; promised = 0; Glass.hold(0); ui.removeCallbacks(late); sign.listen(false); if (cover && !front) low.cover(true); }

 @Override public void onReceive(Context c, Intent i) {
  if (closed || !Heard.ours(id, i.getLongExtra("id", 0))) return;
  int state = i.getIntExtra("state", 0); String said = i.getStringExtra("text");
  if (state == 1 && ending) { Log.i(Entry.TAG, "the car listens, and is told to end"); stop(); over(false); return; }
  if (state == 1) { on = true; low.cover(false); promised = SystemClock.uptimeMillis(); sign.listen(true); ui.removeCallbacks(late); ui.postDelayed(late2, LONGEST); Log.i(Entry.TAG, "the car listens"); return; }
  ui.removeCallbacks(late2); boolean given = ending;
  boolean shown = i.getBooleanExtra("shown", false);
  Log.i(Entry.TAG, "listening is over" + (said != null ? ", " + said.length() + " letters heard" : "") + (shown ? ", the stock's window shows the rest" : ""));
  over(shown);
  id = 0;
  if (said != null && !given && Type.clean(said).length() > 0) { text = said; heard = SystemClock.uptimeMillis(); tries = 0; if (front) soon(); }
 }
 private void soon() { ui.removeCallbacks(type); ui.postDelayed(type, SETTLE); }
 private final Runnable late2 = new Runnable() { public void run() { if (!closed && on) over(!front); } };

 // ---- what was said goes into the box as a whole (Word); the engine's log tells what the box then has. If that is the word, it
 // is seen for SEEN ms and searched; if not, it is left as it is. If the engine does not know the way, key by key: the engine tells
 // when a key changed the word: the next key is given after that. Given by the clock alone, a key was lost when the engine was

 static final int AFTER = 70, WAIT = 700, PLAIN = 250;
 private static volatile Listen now;
 private boolean whole; private int[] keys; private int at; private String said, box;
 /** A line of the engine's log (Scene's thread). */
 static void line(String l) {
  final Listen n = now; if (n == null) return;
  int v = Heard.voice(l);
  if (v != Heard.NONE) { n.voice(v); return; }
  final String w = n.typing ? Heard.box(l) : null; if (w == null) return;
  n.ui.post(new Runnable() { public void run() { if (!n.closed && n.typing) n.changed(w); } });
 }
 /** The engine's keyboard stays to be seen while the car listens for us. */
 private volatile long after;   // a finger ended the listening: until then the engine may still take its beginning for news, and the keyboard is asked back without holding the frames (the finger is typing)
 private void voice(int v) {
  final boolean listens = quiet() && !ending; if (closed || !listens && SystemClock.uptimeMillis() >= after) return;
  if (v == Heard.COMES) { if (listens) Glass.hold(STILL); return; }
  ui.postAtFrontOfQueue(new Runnable() { public void run() { if (closed) return; boolean back = Word.keys(); if (quiet() && !ending) Glass.hold(back ? BACK : 0); } });
 }
 private void changed(String w) {
  box = w; ui.removeCallbacks(next); ui.removeCallbacks(lost);
  if (!whole) ui.postDelayed(next, AFTER); else if (Heard.search(said, w)) ui.postDelayed(enter, SEEN); else ui.postDelayed(lost, WAIT);
 }
 /** Nothing of what was said is put in or searched any more. */
 private void drop() { text = null; typing = false; ui.removeCallbacks(type); ui.removeCallbacks(next); ui.removeCallbacks(lost); ui.removeCallbacks(enter); }
 private final Runnable type = new Runnable() { public void run() {
  if (closed || text == null || typing || old()) return;
  if (!front || !owner.hasWindowFocus() || !Voice.search()) {   // the voice window may still be going
   if (++tries < TRIES) { soon(); return; }
   Log.i(Entry.TAG, "the search is not in front: nothing is put in"); text = null; return;
  }
  said = Type.clean(text); text = null; box = null; now = Listen.this;
  if (said.length() > Type.LONGEST) { Log.i(Entry.TAG, said.length() + " letters were said, no place: put in, not searched"); Word.give(said); return; }
  typing = whole = true;
  if (Word.give(said)) { Log.i(Entry.TAG, "put into the box, " + said.length() + " letters"); ui.postDelayed(lost, TAKEN); } else keys();
 } };
 /** The box does not have the word. */
 private final Runnable lost = new Runnable() { public void run() {
  if (closed || !typing) return;
  if (box == null) { Log.i(Entry.TAG, "the engine did not say that it took the word"); keys(); return; }
  typing = false; Log.i(Entry.TAG, "the box has " + box.length() + " letters, " + said.length() + " were said: not searched");
 } };
 private void keys() {
  whole = false; keys = Type.keys(said); at = -1; if (keys.length == 0) { typing = false; return; }
  Log.i(Entry.TAG, "typing " + keys.length + " keys"); next.run();
 }
 private final Runnable next = new Runnable() { public void run() {
  if (closed || !typing) return;
  if (!front || !Voice.search() || at >= keys.length) {
   if (at < keys.length) { typing = false; Log.i(Entry.TAG, "typing ended early"); }
   else if (Heard.search(said, box)) enter.run();
   else { typing = false; Log.i(Entry.TAG, "typed: the box has " + (box == null ? 0 : box.length()) + " letters, " + said.length() + " were said: not searched"); }
   return;
  }
  boolean plain = at < 0 || keys[at] == Type.SHIFT;
  if (at < 0) key(Type.CLEAR_X, Type.CLEAR_Y); else key(Type.x(keys[at]), Type.y(keys[at]));   // first the box is emptied
  at++; ui.postDelayed(this, plain ? PLAIN : WAIT);
 } };
 private final Runnable enter = new Runnable() { public void run() {
  if (closed || !typing) return;
  typing = false; if (!front || !Voice.search() || !Heard.search(said, box)) return;
  boolean own = Word.search(said); if (!own) key(Type.x(Type.ENTER), Type.y(Type.ENTER));
  Log.i(Entry.TAG, "the box has what was said: searched" + (own ? "" : " with the key"));
 } };
 private void key(final int x, final int y) {
  final long t = SystemClock.uptimeMillis(); give(t, t, MotionEvent.ACTION_DOWN, x, y);
  ui.postDelayed(new Runnable() { public void run() { if (!closed) give(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, x, y); } }, Type.HOLD);
 }
 private void give(long t, long now, int action, int x, int y) { MotionEvent e = MotionEvent.obtain(t, now, action, x, y, 0); try { owner.onTouchEvent(e); } finally { e.recycle(); } }
}
