/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.Interpolator;
import android.widget.FrameLayout;
import java.nio.ByteBuffer;






final class Motion extends View implements Glass.Seen, Runnable {
 private static final int WIDE = 1920 - Glass.LEFT + Right.STRIP, WAY = 1920 - Glass.LEFT, ROUND = 12;
 private static final int IN = 280, OUT = 250, WAIT = 60, LOOK = 5000, LAST = 1500;   // ms: as the theme's widget; time for the word to the theme; for the engine's frame; for the first one after
 private static volatile Motion now;
 private final Activity owner; private final Handler ui; private final Signs signs; private final Tap tap;
 private final Interpolator curve = new AccelerateDecelerateInterpolator();
 private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); private final RectF room = new RectF();
 private volatile Glass glass; private volatile long until;     // until: how long a frame is looked for
 private volatile Bitmap copy; private Object look; private boolean shown, more, told, moving, leaving, in, closed; private int left; private float x; private long begun;

 Motion(Activity a, Handler ui, Signs signs, Tap tap) { super(a); owner = a; this.ui = ui; this.signs = signs; this.tap = tap; setVisibility(INVISIBLE); tap.motion(this); now = this; }
 static FrameLayout.LayoutParams place() { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(WIDE, Glass.H, Gravity.RIGHT | Gravity.TOP); p.topMargin = Glass.TOP; return p; }
 void close() { closed = true; if (now == this) now = null; stop(); Glass g = glass; glass = null; if (g != null) g.close(); }
 /** The map leaves the screen. */
 void front(boolean yes) { if (!yes) stop(); }

 /** The engine's log says that a picture comes or goes: its next frames will tell. Any thread. */
 static void hint(boolean yes) {
  Centre.soon();
  Motion m = now; if (m == null || m.closed) return;
  Glass g = m.glass; if (g == null || !g.there()) m.glass = g = Glass.open(m.owner, m);
  if (g == null) return;
  if (!yes && m.copy == null) { g.rest(); m.until = 0; return; }
  m.until = SystemClock.uptimeMillis() + LOOK; g.look(yes, Glass.LEFT - Right.strip(), LOOK);
 }
 /** Between the engine and EGL from now on, for whoever wants its frames only (Goal). The main thread. */
 static void glass() { Motion m = now; if (m == null || m.closed) return; Glass g = m.glass; if (g == null || !g.there()) m.glass = Glass.open(m.owner, m); }
 /** A list page with buttons below it is in front (or no longer): the engine's frames tell what its stock buttons are. False: they cannot be read here. */
 static boolean keys(boolean yes) {
  Motion m = now; if (m == null || m.closed) return false;
  Glass g = m.glass; if (!yes) { if (g != null) g.keys(false); return true; }
  if (g == null || !g.there()) m.glass = g = Glass.open(m.owner, m);
  if (g == null) return false;
  g.keys(true); return true;
 }
 /** A page of this kind (Full) is in front, shown from the top of the glass; NONE: no longer. */
 static void page(int kind) {
  Motion m = now; if (m == null || m.closed) return;
  Glass g = m.glass;
  if (kind != Full.NONE && (g == null || !g.there())) m.glass = g = Glass.open(m.owner, m);
  if (g != null) g.page(kind);
 }
 public void keys(int state) { Low.keys(state); }   // the engine's thread
 /** A finger is on the picture: it will go. */
 void touched() { if (told && !moving && copy != null) renew(true); }
 /** What Scene says, a little later than the hint: whether there is a picture on the map screen. */
 void picture(boolean shown, boolean more) {
  this.shown = shown; this.more = more; ui.removeCallbacks(plain);
  if (leaving) return;
  if (told == shown) { if (!moving) tell(0, 0); return; }
  long t = SystemClock.uptimeMillis();
  if (t < until) ui.postDelayed(plain, until - t); else plain.run();
 }
 /** No movement: as it was before there was one. */
 private final Runnable plain = new Runnable() { public void run() {
  if (closed) return;
  Glass g = glass; if (g != null) g.rest(); until = 0;
  if (!shown) { stop(); copy = null; }
  tell(0, 0);
 } };
 private void tell(long at, int ms) { told = shown; Centre.picture(shown); signs.picture(shown, more && ms == 0, at, ms, left); tap.show(shown); }

 // the engine's thread
 public void come(final ByteBuffer b, final int left) { ui.post(new Runnable() { public void run() { came(b, left); } }); }
 public void fresh(final ByteBuffer b) { ui.post(new Runnable() { public void run() {
  Glass g = glass; Bitmap c = copy;
  if (!closed && !moving && c != null) try { b.rewind(); c.copyPixelsFromBuffer(b); } catch (RuntimeException e) { }
  if (g != null) g.read();
 } }); }
 public void gone() { ui.post(new Runnable() { public void run() { went(); } }); }
 public void shown() { ui.post(new Runnable() { public void run() { if (closed) return; if (leaving) leave.run(); else if (in && !moving) after(); } }); }

 private void came(ByteBuffer b, int left) {
  until = 0; ui.removeCallbacks(plain); if (closed) return;
  stop0(); shown = true; this.left = left;
  try {
   if (copy == null) copy = Bitmap.createBitmap(Glass.W, Glass.H, Bitmap.Config.ARGB_8888);
   b.rewind(); copy.copyPixelsFromBuffer(b); copy.setHasAlpha(false);
   Shader s = new BitmapShader(copy, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP); Matrix m = new Matrix(); m.setScale(1, -1); m.postTranslate(0, Glass.H); s.setLocalMatrix(m); paint.setShader(s);   // GL has the lowest line first
  } catch (Throwable e) { Log.w(Entry.TAG, "no copy of the picture", e); copy = null; free(); tell(0, 0); return; }
  look = Clock.look(); start(true, WAY, WAIT);
 }
 private void went() {
  until = 0; ui.removeCallbacks(plain); renew(false); if (closed) return;
  boolean still = moving; float from = x; stop0(); shown = false; left = Glass.LEFT - Right.strip();
  if (copy == null || !Clock.look().equals(look)) { free(); copy = null; tell(0, 0); return; }
  // the copy stands in for it until the first frame without it is on the glass: else the old frame would be seen again behind it
  in = false; leaving = true; x = still ? from : 0; setVisibility(VISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this); invalidate(); ui.postDelayed(leave, LAST);
  postOnAnimation(new Runnable() { public void run() { postOnAnimation(new Runnable() { public void run() { free(); } }); } });   // the copy is on the glass by then
 }
 private final Runnable leave = new Runnable() { public void run() { ui.removeCallbacks(this); if (!leaving || closed) return; leaving = false; start(false, x, WAIT); } };
 private void start(boolean in, float from, int wait) {
  this.in = in; moving = true; x = from; begun = SystemClock.uptimeMillis() + wait;
  setVisibility(VISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this); invalidate();
  Log.i(Entry.TAG, "the picture slides " + (in ? "in" : "out")); tell(begun, in ? IN : OUT); postOnAnimation(this);
 }
 /** Each frame of the movement. */
 public void run() {
  if (!moving) return;
  float f = Math.min(1, Math.max(0, (SystemClock.uptimeMillis() - begun) / (float) (in ? IN : OUT))), g = curve.getInterpolation(f);
  x = in ? WAY * (1 - g) : Math.max(x, WAY * g); invalidate();
  if (f < 1) { postOnAnimation(this); return; }
  moving = false;
  if (!in) { hide(); copy = null; paint.setShader(null); return; }
  free(); ui.postDelayed(last, LAST); renew(true);
 }
 /** The engine's own picture is on the glass, or will be with the next line of it. */
 private void after() { ui.removeCallbacks(last); ui.postDelayed(last, 50); }
 private final Runnable last = new Runnable() { public void run() { if (!moving && !leaving) hide(); } };
 private void hide() { ui.removeCallbacks(last); if (getVisibility() == VISIBLE) { setVisibility(INVISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this); } }
 private void free() { Glass g = glass; if (g != null) g.free(); }
 private void renew(boolean yes) { Glass g = glass; if (g != null) g.renew(yes); }
 private void stop0() { moving = leaving = false; ui.removeCallbacks(leave); removeCallbacks(this); hide(); }
 private void stop() { Glass g = glass; if (g != null) { g.rest(); g.renew(false); g.free(); } stop0(); }

 @Override protected void onDraw(Canvas c) {
  if (copy == null) return;
  c.translate(left - (1920 - WIDE) + x, 0); room.set(0, 0, Glass.W, Glass.H); c.drawRoundRect(room, ROUND, ROUND, paint);
 }
}
