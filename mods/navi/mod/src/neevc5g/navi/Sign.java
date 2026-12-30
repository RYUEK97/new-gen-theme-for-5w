/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/** The sign at the left end of the search box. While nobody is listened to it is the microphone our screen file has there, and
 * nothing is drawn here. While the car listens, the moving voice sign of the real ccNC search is drawn over it: a ring and three
 * bars that go up and down (globalsearch voice_sequence), #1ab7ed. A press on it begins the listening, or ends it (Listen).
 * It lies over the engine's button only while the search page is shown from the top of the glass with nothing over it. */
final class Sign extends View {

 static final int LEFT = 16, W = 118, H = Full.UP, CX = 75 - LEFT, CY = 49, BLUE = 0xff1ab7ed, GROUND = 0xff070709, ROUND = 1200;
 interface Pressed { void pressed(); }
 private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), bar = new Paint(Paint.ANTI_ALIAS_FLAG), ground = new Paint(); private final RectF box = new RectF();
 private Pressed to; private boolean on, down; private long since;

 Sign(Context c) {
  super(c); ring.setStyle(Paint.Style.STROKE); ring.setStrokeWidth(3.4f); ring.setColor(BLUE); bar.setColor(BLUE); ground.setColor(GROUND); setVisibility(INVISIBLE);
 }
 static FrameLayout.LayoutParams place() { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(W, H, Gravity.LEFT | Gravity.TOP); p.leftMargin = LEFT; return p; }
 void to(Pressed p) { to = p; }
 void show(boolean yes) { if (yes != (getVisibility() == VISIBLE)) { down = false; setVisibility(yes ? VISIBLE : INVISIBLE); } }
 boolean shown() { return getVisibility() == VISIBLE; }
 /** The car listens (or has been asked to and the answer is waited for). */
 void listen(boolean yes) { if (yes == on) return; on = yes; since = SystemClock.uptimeMillis(); invalidate(); }
 boolean listening() { return on; }

 /** How high the three bars are (of 34 at most) at a moment of the round: each follows a wave, one after the other. No Android in it. */
 static float high(int which, long ms) {
  double w = Math.sin(2 * Math.PI * (ms % ROUND) / ROUND - which * 2.1);
  return (float) (8 + 26 * (0.5 + 0.5 * w));
 }
 @Override protected void onDraw(Canvas c) {
  if (!on) return;
  c.drawRect(CX - 34, CY - 34, CX + 34, CY + 34, ground);   // over the microphone of the page
  c.drawCircle(CX, CY, 28.3f, ring);
  long t = SystemClock.uptimeMillis() - since;
  for (int i = 0; i < 3; i++) { float x = CX - 12.5f + 13 * i, h = high(i, t); box.set(x - 3.5f, CY - h / 2, x + 3.5f, CY + h / 2); c.drawRoundRect(box, 3.5f, 3.5f, bar); }
  postInvalidateDelayed(33);
 }
 @Override public boolean onTouchEvent(MotionEvent e) {
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN: down = true; return true;
   case MotionEvent.ACTION_CANCEL: down = false; return true;
   case MotionEvent.ACTION_UP:
    boolean in = down && e.getX() >= 0 && e.getX() < getWidth() && e.getY() >= 0 && e.getY() < getHeight(); down = false;
    if (in && to != null) to.pressed();
  }
  return true;
 }
}
