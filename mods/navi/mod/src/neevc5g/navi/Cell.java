/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.text.TextPaint;
import android.text.TextUtils;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;

import java.util.Set;

/** Picture, title and a second line at the right end of the bar, and how much of the song is over as a thin line along
 * the top. The ground under it (also its day and night colours) is the engine's own; both are dark, so the texts have
 * one colour. A press opens the screen of what plays, a long one the theme's settings. */
final class Cell extends View implements Media.Seen, Scene.Seen {
 // WIDE: as far as it goes when the climate strip stands at the right edge. The view is always as wide: where a view lies over
 // the map's surface is worked out with a layout only, not while it slides.
 static final int WIDE = 473 + Right.STRIP, W = 473, H = 90, ART = 91, TEXT = 110, END = 455, DARK = 0xb3050a11;   // DARK: measured, what the engine lays over the rest
 static final int LINE = 4, ROUND = 16, HOLD = 600, ROW = 30000, CLEAR = 150, SEEN = 0, PRESSED = 153;   // ms: the theme's own bar opened its settings after 600. A press: all of the part at 60 % (the real ccNC), gone with the finger
 private final Paint picture = new Paint(Paint.FILTER_BITMAP_FLAG), line = new Paint();
 private final int slop;
 private final TextPaint big = new TextPaint(Paint.ANTI_ALIAS_FLAG), small = new TextPaint(Paint.ANTI_ALIAS_FLAG);
 private final Handler ui = new Handler(Looper.getMainLooper());
 private final Bitmap none;
 private final Media media;
 private final Scene scene;
 private final Signs signs; private final Edge edge; final Motion motion; final Fold fold; Goal goal;
 private String title = "", second = "", top, under;   // the last two: as they fit
 private Bitmap art, cover;
 private float part = -1, downX, downY;
 private int kind, end = -1, over = -1;               // over: the line's length in points, -1 none
 private boolean front, down, held, dim, taken;   // taken: a message of the engine lies over the whole row
 private final float by = 0;         // the bottom row does not move for the climate strips (they end above it)
 private long drawn;                 // when the engine's first map is there: it names the screen before it draws it

 Cell(Activity a, Bitmap none, Set<String> pieces, Tap tap, Edge edge) {
  super(a);
  this.none = none;
  Typeface f = Typeface.DEFAULT;
  try { f = Fonts.regular(Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")); } catch (RuntimeException e) { }
  big.setTypeface(f); big.setTextSize(28); big.setColor(0xffd1d1d1);
  small.setTypeface(f); small.setTextSize(28); small.setColor(0x99d1d1d1);
  line.setColor(0xfff7b563);
  slop = ViewConfiguration.get(a).getScaledTouchSlop();
  setVisibility(INVISIBLE);
  media = new Media(a, ui, this);
  scene = new Scene(ui, this, pieces);
  signs = new Signs(a.getApplicationContext(), ui); motion = new Motion(a, ui, signs, tap); fold = new Fold(a); this.edge = edge;
 }

 void front(boolean yes) { front = yes; look(); motion.front(yes); fold.front(yes); signs.front(yes); Seek.front(yes); }
 /** What the theme covers of our right end: nothing any more when it says where its strip is, and we slide. */
 private int covered() { return by > 0 ? 0 : getPaddingRight(); }
 void close() { front = false; look(); Seek.close(); scene.close(); fold.close(); motion.close(); signs.close(); }
 public void picture(boolean shown, boolean more) { motion.picture(shown, more); }
 /** While a route is searched the engine has the whole row, and we would lie over it. Never longer than ROW: its end may have been missed. Back when the message is off the glass: the engine names its end a frame or two before (CLEAR ms). */
 public void row(boolean taken) { ui.removeCallbacks(back); if (taken) this.taken = true; ui.postDelayed(back, taken ? ROW : CLEAR); look(); }
 private final Runnable back = new Runnable() { public void run() { taken = false; look(); } };
 /** The engine shows its bar on the map screen; with the map moved by hand, and on a few more screens, a bottom in three pieces. */
 public void scene(int kind, boolean dim) {
  edge.map(kind == Scene.BAR); Right.alive(); if (goal != null) goal.scene(kind == Scene.BAR); fold.scene(kind == Scene.BAR, dim);
  if (dim != this.dim) { this.dim = dim; let(); invalidate(); }
  if (kind != this.kind) { boolean round = kind == Scene.PIECES, was = this.kind == Scene.PIECES; this.kind = kind; if (round != was) { cover = null; invalidate(); } }
  look();
 }
 private void look() {
  View w = getRootView();
  boolean show = front && kind != Scene.NONE && w != null && w.getWidth() >= 1900;   // in a split window (1280) there is no room for it
  if (front) scene.open();
  if (kind != Scene.NONE && drawn == 0) { drawn = SystemClock.uptimeMillis() + 2500; ui.postDelayed(new Runnable() { public void run() { look(); } }, 2500); }
  show &= SystemClock.uptimeMillis() >= drawn;
  media.watch(show); boolean under = taken && !Seek.draws(); show &= !under; if (goal != null) goal.under(under);   // our own message lies over this part, and fades
  if (show != (getVisibility() == VISIBLE)) {
   setVisibility(show ? VISIBLE : INVISIBLE);
   // Where nothing lies over the map's surface is left out when the screen is put together, and that is worked out only with a layout.
   if (getParent() != null) getParent().requestTransparentRegion(this);
  }
  if (!show) let();
 }
 @Override protected void onSizeChanged(int w, int h, int ow, int oh) { super.onSizeChanged(w, h, ow, oh); later(); }
 @Override protected void onAttachedToWindow() {
  super.onAttachedToWindow();
  getRootView().addOnLayoutChangeListener(new OnLayoutChangeListener() {
   public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) { if (r - l != or - ol) later(); } });
  later();
 }
 private void later() { ui.post(new Runnable() { public void run() { look(); } }); }

 public void media(String title, String second, Bitmap art) {
  if (TextUtils.equals(title, this.title) && TextUtils.equals(second, this.second) && art == this.art) return;   // the sources repeat themselves every second
  this.title = title; this.second = second; top = null; if (art != this.art) { this.art = art; cover = null; } invalidate();
 }
 public void part(float part) { this.part = part; if (length() != over) invalidate(ART, 0, WIDE, LINE); }   // no more than the line, and only when it is another point long
 /** The theme says with our padding how much of our right end its climate bar covers. */
 private int length() { return part < 0 ? -1 : Math.round(part * (W - covered() - ART)); }

 @Override protected void onDraw(Canvas c) {
  c.translate(Right.STRIP - by, 0);
  if (down) c.saveLayerAlpha(0, 0, W, H, PRESSED, Canvas.ALL_SAVE_FLAG); else if (dim) c.saveLayer(0, 0, W, H, null, Canvas.ALL_SAVE_FLAG);
  if (cover == null) cover = cover();
  c.drawBitmap(cover, 0, 0, null);
  int e = END - covered();
  boolean two = second != null && second.length() > 0;
  if (top == null || e != end) { end = e; top = cut(title, big, e); under = two ? cut(second, small, e) : ""; }
  c.drawText(top, TEXT, two ? 37 : 55, big);
  if (two) c.drawText(under, TEXT, 74, small);
  over = length();
  if (over > 0) c.drawRect(ART, 0, ART + over, LINE, line);
  if (down) c.restore(); else if (dim) { c.drawColor(DARK, PorterDuff.Mode.SRC_ATOP); c.restore(); }   // the bar under it is darkened by the engine
 }
 /** From the left end to x, the upper left corner round where our part stands alone. */
 private void corner(Path p, int x) {
  float r = kind == Scene.PIECES ? ROUND : 0;
  p.addRoundRect(new RectF(0, 0, x, H), new float[] {r, r, 0, 0, 0, 0, 0, 0}, Path.Direction.CW);
 }
 /** The middle of the picture, or the play mark on a slightly darker ground. Made once a picture. */
 private Bitmap cover() {
  Bitmap b = Bitmap.createBitmap(ART, H, Bitmap.Config.ARGB_8888); Canvas c = new Canvas(b); Path p = new Path(); corner(p, ART);
  Paint a = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  if (art != null) {
   float s = Math.min(art.getWidth(), art.getHeight()); Matrix m = new Matrix();
   m.setTranslate(-(art.getWidth() - s) / 2, -(art.getHeight() - s) / 2); m.postScale(ART / s, ART / s);
   Shader t = new BitmapShader(art, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); t.setLocalMatrix(m); a.setShader(t); c.drawPath(p, a);
  } else {
   a.setColor(0x1f000000); c.drawPath(p, a);
   a.setColor(0x12ffffff); c.drawRect(ART - 1, 0, ART, H, a);
   if (none != null) c.drawBitmap(none, 0, 0, picture);
  }
  return b;
 }
 private static String cut(String s, TextPaint p, int end) { return s == null ? "" : TextUtils.ellipsize(s, p, end - TEXT, TextUtils.TruncateAt.END).toString(); }

 private final Runnable hold = new Runnable() { public void run() {
  if (!down) return;
  held = true; down = false; invalidate();
  try { getContext().startActivity(new Intent().setClassName("kr.blackr.customsplit", "kr.blackr.split.SettingsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
  catch (RuntimeException e) { }   // no theme: nothing happens
 } };
 private final Runnable up = new Runnable() { public void run() { down = false; invalidate(); } };
 /** The finger is off, or no longer ours. */
 private void let() { ui.removeCallbacks(hold); ui.removeCallbacks(up); if (down) { down = false; invalidate(); } }

 @Override public boolean onTouchEvent(MotionEvent e) {
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN: if (dim || taken || e.getX() < Right.STRIP - by) return false;   // for the engine: beside its window closes it; left of us is its own row
    let(); held = false; down = true; downX = e.getX(); downY = e.getY(); ui.postDelayed(hold, HOLD); invalidate(); return true;
   case MotionEvent.ACTION_MOVE:
    if (Math.abs(e.getX() - downX) > slop || Math.abs(e.getY() - downY) > slop) ui.removeCallbacks(hold);
    return true;
   case MotionEvent.ACTION_CANCEL: let(); return true;
   case MotionEvent.ACTION_UP:
    ui.removeCallbacks(hold);
    if (held || !down) return true;   // the long press was all of it
    if (e.getX() >= Right.STRIP - by && e.getY() >= 0 && e.getX() < getWidth() && e.getY() < getHeight()) media.open();
    ui.postDelayed(up, SEEN); return true;
  }
  return true;
 }
}
