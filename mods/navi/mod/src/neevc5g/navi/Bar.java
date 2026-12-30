/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.os.Handler;
import android.os.Message;
import android.os.SystemClock;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import java.lang.reflect.Field;
import java.util.Map;

/** Android's bar at the top stays away on the search and list screens (Full). The engine tells the navigation's own
 * handler to show or hide the bar; that handler gets a first reader here, which keeps the bar away while one of those
 * screens is in front and gives everything else on. While the bar is kept away the page is lifted and Low stands below it.
 * If this cannot be set up, all stays as the stock has it. */
final class Bar implements Handler.Callback, View.OnSystemUiVisibilityChangeListener {
 private static final int ON = 0, OFF = 1, HIDDEN = View.SYSTEM_UI_FLAG_FULLSCREEN, FORCE = WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN;
 private static volatile Bar now;
 private final Activity owner; private final Handler ui; private final Map<String, Integer> names; private final Low low; private Handler target; private Field reader;
 private String top = ""; private boolean wanted, away, closed, inside; private long named;   // wanted: the engine has asked for the bar. away: we keep it hidden

 Bar(Activity a, Handler ui, Map<String, Integer> names, Low low) {
  owner = a; this.ui = ui; this.names = names; this.low = low;
  try {
   target = (Handler) a.getClassLoader().loadClass("com.mnsoft.navi.NaviApp").getDeclaredMethod("ch").invoke(null);
   if (target == null || names.isEmpty()) { target = null; return; }
   reader = Handler.class.getDeclaredField("mCallback"); reader.setAccessible(true);
   if (reader.get(target) != null) { target = null; Log.w(Entry.TAG, "the handler has a reader already: the bar stays the stock's"); return; }
   reader.set(target, this); a.getWindow().getDecorView().setOnSystemUiVisibilityChangeListener(this); now = this;
   Log.i(Entry.TAG, "the bar at the top stays away on " + names.size() + " screens");
  } catch (Exception e) { target = null; Log.w(Entry.TAG, "the bar at the top stays the stock's", e); }
 }
 void close() {
  closed = true; if (now == this) now = null; ui.removeCallbacks(decide);
  if (target != null) try { if (reader.get(target) == this) reader.set(target, null); owner.getWindow().getDecorView().setOnSystemUiVisibilityChangeListener(null); } catch (Exception e) { Log.w(Entry.TAG, "bar", e); }
  if (away) set(false);
 }

 /** From the engine's log (Scene's thread): the screen in front, and whether one of the engine's windows is open on it. */
 static void screen(final String name, final boolean window) { final Bar b = now; if (b != null) b.ui.post(new Runnable() { public void run() { b.low.dim(window); b.named(name); if (b.away) Centre.again(); } }); }
 private void named(String name) {
  if (closed || target == null || name.equals(top)) return;
  top = name; named = SystemClock.uptimeMillis(); ui.removeCallbacks(decide);
  boolean full = Full.kind(names, top) != Full.NONE;
  if (full && wanted) { if (!away) { pass(OFF); Log.d(Entry.TAG, "bar away on " + top); } set(true); }
  else if (!full && wanted && (away || !shown())) { set(false); pass(ON); Log.d(Entry.TAG, "bar back on " + top); }
 }
 private void set(boolean yes) { away = yes; int k = yes ? Full.kind(names, top) : Full.NONE; low.show(k); Right.lift(k != Full.NONE && !low.covered() ? Full.UP : 0); }
 private boolean shown() { return (owner.getWindow().getDecorView().getSystemUiVisibility() & HIDDEN) == 0; }
 private void pass(int what) { Message m = Message.obtain(); m.what = what; inside = true; try { target.handleMessage(m); } finally { inside = false; m.recycle(); } }
 private final Runnable decide = new Runnable() { public void run() {
  if (closed || !wanted) return;
  if (Full.kind(names, top) != Full.NONE) { set(true); return; }
  set(false); pass(ON);
 } };

 public boolean handleMessage(Message m) {
  if (closed || target == null || inside) return false;
  try {
   if (m.what == OFF) { wanted = false; ui.removeCallbacks(decide); if (away) set(false); return false; }
   if (m.what == ON) {
    wanted = true; ui.removeCallbacks(decide);
    switch (Full.asked(Full.kind(names, top) != Full.NONE, shown(), SystemClock.uptimeMillis() - named < Full.WAIT)) {
     case Full.SHOW: if (away) set(false); return false;
     case Full.AWAY: set(true); hold(); return true;
     default: ui.postDelayed(decide, Full.WAIT); return true;
    }
   }
   if (!away) return false;
   inside = true; try { target.handleMessage(m); } finally { inside = false; }
   hold(); return true;
  } catch (RuntimeException e) { Log.w(Entry.TAG, "bar", e); return false; }
 }
 private void hold() {
  View d = owner.getWindow().getDecorView();
  if (d.getSystemUiVisibility() != HIDDEN) d.setSystemUiVisibility(HIDDEN);
  if ((owner.getWindow().getAttributes().flags & FORCE) != 0) owner.getWindow().clearFlags(FORCE);
 }
 public void onSystemUiVisibilityChange(int v) { if (!closed && away && (v & HIDDEN) == 0) hold(); }
}
