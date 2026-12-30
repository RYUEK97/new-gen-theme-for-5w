/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import java.io.File;

/** The engine's message over the whole bottom row (a way is searched, searched again, and what else it says there) as the real ccNC has it:
 * a flat panel, four moving bars and one line in our typeface, coming and going in a short fade (SeekLook). What it says, and whether it is
 * there, is read from the engine with each of its frames (native/seek.c); the engine's own panel is out of sight meanwhile, and in sight as
 * before whenever this cannot be drawn. It takes no finger, and without a message nothing is drawn or timed. */
final class Seek extends View {
 private static final int HIDDEN = 0x10000, TOLD = 0x20000, LOOK = 1000;
 private static native int read(boolean ours, String[] to);
 private static volatile boolean loaded, alive;                 // alive: the engine is the one we know
 private static volatile Seek now;
 static void load(File dir) { try { System.load(new File(dir, "libseek.so").getPath()); loaded = true; } catch (Throwable t) { Log.w(Entry.TAG, "seek: no library", t); } }

 private final Handler ui = new Handler(Looper.getMainLooper());
 private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG); private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Typeface stock;
 private volatile boolean able;                                  // to be seen now: the map in front, and the view has its place
 private boolean front, closed, shown, bars; private String said = "", cut; private int cutTo; private long since;
 private final String[] got = new String[1]; private int up;     // the drawing thread's

 private Seek(Activity a) {
  super(a); Typeface f = Typeface.DEFAULT; try { f = Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"); } catch (RuntimeException e) { }
  stock = f; text.setColor(SeekLook.WORDS); setVisibility(INVISIBLE);
 }
 /** Above everything else of ours, so it is added last. */
 static void add(Activity a) {
  close();
  try {
   Seek s = new Seek(a);
   ((ViewGroup) a.findViewById(android.R.id.content)).addView(s, new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, SeekLook.H, Gravity.BOTTOM));
   now = s;
  } catch (RuntimeException e) { Log.w(Entry.TAG, "the search message stays the engine's", e); }
 }
 static void close() {
  Seek s = now; now = null; if (s == null) return;
  s.closed = true; s.look(); s.gone(); ViewGroup p = (ViewGroup) s.getParent(); if (p != null) p.removeView(s);
 }
 static void front(boolean yes) { Seek s = now; if (s == null) return; s.front = yes; s.look(); if (!yes) s.gone(); }   // the camera, home, another app: at once
 /** Our panel is what is seen of such a message: nothing of ours has to make way for it. */
 static boolean draws() { Seek s = now; return s != null && alive && s.able; }

 private void look() { able = front && !closed && loaded && getWidth() > 0; ui.removeCallbacks(glass); if (able) glass.run(); }
 /** The engine's frames are asked for as soon as it has a drawing thread, and again when that thread began anew. */
 private final Runnable glass = new Runnable() { public void run() { if (!able || !loaded) return; Motion.glass(); ui.postDelayed(this, LOOK); } };
 @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); cut = null; ui.post(new Runnable() { public void run() { look(); } }); }

 /** The engine's drawing thread has a frame ready. True: it is not for the eye, for the engine's own panel is still in it. */
 static boolean frame() { Seek s = now; return s != null && loaded && s.ask(); }
 private boolean ask() {
  boolean ours = able; int r;
  try { r = read(ours, got); } catch (Throwable e) { loaded = alive = false; Log.w(Entry.TAG, "seek", e); tell(0, null); return false; }
  if (r == -4) loaded = false;
  alive = r >= 0; if (r < 0 || !ours) r = 0;
  final int id = r & 0xffff;
  if (id != up || (r & TOLD) != 0) { up = id; tell(id, got[0]); }
  return (r & HIDDEN) != 0;
 }
 private void tell(final int id, final String words) { ui.post(new Runnable() { public void run() { if (closed) return; if (id == 0) leave(); else come(id, words); } }); }

 private void come(int id, String words) {
  if (!able) return;
  boolean b = SeekLook.bars(id); String s = SeekLook.line(words);
  if (!shown || b != bars || !s.equals(said)) { bars = b; said = s; cut = null; invalidate(); }
  if (shown) return;
  shown = true; since = SystemClock.uptimeMillis(); animate().cancel();
  if (getVisibility() != VISIBLE) { setAlpha(0); setVisibility(VISIBLE); region(); }
  animate().alpha(1).setDuration(SeekLook.FADE).withEndAction(null);
 }
 private void leave() {
  if (!shown) return;
  shown = false; animate().cancel();
  animate().alpha(0).setDuration(SeekLook.FADE).withEndAction(new Runnable() { public void run() { if (!shown) gone(); } });
 }
 private void gone() { shown = false; animate().cancel(); if (getVisibility() == VISIBLE) { setVisibility(INVISIBLE); region(); } }
 private void region() { if (getParent() != null) getParent().requestTransparentRegion(this); }   // as in Cell

 private void fit() {
  int w = getWidth(); text.setTypeface(Fonts.regular(stock)); text.setTextSize(SeekLook.SIZE);
  float room = SeekLook.room(w, bars); text.setTextSize(SeekLook.size(text.measureText(said), room));
  cut = TextUtils.ellipsize(said, text, room, TextUtils.TruncateAt.END).toString(); cutTo = w;
 }
 @Override protected void onDraw(Canvas c) {
  int w = getWidth(), h = getHeight(), l = SeekLook.LINE; if (cut == null || cutTo != w) fit();
  c.drawColor(SeekLook.EDGE); fill.setColor(SeekLook.GROUND); c.drawRect(l, l, w - l, h - l, fill);
  float x = SeekLook.start(w, text.measureText(cut), bars);
  Paint.FontMetrics m = text.getFontMetrics(); c.drawText(cut, SeekLook.words(x, bars), Math.round(h / 2f + capital(m) / 2), text);
  if (!bars) return;
  int s = SeekLook.step(SystemClock.uptimeMillis() - since), y = (h - SeekLook.SIGN) / 2; fill.setColor(SeekLook.BARS);
  for (int i = 0; i < 4; i++) c.drawRect(x + SeekLook.left(i), y + SeekLook.top(s, i), x + SeekLook.right(i), y + SeekLook.bottom(s, i), fill);
  if (getVisibility() == VISIBLE) postInvalidateDelayed(SeekLook.STEP, (int) x - 1, y - 1, (int) x + SeekLook.SIGN + 1, y + SeekLook.SIGN + 1);
 }
 /** How high the letters stand over their line: Hangul fills some 0.72 of its size in both faces, and reaches a little below the line. */
 private float capital(Paint.FontMetrics m) { return text.getTextSize() * .72f; }
}
