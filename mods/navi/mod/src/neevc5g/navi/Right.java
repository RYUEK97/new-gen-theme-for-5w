/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/** What the theme has at the edges: its card (456 x 520, right end 1904) and its climate strips (76 wide, at the right edge, the
 * left edge or both; above the bottom row only, y < 630, and only while a map is in front). It tells us with a broadcast; we
 * tell the engine, whose screen file has a place for everything:
 * - a card: the engine's own layout for a split screen. A split window the engine hears of from Android itself, any other card from us.
 * - a strip: the engine's value "a notice of Android is on the screen". Its own listener for those is taken off: it moved
 *   boxes down for banners that the theme does not show there, and would now move them aside.
 * The engine has that one value only. Which things step aside for it is in the screen file, and the package's service lays the
 * one for the theme's choice of edges (Sides). So the map and the surface are never moved or scaled, and the bottom row
 * (soft keys, the row of buttons, the cell with the way and the goal, the music part) stays where it is without any strip.
 * The strips are on map screens only: we tell the theme which kind of screen is in front (neevc5g.navi.SCREEN), it hides them on
 * the others and says so; whatever it says, on a screen that is no map nothing here steps aside. */
final class Right extends BroadcastReceiver implements Runnable {
 interface Slides { void slide(float x); }   // so many points to the left
 static final int STRIP = 76;
 private static final String WORD = "neevc5g.theme.RIGHT", ASK = "neevc5g.navi.RIGHT_ASK", SCREEN = "neevc5g.navi.SCREEN", NAME = "neevc5g#strip", ALL = "recovery#recovery";
 private static final int SILENT = 5000, LOOK = 1000, OSD = 5011, SAY = 2000;
 private static volatile Right now;

 private final Activity owner; private final Context app; private final Handler ui; private final Slides[] parts; private final Edge edge; private final Narrow narrow; private final ClassLoader code; private final Centre centre;
 private volatile int aside; private int strip, left, lies; private float x, from; private long begun; private int lasts;   // strip, left: the theme's words; lies: the strip at the left has come all the way; aside: how far our own views at the right end are to go
 private String kind = "map"; private boolean map = true;   // the kind of screen in front (Sides.kind); a map, or nothing is known yet
 private boolean card, front, ready, closed, said, ours, last, laid, first;   // said: the strip, to the engine; ours: we asked for the narrow layout; laid: it has it; first: the theme was heard once
 private long run, time, heard, asked, told;

 Right(Activity a, Handler ui, Edge edge, Slides... parts) {
  owner = a; app = a.getApplicationContext(); this.ui = ui; this.edge = edge; narrow = new Narrow(a); this.parts = parts; code = a.getClassLoader(); centre = new Centre(ui);
  now = this; app.registerReceiver(this, new IntentFilter(WORD)); quiet();
 }
 /** A page is shown so far up (Bar): the surface and the fingers on it. The main thread. */
 static void lift(int up) { Centre.raised(up > 0); Right r = now; if (r != null && !r.closed) { r.narrow.lift(up); r.edge.lift(up); } }
 /** How far what stands at the right end is to the left for the strip there. Any thread. */
 static int strip() { Right r = now; return r == null ? 0 : r.aside; }
 void close() { closed = true; if (now == this) now = null; ui.removeCallbacks(this); ui.removeCallbacks(tell); ui.removeCallbacks(move); ui.removeCallbacks(again); ui.removeCallbacks(lie); ui.removeCallbacks(say); app.unregisterReceiver(this); centre.close(); }
 void front(boolean yes) {
  front = yes; centre.front(yes); ui.removeCallbacks(this); ui.removeCallbacks(say); if (!yes) return;
  quiet(); ask(); run(); say.run();
 }
 private void ask() { try { app.sendBroadcast(new Intent(ASK).setPackage(Signs.TO).addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY)); } catch (RuntimeException e) { Log.w(Entry.TAG, "not asked", e); } }

 /** From the engine's log: it has the layout for a split screen, or the whole one. */
 static void layout(final boolean split) { final Right r = now; if (r != null) r.ui.post(new Runnable() { public void run() { if (r.closed) return; if (r.laid != split) { r.laid = split; r.edge.beside(split); r.centre.beside(split); } r.up(); } }); }
 /** What is in front now (Scene's thread): the engine's name of the screen, the map moved by hand, that of an indoor car park, a
  * window of the engine that darkens everything. The theme hears of it at once; nothing of ours waits for its answer. */
 static void screen(String name, boolean moved, boolean park, boolean window) {
  final Right r = now; final String kind = Sides.kind(name, moved, park, window);
  if (r != null) r.ui.post(new Runnable() { public void run() {
   if (r.closed || kind.equals(r.kind)) return;
   r.kind = kind; boolean m = Sides.map(kind); Log.i(Entry.TAG, "screen " + kind);
   if (m != r.map) { r.map = m; r.at(0, 1); r.middle(); }
   r.say.run();
  } });
 }
 /** To the theme: the kind of screen in front. When it changes, every two seconds while we are in front, and when the theme is first heard. */
 private final Runnable say = new Runnable() { public void run() {
  ui.removeCallbacks(this); if (closed || !front) return;
  try { app.sendBroadcast(new Intent(SCREEN).putExtra("map", map).putExtra("kind", kind).putExtra("time", SystemClock.elapsedRealtime()).addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY)); }
  catch (RuntimeException e) { Log.w(Entry.TAG, "screen not said", e); }
  ui.postDelayed(this, SAY);
 } };
 /** Our own views at the right end go where they belong now, from the time at on, in ms; the engine is told. */
 private void at(long at, int ms) {
  int a = Sides.right(Sides.file, lies, strip, map); long t = SystemClock.uptimeMillis(); if (at < t || at > t + 1000) at = t;
  if (a != aside) { aside = a; from = x; begun = at; lasts = Math.max(1, ms); ui.removeCallbacks(move); ui.postAtTime(move, at); }
  // the engine's parts go at once: before the strip comes over them; and back when it has mostly left
  ui.removeCallbacks(tell); ui.postAtTime(tell, Sides.told(Sides.file, lies, strip, map) || ms <= 1 ? at : at + ms * 2 / 5);
 }
 /** The strip at the left: the engine's parts go when it has come all the way, and back before it leaves. */
 private void left(int l, long at, int ms) {
  if (l == left) return;
  left = l; long t = SystemClock.uptimeMillis(); if (at < t || at > t + 1000) at = t;
  Log.i(Entry.TAG, "strip at the left " + l); ui.removeCallbacks(lie); ui.postAtTime(lie, l > 0 ? at + ms : at);
 }
 private final Runnable lie = new Runnable() { public void run() { if (closed) return; lies = left; Log.i(Entry.TAG, "strip at the left lies " + lies + (laid ? ", beside a card" : "") + (map ? "" : ", no map")); at(0, 1); } };
 /** It shows a screen, so it is up and hears us. */
 static void alive() { Right r = now; if (r != null && !r.closed) r.up(); }
 private void up() { if (ready) return; ready = true; osd(false, ALL); said = false; tell.run(); beside(); }

 @Override public void onReceive(Context c, Intent i) {
  long r = i.getLongExtra("run", 0), t = i.getLongExtra("time", 0);
  if (closed || r == run && t < time) return;
  run = r; time = t; heard = SystemClock.elapsedRealtime();
  if (!first) { first = true; say.run(); }
  boolean k = i.getBooleanExtra("card", false); if (k != card) { card = k; Log.i(Entry.TAG, "card " + k); }
  set(i.getIntExtra("strip", 0) > 0 ? STRIP : 0, i.getLongExtra("at", 0), i.getIntExtra("ms", 280));
  left(i.getIntExtra("left", 0) > 0 ? STRIP : 0, i.getLongExtra("leftAt", 0), i.getIntExtra("ms", 280));
  beside(); middle();
 }
 /** Once a second: the theme may be gone, and with it what it had there. */
 public void run() {
  ui.removeCallbacks(this); if (closed || !front) return;
  if ((strip > 0 || card || left > 0) && SystemClock.elapsedRealtime() - heard > SILENT) { Log.i(Entry.TAG, "no word of the theme"); card = false; set(0, 0, 280); left(0, 0, 280); }
  beside(); middle(); ui.postDelayed(this, LOOK);
 }

 /** The car in the middle of what the strips leave (Centre); on a screen that is no map there are none. */
 private void middle() { centre.edges(map ? left : 0, map ? strip : 0); }
 private void set(int s, long at, int ms) {
  if (s == strip) return;
  strip = s; Log.i(Entry.TAG, "strip " + s + (map ? "" : ", no map")); at(at, at == 0 ? 1 : ms);
 }
 private final Runnable move = new Runnable() { public void run() {
  if (closed) return;
  float f = Math.min(1, Math.max(0, (SystemClock.uptimeMillis() - begun) / (float) lasts)); f = 1 - (1 - f) * (1 - f);
  x = from + (aside - from) * f; for (Slides s : parts) s.slide(x); edge.slide(aside);
  if (f < 1) edge.postOnAnimation(this);
 } };
 private final Runnable tell = new Runnable() { public void run() {
  if (closed) return;
  boolean say = Sides.told(Sides.file, lies, strip, map);
  if (!ready || said == say) return;
  said = say; osd(said, NAME);
 } };

 /** A card that is no split window of Android (seats, a call, an answer): the engine does not hear of it but from us. */
 private void beside() {
  if (!ready || closed) return;
  long t = SystemClock.uptimeMillis();
  if (Settings.System.getInt(app.getContentResolver(), "split_screen_status", 0) == 1) { ours = false; return; }
  if (card ? laid : !ours) return;
  boolean waits = t - asked < 700;   // it takes a moment, and its log another
  if (!card && !laid && !waits) { ours = false; return; }
  if (waits && last == card) { ui.removeCallbacks(again); ui.postDelayed(again, 750); return; }
  asked = t; last = card; ours = true; split(card);
  ui.removeCallbacks(again); ui.postDelayed(again, 750);
 }
 private final Runnable again = new Runnable() { public void run() { beside(); } };
 private void split(boolean on) {
  try {
   Constructor<?> c = code.loadClass("com.mnsoft.navi.ai").getDeclaredConstructor(); c.setAccessible(true); Object o = c.newInstance();
   Method m = o.getClass().getDeclaredMethod("onChangeOnOff", boolean.class); m.setAccessible(true); m.invoke(o, on); Log.i(Entry.TAG, "layout beside a card " + on);
  } catch (Exception e) { Log.w(Entry.TAG, "layout not changed", e); }
 }
 private void osd(boolean on, String name) {
  try { code.loadClass("com.mnsoft.navi.util.b").getDeclaredMethod("a", int.class, int.class, int.class, int.class, String.class).invoke(null, OSD, 0, on ? 1 : 0, 0, name); Log.i(Entry.TAG, "strip to the engine " + on); }
  catch (Exception e) { Log.w(Entry.TAG, "strip not told", e); }
 }
 /** Android's notices no longer move the engine's boxes. What else its listener did stays: a turn's notice that a finger closed. */
 private void quiet() {
  try {
   final Class<?> ab = code.loadClass("com.mnsoft.navi.ab"); Field mine = ab.getDeclaredField("lW"); mine.setAccessible(true);
   Method get = ab.getDeclaredMethod("ht"); get.setAccessible(true); Object manager = get.invoke(null), old = mine.get(null);
   if (old != null && Proxy.isProxyClass(old.getClass())) return;
   Class<?> kind = mine.getType();
   Object own = Proxy.newProxyInstance(kind.getClassLoader() == null ? code : kind.getClassLoader(), new Class<?>[] {kind}, new InvocationHandler() {
    public Object invoke(Object p, Method m, Object[] a) {
     if (m.getDeclaringClass() == Object.class) return m.getName().equals("equals") ? (Object) (p == a[0]) : m.getName().equals("hashCode") ? (Object) System.identityHashCode(p) : "neevc5g";
     try {
      if ("onNotiStatusChanged".equals(m.getName()) && (Integer) a[1] != 1 && ((android.service.notification.StatusBarNotification) a[0]).getId() == 730 && ((Integer) a[2] == 1 || (Integer) a[2] == 2)) closedByHand();
     } catch (RuntimeException e) { Log.w(Entry.TAG, "notice", e); }
     return null;
    } });
   if (old != null) manager.getClass().getMethod("unregisterNotiListener", kind).invoke(manager, old);
   manager.getClass().getMethod("registerNotiListener", kind).invoke(manager, own); mine.set(null, own);
   Log.i(Entry.TAG, "notices of Android do not move the boxes");
  } catch (Exception e) { Log.w(Entry.TAG, "listener for notices stays", e); }
 }
 private void closedByHand() {
  try { code.loadClass("com.mnsoft.navi.util.k").getDeclaredMethod("a", int.class, double.class, double.class, String.class).invoke(null, 5013, 0d, 0d, null); }
  catch (Exception e) { Log.w(Entry.TAG, "notice closed", e); }
 }
}
