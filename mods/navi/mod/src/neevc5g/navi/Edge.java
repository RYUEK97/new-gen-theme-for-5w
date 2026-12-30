/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;

/** Beside a card the engine's layout ends at 1280 while the map goes on to the card at 1448: what stands or lies over that line
 * is drawn there, but the engine takes no finger there. A gesture that begins there is given to it as far to the left as
 * it takes to begin on its last points: a box that reaches over the line is hit, the map is moved. The clock lies beyond the line
 * as a whole: for it our screen file has a twin (W::KeyClock) on the lowest line of the screen, and so has the cross that ends
 * a drive for show (W::KeyEnd); the rest of that drive's bar beyond the line would jump along the way, so it is deaf there. Nothing is drawn here.
 * A page shown from the top of the glass (Narrow): every press on it is given to the engine as much lower. */
final class Edge extends View {
 static final int WIDE = 1920, HIGH = 720;
 private static final int LAST = 1278, LOW = 719, CLOCK = 1660, UNDER = 74, KEY = 477, END = 497, BAR = 630, CROSS = 1770;
 static volatile boolean demo;   // a drive for show is on (Scene)
 private final Activity owner; private final Tap tap; private boolean beside, map; private int strip, up; private float by; private boolean key, end, deaf, far, raised;

 Edge(Activity a, Tap tap) { super(a); owner = a; this.tap = tap; setWillNotDraw(true); setVisibility(INVISIBLE); }
 void beside(boolean yes) { beside = yes; tap.beside(yes); look(); }
 private void look() { setVisibility(beside || up > 0 ? VISIBLE : INVISIBLE); }
 /** A page is shown so far up (Narrow): every press on it is given to the engine so far down. */
 void lift(int u) { up = u; look(); }
 /** How far the clock is to the left for the strip at the right edge. */
 void slide(int strip) { this.strip = strip; }
 /** The map screen is in front, with the engine's clock on it. */
 void map(boolean yes) { map = yes; }

 @Override public boolean onTouchEvent(MotionEvent e) {
  if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
   raised = up > 0; float x = e.getX();
   far = beside && x > LAST;
   if (!far && !raised) return false;   // the engine's own way
   key = end = deaf = false;
   if (far) {
    key = map && x >= CLOCK - strip && e.getY() < UNDER; by = LAST - x;
    boolean bar = demo && e.getY() >= BAR; end = bar && x >= CROSS; deaf = bar && !end;
    Log.d(Entry.TAG, "a press beyond the layout" + (key ? ", the clock" : end ? ", the end of the drive for show" : ""));
   }
  }
  if (far && (deaf || (key || end) && e.getPointerCount() > 1)) return true;
  MotionEvent c = MotionEvent.obtain(e);
  try {
   if (raised) c.offsetLocation(0, up);
   if (far && (key || end)) c.setLocation(key ? KEY : END, LOW);
   else if (far) c.offsetLocation(by, 0);
   owner.onTouchEvent(c);
  } finally { c.recycle(); }
  return true;
 }
}
