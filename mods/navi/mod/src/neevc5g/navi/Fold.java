/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/** The box of the next turn opens into the list and closes again with a movement (FoldLook); the engine changes it from one frame to the next.
 * After a press near its keys, for a moment, each frame of the engine is asked which of the two it has. The first one with the other
 * is not shown yet (Glass): opening, the last frame stays until our plate is as large as the list, then the list is let through under it and the plate
 * fades; closing, only until our plate lies over the list. A frame is kept back LONGEST at most, and the plate is gone after ALL whatever happens.
 * It takes no finger, and nothing is read, drawn or timed without a press. */
final class Fold extends View implements Runnable {
 private static final int TALL = 24, GONE = 3;                   // lines around the top edge; frames on end without either: one may be a map as dark as the plate beside it
 private static volatile Fold now;
 private final Handler ui = new Handler(Looper.getMainLooper()); private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG); private final RectF room = new RectF();
 private volatile boolean able, busy, freed; private volatile long until, hold; private volatile float pressed;
 // the engine's thread's
 private final FoldLook look = new FoldLook(); private ByteBuffer line, column; private int before, beforeRight, box, head, body, without; private boolean two = true; private long asked;
 // the main thread's
 private volatile boolean closed; private boolean front, map, dim, moving, open, released; private long begun, shown;
 private float fromW, fromH, toW, toH, w, h, seen; private int right, top, boxColour, headColour, bodyColour;

 Fold(Activity a) { super(a); setVisibility(INVISIBLE); now = this; }
 static FrameLayout.LayoutParams place() { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(FoldLook.WIDE, 560, Gravity.LEFT | Gravity.TOP); p.leftMargin = FoldLook.X; p.topMargin = 80; return p; }
 void close() { closed = true; if (now == this) now = null; able(); }
 void front(boolean yes) { front = yes; able(); }
 /** Which screen the engine shows (Scene): its map with the bar; a window of its own darkens it. */
 void scene(boolean bar, boolean dim) { map = bar; this.dim = dim; able(); }
 private void able() { able = front && map && !dim && !closed; if (!able) stop(); }

 /** A finger comes down; it goes on to whatever is there. */
 static void touched(float x, float y) {
  Fold f = now; if (f == null || !f.able || !FoldLook.press(x, y)) return;
  Motion.glass(); f.pressed = x; f.until = SystemClock.uptimeMillis() + FoldLook.ARMED;
 }

 /** The engine's thread has a frame ready. True: it is not for the eye yet. */
 static boolean frame(Glass g) { Fold f = now; return f != null && (f.until != 0 || f.busy) && f.ask(g); }
 private boolean ask(Glass g) {
  long t = SystemClock.uptimeMillis(), u = until;
  if (t >= u && !busy) { if (until == u) until = 0; hold = 0; return false; }
  if (!able) { until = hold = 0; return false; }
  if (line == null) { line = room(FoldLook.WIDE); column = room(TALL); }
  if (!g.part(FoldLook.X, FoldLook.LINE, FoldLook.WIDE, 1, line)) { until = hold = 0; return false; }
  look.look(line, FoldLook.WIDE);
  if (look.kind == FoldLook.BOX) { box = look.colour; two = look.two; }
  else if (look.kind == FoldLook.LIST) { head = look.colour; if ((asked != u || before != FoldLook.LIST || body == 0) && g.part(look.right - 8, FoldLook.TOP + FoldLook.RULE + 20, 1, 1, column)) body = FoldLook.colour(column, 0); }   // with each press anew: day may have become night since it opened
  if (asked != u) { asked = u; if (!busy && !FoldLook.known(t - (u - FoldLook.ARMED), before, beforeRight, pressed)) before = FoldLook.NONE; }
  if (look.kind == FoldLook.NONE) { if (busy && ++without >= GONE) { hold = 0; tell(null); } return SystemClock.uptimeMillis() < hold; }   // a page, a window: nothing of ours over it
  without = 0;
  if (FoldLook.turned(before, beforeRight, look.kind, look.right)) { before = look.kind; beforeRight = look.right; begin(g, t); }
  else if (before != look.kind || Math.abs(beforeRight - look.right) > 6) { boolean other = busy; before = look.kind; beforeRight = look.right; if (other) { hold = 0; tell(null); } }   // it has gone aside for a card, a strip or a picture
  return SystemClock.uptimeMillis() < hold;
 }
 private static ByteBuffer room(int n) { return ByteBuffer.allocateDirect(n * 4).order(ByteOrder.nativeOrder()); }
 private void begin(Glass g, long t) {
  final boolean open = look.kind == FoldLook.LIST; final int c = look.colour, y = FoldLook.LINE - 16, tall = two ? FoldLook.TWO_H : FoldLook.BOX_H, from = box == 0 ? c : box, to = head == 0 ? c : head;
  final int top = g.part(look.right - 60, y, 1, TALL, column) ? FoldLook.top(column, TALL, y, c) : FoldLook.TOP;
  final int right = FoldLook.end(look.right, top, open ? FoldLook.LIST_ROUND : FoldLook.BOX_ROUND);
  final int rows = body == 0 ? to : body;
  freed = false; busy = true; hold = t + FoldLook.LONGEST;
  tell(new Runnable() { public void run() { start(open, tall, right, top, from, to, rows); } });
 }
 /** To the main thread; null: no movement, as the engine has it. */
 private void tell(final Runnable r) { ui.post(new Runnable() { public void run() { if (r == null || !able) stop(); else r.run(); } }); }
 /** That frame has been given to the glass. */
 static void shown() { final Fold f = now; if (f != null && f.freed) { f.freed = false; f.ui.post(new Runnable() { public void run() { if (f.moving && f.shown == 0) f.shown = SystemClock.uptimeMillis(); } }); } }

 private void start(boolean open, int tall, int right, int top, int box, int head, int body) {
  if (hold - SystemClock.uptimeMillis() <= (open ? FoldLook.FREE : 0)) { stop(); return; }   // this thread was busy too long: the engine's frame would be seen before the plate has its size
  boolean on = moving; removeCallbacks(this); ui.removeCallbacks(end);
  this.open = open; this.right = right; this.top = top; released = false; busy = true; shown = 0; begun = SystemClock.uptimeMillis();
  boxColour = box; headColour = head; bodyColour = body;
  if (!on) { fromW = open ? FoldLook.BOX_W : FoldLook.LIST_W; fromH = open ? tall : FoldLook.LIST_H; } else { fromW = w; fromH = h; }   // turned back on the way: from where it is
  toW = open ? FoldLook.LIST_W : FoldLook.BOX_W; toH = open ? FoldLook.LIST_H : tall;
  w = fromW; h = fromH; seen = 1; moving = true;
  if (getVisibility() != VISIBLE) { setVisibility(VISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this); }
  invalidate(); Log.d(Entry.TAG, "the turns " + (open ? "open" : "close")); ui.postDelayed(end, FoldLook.ALL);
  if (open) postOnAnimation(this);
  else postOnAnimation(new Runnable() { public void run() { postOnAnimation(new Runnable() { public void run() { if (moving && !Fold.this.open && !released) { release(); Fold.this.run(); } } }); } });   // the plate is on the glass by then (Motion)
 }
 private void release() { released = true; freed = true; hold = 0; }
 /** Each step of the movement. */
 public void run() {
  if (!moving) return;
  long t = SystemClock.uptimeMillis();
  if (open) {
   float g = FoldLook.way(t - begun, FoldLook.OPEN); w = FoldLook.at(fromW, toW, g); h = FoldLook.at(fromH, toH, g);
   if (!released && t - begun >= FoldLook.FREE) release();
   seen = FoldLook.opening(shown == 0 ? -1 : t - Math.max(shown, begun + FoldLook.OPEN - 20));
   if (seen <= 0) { stop(); return; }
  } else if (shown != 0) {
   float g = FoldLook.way(t - shown, FoldLook.CLOSE); w = FoldLook.at(fromW, toW, g); h = FoldLook.at(fromH, toH, g); seen = FoldLook.closing(t - shown);
   if (seen <= 0) { stop(); return; }
  }
  invalidate(); postOnAnimation(this);
 }
 private final Runnable end = new Runnable() { public void run() { stop(); } };
 private void stop() {
  hold = 0; busy = freed = moving = false; removeCallbacks(this); ui.removeCallbacks(end);
  if (getVisibility() == VISIBLE) { setVisibility(INVISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this); }
 }

 @Override protected void onDraw(Canvas c) {
  if (!moving) return;
  float r = right - FoldLook.X, y = top - 80, part = Math.max(0, Math.min(1, (w - FoldLook.BOX_W) / (FoldLook.LIST_W - FoldLook.BOX_W)));
  float round = FoldLook.at(FoldLook.BOX_ROUND, FoldLook.LIST_ROUND, part); int a = Math.round(255 * seen);
  room.set(r - w, y, r, y + h);
  piece(c, y, y + FoldLook.HEAD, headColour, part, round, a); piece(c, y + FoldLook.HEAD, y + h, bodyColour, part, round, a);
 }
 /** The plate has the list's two grounds, its head's and its rows'; it begins with the box's one. */
 private void piece(Canvas c, float from, float to, int colour, float part, float round, int alpha) {
  c.save(); c.clipRect(room.left, from, room.right, to);
  paint.setColor(FoldLook.mix(boxColour, colour, part)); paint.setAlpha(alpha); c.drawRoundRect(room, round, round, paint); c.restore();
 }
}
