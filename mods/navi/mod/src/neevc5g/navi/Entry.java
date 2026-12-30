/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.app.Application;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import hmgapi.hook.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** The media part of the bottom bar. The navigation's engine draws the rest of the bar and has no values for this
 * part, so a view in the navigation's own window shows it. Only when the navigation runs with the new look. */
public final class Entry extends ModEntry {
 static final String TAG = "NaviCcnc", APP = "com.mnsoft.navi", SCREEN = "com.mnsoft.navi.NaviApp";
 private static boolean on;

 /** Now: the navigation may have been given the stock screens although this was loaded for ours (native/navi-ccnc.c, sign). */
 static boolean ours() { return "1".equals(property("neevc5g.navi.ccnc")); }
 public void appLoaded(final ModContext c, final LoadedApp a) throws Throwable {
  if (on || !APP.equals(a.processName) || !"1".equals(property("neevc5g.navi.ccnc"))) return;
  on = true; Sides.file = Sides.file(property("neevc5g.navi.both")); if (Sides.file != Sides.RIGHT) Log.i(TAG, Sides.file == Sides.BOTH ? "screen file for strips at both edges" : "screen file for a strip at the left edge");
  final Application app = a.context instanceof Application ? (Application) a.context : (Application) a.context.getApplicationContext();
  if (app == null) { Log.w(TAG, "no application"); return; }
  final Bitmap none = BitmapFactory.decodeFile(new File(c.dir, "none.png").getPath());
  final Set<String> pieces = names(new File(c.dir, "pieces")); final Map<String, Integer> full = new HashMap<String, Integer>();
  for (String l : names(new File(c.dir, "full"))) Full.line(full, l);
  for (Map.Entry<String, Integer> e : full.entrySet()) if (e.getValue() == Full.LIST || e.getValue() == Full.PLACES) pieces.add(e.getKey());   // the music part stands there too
  final File dir = c.dir;
  Centre.load(c.dir); Word.load(c.dir); Goal.load(c.dir);
  HomeMap.start(app, c.dir, new Handler(Looper.getMainLooper()));
  try { Clock.flag = new File(app.getFilesDir(), "neevc5g.night"); } catch (RuntimeException e) { Log.w(TAG, "no place for the word on day and night", e); }
  Seek.load(c.dir);
  app.registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
   private Activity owner; private Cell cell; private Tap tap; private Clock clock; private Edge edge; private Right right; private Voice voice; private Bar bar; private Low low; private Sign sign; private Fingers fingers; private Listen listen; private Goal goal;
   private void add(Activity x) {
    if (!SCREEN.equals(x.getClass().getName()) || x == owner) return;
    remove();
    try {
     ViewGroup w = (ViewGroup) x.findViewById(android.R.id.content);
     tap = new Tap(x); edge = new Edge(x, tap); cell = new Cell(x, none, pieces, tap, edge);
     w.addView(edge, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
     low = new Low(x); w.addView(low, Low.place()); fingers = new Fingers(x); w.addView(fingers, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT)); sign = new Sign(x); w.addView(sign, Sign.place()); low.sign(sign);
     w.addView(cell.motion, Motion.place()); w.addView(cell.fold, Fold.place());
     w.addView(cell, new FrameLayout.LayoutParams(Cell.WIDE, Cell.H, Gravity.RIGHT | Gravity.BOTTOM));
     goal = new Goal(x, new Handler(Looper.getMainLooper()), x.getFilesDir()); w.addView(goal, Goal.place()); cell.goal = goal;
     goal.choice = new GoalChoice(x, goal); w.addView(goal.choice, GoalChoice.place());
     w.addView(tap, Tap.place());
     owner = x; Log.i(TAG, "media part added");
     clock = new Clock(x, dir); w.addView(clock, new FrameLayout.LayoutParams(Clock.WIDE, Clock.H, Gravity.RIGHT | Gravity.TOP));
    } catch (RuntimeException e) { if (owner != x) cell = null; clock = null; Log.w(TAG, owner != x ? "media part not added" : "clock not added", e); }
    if (owner == x) try { voice = new Voice(x, new Handler(Looper.getMainLooper())); } catch (RuntimeException e) { Log.w(TAG, "the microphone button is not pressed for the NAV key", e); }
    if (owner == x && sign != null) try { listen = new Listen(x, new Handler(Looper.getMainLooper()), sign, low); fingers.to(listen); if (voice != null) voice.listen(listen); } catch (RuntimeException e) { Log.w(TAG, "listening on the search screen stays the stock's", e); }
    if (owner == x) right = clock == null ? new Right(x, new Handler(Looper.getMainLooper()), edge, tap) : new Right(x, new Handler(Looper.getMainLooper()), edge, tap, clock);
    if (owner == x) Seek.add(x);
    if (owner == x && low != null) bar = new Bar(x, new Handler(Looper.getMainLooper()), full, low);
   }
   private void remove() {
    if (cell != null) { cell.close(); ViewGroup p = (ViewGroup) cell.getParent(); if (p != null) { p.removeView(cell); p.removeView(cell.motion); p.removeView(cell.fold); p.removeView(tap); p.removeView(edge); if (low != null) p.removeView(low); if (sign != null) p.removeView(sign); if (fingers != null) p.removeView(fingers); } }
    if (goal != null) { goal.close(); ViewGroup p = (ViewGroup) goal.getParent(); if (p != null) { p.removeView(goal); p.removeView(goal.choice); } }
    if (listen != null) listen.close();
    if (bar != null) bar.close();
    if (right != null) right.close();
    if (voice != null) voice.close();
    if (clock != null) { clock.close(); ViewGroup p = (ViewGroup) clock.getParent(); if (p != null) p.removeView(clock); }
    right = null; voice = null; bar = null; low = null; sign = null; fingers = null; listen = null; goal = null; edge = null; clock = null; cell = null; tap = null; owner = null;
   }
   public void onActivityCreated(Activity x, Bundle b) { }
   public void onActivityStarted(Activity x) { }
   public void onActivityResumed(final Activity x) {
    add(x);
    if (x == owner) { HomeMap.front = true; cell.front(true); if (goal != null) goal.front(true); right.front(true); if (voice != null) voice.front(true); if (low != null) low.cover(false); if (listen != null) listen.front(true); }
   }
   public void onActivityPaused(Activity x) { if (x == owner && listen != null) listen.front(false); if (x == owner && low != null && !(listen != null && listen.quiet())) low.cover(true); }   // a screen of another app in front: the map, and this, may still be seen
   public void onActivityStopped(Activity x) { if (x == owner) { HomeMap.front = false; cell.front(false); if (goal != null) goal.front(false); right.front(false); if (voice != null) voice.front(false); } }
   public void onActivitySaveInstanceState(Activity x, Bundle b) { }
   public void onActivityDestroyed(Activity x) { if (x == owner) remove(); }
  });
  c.log("media part of the bottom bar ready");
 }

 /** Screens beside the moved map whose bottom leaves our place free: one name a line, "#" begins a remark. */
 private static Set<String> names(File f) {
  Set<String> s = new HashSet<String>();
  try {
   BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
   try { for (String l; (l = r.readLine()) != null; ) { l = l.trim(); if (l.length() > 0 && l.charAt(0) != '#') s.add(l); } } finally { r.close(); }
  } catch (IOException e) { Log.w(TAG, "no list of screens", e); }
  return s;
 }

 static String property(String name) {
  try { return (String) Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class).invoke(null, name, ""); }
  catch (Exception e) { return ""; }
 }
}
