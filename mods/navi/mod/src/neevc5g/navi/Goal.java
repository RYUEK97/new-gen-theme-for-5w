/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import java.io.File;

/** The texts of the middle cell of the bottom row: how far and when, and the place or the goal beside the engine's mark, in our
 * typeface and as the real ccNC has them. Our screen file leaves the engine's own texts of that cell out; what they say is read from the
 * engine (native/goal.c) on its drawing thread, four times a second at most (the words beside the mark, one call, a little oftener) and only while it draws. Everything else of the cell,
 * the cross, the mark, the ground and the touches, is the engine's: this takes no finger. */
final class Goal extends View {
 static final int LEFT = 597, WIDE = 800, H = 90, BASE = 57;       // on the glass from x 597; the letters stand on y 687
 private static final int MIDDLE = 778 - LEFT, WORDS = 1049 - LEFT, ALONE = 629 - LEFT, END = 1384 - LEFT;   // the two numbers are centred between the cross and the line; ALONE: no way, the mark stands at the left
 private static final int UNIT = 4, APART = 22, EVERY = 250, SELDOM = 1000, SOON = 80, FADE = 450, LOOK = 1000;
 private static final int TEXT = 0xffeef1f3, SOFT = 0xffd9dee3;
 static native int read(String[] to);
 static native String name();
 private static boolean loaded;
 static void load(File dir) { try { System.load(new File(dir, "libgoal.so").getPath()); loaded = true; } catch (Throwable t) { Log.w(Entry.TAG, "goal: no library", t); } }
 private static volatile Goal now;

 private final Activity owner; private final Handler ui; private final GoalMode mode;
 private final TextPaint strong = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG), light = new TextPaint(strong), place = new TextPaint(strong);
 private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG); private final RectF box = new RectF();
 private String far = "", at = "", left = "", name = "", cut; private int battery = -2, cutTo;
 private volatile boolean front, bar, drawn; private boolean ours = true, dim, closed, opened, split;   // ours: the screens are ours, the engine draws no texts there; drawn: the engine has shown a frame since we are in front, before that its glass is black
 private int stops; private int what = -1, old = -1; private long since;
 // the drawing thread's
 private final String[] got = new String[4]; private String[] last = new String[4]; private int soc = -9; private long read, asked; private volatile boolean again;   // again: the bar is back, read at the next frame

 Goal(Activity a, Handler ui, File dir) {
  super(a); owner = a; this.ui = ui; mode = new GoalMode(new File(dir, "neevc5g.goal"));
  Typeface f = Typeface.DEFAULT; try { f = Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"); } catch (RuntimeException e) { }
  strong.setTypeface(Fonts.medium(f)); strong.setTextSize(35); light.setTypeface(Fonts.regular(f)); light.setTextSize(26); place.setTypeface(Fonts.regular(f)); place.setTextSize(28.5f);
  line.setStyle(Paint.Style.STROKE); line.setStrokeWidth(2); setVisibility(INVISIBLE); now = this;
 }
 static FrameLayout.LayoutParams place() { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(WIDE, H, Gravity.LEFT | Gravity.BOTTOM); p.leftMargin = LEFT; return p; }
 void close() { closed = true; if (now == this) now = null; front = false; ui.removeCallbacks(turn); ui.removeCallbacks(glass); }
 void front(boolean yes) { if (!yes || !front) drawn = false; front = yes; ui.removeCallbacks(glass); if (yes) glass.run(); look(); }
 /** Which screen the engine shows (Scene): its bar on the map. */
 void scene(boolean bar) { if (bar && !this.bar) again = true; this.bar = bar; look(); }
 /** A window of the engine darkens its bar, beside a card too: this cell lies in the engine's own part. Any thread. */
 static void dark(final boolean yes) { final Goal g = now; if (g != null) g.ui.post(new Runnable() { public void run() { if (g.dim != yes) { g.dim = yes; g.invalidate(); } } }); }
 GoalMode mode() { return mode; }
 GoalChoice choice;
 /** The engine's log (Scene): its window on the way is open or not. Any thread. */
 static void window(final boolean open) { final Goal g = now; if (g != null) g.ui.post(new Runnable() { public void run() { if (g.closed || open == g.opened) return; g.opened = open; g.choice(); } }); }
 /** The engine has its layout beside a card. */
 static void beside(final boolean yes) { final Goal g = now; if (g != null) g.ui.post(new Runnable() { public void run() { g.split = yes; g.choice(); } }); }
 private void choice() { if (choice != null) choice.show(opened && front && bar && ours && !closed, split ? 638 : 958, GoalMode.top(stops)); }
 /** Chosen: at once, and kept. */
 void time(int s) { mode.time(s); look(); }
 void choose(int m) { mode.set(m); old = -1; what = -1; next(false); look(); invalidate(); }

 /** The engine's drawing thread has shown a frame. */
 static void frame() { Goal g = now; if (g == null || !loaded || !g.front) return; g.look(SystemClock.uptimeMillis()); if (!g.drawn) { g.drawn = true; g.ui.post(g.first); } }
 private final Runnable first = new Runnable() { public void run() { if (!closed) look(); } };
 private void look(long t) {
  final boolean bar = this.bar; if (again) { again = false; read = asked = 0; }
  if (t - asked < (bar ? SOON : SELDOM)) return;   // the engine changes its mark in one frame: the words beside it follow at once
  asked = t;
  if (t - read < EVERY) try { if (TextUtils.equals(name(), last[3])) return; } catch (Throwable e) { broken(e); return; }
  read = t;
  final int b;
  final int all; try { all = read(got); b = all < 0 ? all : (short) all; } catch (Throwable e) { broken(e); return; }
  if (b == -3) return;
  boolean same = all == soc; for (int i = 0; i < 4 && same; i++) same = TextUtils.equals(got[i], last[i]);
  if (same) return;
  soc = all; final String[] n = got.clone(); last = n;
  ui.post(new Runnable() { public void run() { if (!closed) { stops = all < 0 ? 0 : all >> 16; told(n, b); } } });
 }
 /** Nothing more can be read: no old text stays. */
 private void broken(Throwable e) { loaded = false; Log.w(Entry.TAG, "goal", e); ui.post(new Runnable() { public void run() { if (!closed) { stops = 0; told(new String[4], -2); } } }); }
 private static String s(String x) { return x == null ? "" : x.trim(); }
 private final GoalMode.Last kept = new GoalMode.Last();
 private void told(String[] n, int b) {
  far = s(n[0]); at = s(n[1]); left = s(n[2]); String p = s(n[3]); if (!p.equals(name)) { name = p; cut = null; }
  battery = kept.of(b, SystemClock.uptimeMillis()); next(false); look(); invalidate();
 }
 private boolean way() { return battery != -2 && far.length() > 0; }
 /** The glass of the engine's thread is asked for as soon as there is one, and again when that thread began anew. */
 private final Runnable glass = new Runnable() { public void run() { ui.removeCallbacks(this); if (closed || !front) return; Motion.glass(); boolean o = Entry.ours(); if (o != ours) { ours = o; look(); } ui.postDelayed(this, LOOK); } };
 /** The engine's own message lies over the whole row (ours does not stand there): no words of ours on it. */
 void under(boolean yes) { if (under != yes) { under = yes; look(); } }
 private boolean under;
 private void look() {
  boolean show = front && drawn && bar && ours && !closed && !under;
  if (show != (getVisibility() == VISIBLE)) {
   setVisibility(show ? VISIBLE : INVISIBLE);
   if (getParent() != null) getParent().requestTransparentRegion(this);   // as in Cell
  }
  choice(); ui.removeCallbacks(turn); if (show && way() && mode.turns()) ui.postDelayed(turn, Math.max(0, since + mode.time() * 1000 - SystemClock.uptimeMillis()));   // from the last change on: new values while driving do not put it off
 }
 private final Runnable turn = new Runnable() { public void run() { if (closed || getVisibility() != VISIBLE || !way()) return; next(true); look(); } };
 /** What stands there; with a turn the other pair, the old one fades away. */
 private void next(boolean turned) {
  int n = mode.shown(what, turned);
  if (n == what) return;
  old = turned ? what : -1; what = n; since = SystemClock.uptimeMillis(); invalidate();
 }

 private static int mix(int c, int alpha) { return (c & 0xffffff) | Math.round((c >>> 24) * alpha / 255f) << 24; }
 /** Under a window of the engine: as dark as it makes its own row. */
 private int seen(int c, int alpha) {
  if (dim) { float k = (Cell.DARK >>> 24) / 255f; int o = 0; for (int s = 0; s <= 16; s += 8) o |= Math.round((c >> s & 255) * (1 - k) + (Cell.DARK >> s & 255) * k) << s; c = 0xff000000 | o; }
  return mix(c, alpha);
 }
 @Override protected void onDraw(Canvas c) {
  if (way()) {
   float f = old < 0 ? 1 : Math.min(1, (SystemClock.uptimeMillis() - since) / (float) FADE);
   if (f < 1) { both(c, old, Math.round(255 * (1 - f) * (1 - f))); postInvalidateOnAnimation(); } else old = -1;
   both(c, what, f < 1 ? Math.round(255 * f * f) : 255);
  }
  if (name.length() > 0) {
   int from = battery == -2 ? ALONE : WORDS, to = Math.min(END, owner.getWindow().getDecorView().getWidth() - LEFT - 20);
   if (cut == null || cutTo != to - from) { cutTo = to - from; cut = TextUtils.ellipsize(name, place, Math.max(0, to - from), TextUtils.TruncateAt.END).toString(); }
   place.setColor(seen(TEXT, 255)); c.drawText(cut, from, BASE - 2, place);
  }
 }
 /** The two that stand together, in the middle of their place. */
 private void both(Canvas c, int what, int alpha) {
  int[] two = mode.pair(what, battery); float all = -APART;
  for (int m : two) all += APART + wide(said(m), icon(m));
  float x = MIDDLE - all / 2; for (int m : two) { draw(c, said(m), x, alpha, icon(m)); x += wide(said(m), icon(m)) + APART; }
 }
 private String said(int m) { return m == GoalMode.FAR ? far : m == GoalMode.LEFT ? left : m == GoalMode.BATTERY ? GoalMode.percent(battery) : at; }
 private static boolean icon(int m) { return m == GoalMode.BATTERY; }
 private static final int ICON = 38;
 private float wide(String s, boolean icon) {
  float x = icon ? ICON : 0; boolean first = true;
  for (String r : GoalMode.runs(s)) { boolean d = GoalMode.strong(r); if (!first) x += UNIT; x += (d ? strong : light).measureText(r); first = false; }
  return x;
 }
 private void draw(Canvas c, String s, float x, int alpha, boolean icon) {
  strong.setColor(seen(TEXT, alpha)); light.setColor(seen(SOFT, alpha));
  if (icon) {   // a battery, lying
   line.setStyle(Paint.Style.STROKE); line.setColor(seen(TEXT, alpha)); box.set(x + 1, BASE - 18, x + 25, BASE - 4); c.drawRoundRect(box, 3, 3, line);
   line.setStyle(Paint.Style.FILL); box.set(x + 27, BASE - 14, x + 30, BASE - 8); c.drawRect(box, line);
   if (battery > 0) { box.set(x + 4, BASE - 15, x + 4 + 18 * battery / 100f, BASE - 7); c.drawRect(box, line); }
   x += ICON;
  }
  boolean first = true;
  for (String r : GoalMode.runs(s)) { boolean d = GoalMode.strong(r); if (!first) x += UNIT; TextPaint p = d ? strong : light; c.drawText(r, x, BASE, p); x += p.measureText(r); first = false; }
 }
}
