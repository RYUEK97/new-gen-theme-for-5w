/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;





final class Tap extends View implements Right.Slides {
 private static final int LEFT = 1448, TOP = 94, RIGHT = 1904, BOTTOM = 614, X = 487, Y = 719, PRESS = 60;
 private final Activity owner; private final int slop;
 private float x, y; private boolean beside; private Motion motion;

 Tap(Activity a) { super(a); owner = a; slop = 2 * ViewConfiguration.get(a).getScaledTouchSlop(); setWillNotDraw(true); setVisibility(INVISIBLE); }
 static FrameLayout.LayoutParams place() { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(RIGHT - LEFT, BOTTOM - TOP, Gravity.LEFT | Gravity.TOP); p.leftMargin = LEFT; p.topMargin = TOP; return p; }
 public void slide(float x) { setTranslationX(-x); }
 void beside(boolean yes) { beside = yes; }
 void motion(Motion m) { motion = m; }
 void show(boolean yes) { if (yes != (getVisibility() == VISIBLE)) setVisibility(yes ? VISIBLE : INVISIBLE); }

 @Override public boolean onTouchEvent(MotionEvent e) {
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN: if (motion != null) motion.touched(); x = e.getX(); y = e.getY(); return beside;
   case MotionEvent.ACTION_UP: if (Math.abs(e.getX() - x) <= slop && Math.abs(e.getY() - y) <= slop) press();
  }
  return true;
 }
 private void press() {
  final long t = SystemClock.uptimeMillis(); Log.d(Entry.TAG, "the picture was pressed");
  give(t, t, MotionEvent.ACTION_DOWN);
  postDelayed(new Runnable() { public void run() { give(t, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP); } }, PRESS);
 }
 private void give(long t, long now, int action) { MotionEvent e = MotionEvent.obtain(t, now, action, X, Y, 0); try { owner.onTouchEvent(e); } finally { e.recycle(); } }
}
