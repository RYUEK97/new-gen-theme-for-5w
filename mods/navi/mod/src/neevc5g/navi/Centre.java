/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import java.io.File;





final class Centre implements Runnable {
 static final int NONE = Integer.MIN_VALUE, SESSION = 1, LOOK = 400, SOON = 40, WHILE = 2500;
 static native int look(int session);
 static native int move(int session, int dx, boolean smooth);
 static native int split(int width);
 static native int picture(int width);
 static native int still(int session);
 static native int raise(boolean yes);
 private static boolean loaded;
 static void load(File dir) { try { System.load(new File(dir, "libcentre.so").getPath()); loaded = true; } catch (Throwable t) { Log.w(Entry.TAG, "centre: no library", t); } }

 private static boolean raised;
 /** A page is shown from the top of the glass, 90 higher than the engine draws it, or no longer: the engine's windows over it stand so much lower (native/centre.c; bake/pp.py). The main thread. */
 static void raised(boolean yes) { raised = yes; again(); }
 /** The same word once more: the engine may have taken it back. */
 static void again() {
  if (!loaded) return;
  try { int n = raise(raised); if (n != 0) Log.i(Entry.TAG, "windows over " + (raised ? "a raised page" : "a page") + (n == 1 ? "" : ": not told")); } catch (Throwable t) { Log.w(Entry.TAG, "centre", t); }
 }

 private final Handler ui; private boolean on, closed, beside, pictured, ours; private volatile long until;   // pictured: a picture stands, or slides in; ours: the car stands aside for it by our word
 private int left, right, said = NONE, width, refused = NONE; private boolean had;   // had: it was said that the picture stays the engine's
 private static volatile Centre last;
 Centre(Handler ui) { this.ui = ui; last = this; }
 /** The strips that stand now (0 on a screen that is no map). The main thread. */
 void edges(int l, int r) { if (l == left && r == right) return; left = l; right = r; if (on) run(); }
 /** The engine has its layout for a split screen (a card), or the whole one. The main thread. */
 void beside(boolean yes) { if (yes == beside) return; beside = yes; if (on) run(); }

 static void soon() { Centre c = last; if (c == null || c.closed) return; c.until = SystemClock.uptimeMillis() + WHILE; c.ui.removeCallbacks(c); c.ui.postAtFrontOfQueue(c); }
 /** The picture begins to slide in or out (or is there, or gone, at once). The main thread. */
 static void picture(boolean yes) { Centre c = last; if (c == null || c.closed || yes == c.pictured) return; c.pictured = yes; if (c.on) c.run(); }
 void front(boolean yes) { on = yes && loaded; ui.removeCallbacks(this); if (on) run(); }
 /** The engine gets its own numbers back. */
 void close() {
  closed = true; ui.removeCallbacks(this); if (!loaded || last != this) return;   // a newer one works already: its numbers stay
  try { split(0); picture(-1); int now = look(SESSION), w = now == NONE ? NONE : Sides.centre(now, 0, 0, false, ours && !beside); if (w != now) move(SESSION, w, false); } catch (Throwable t) { Log.w(Entry.TAG, "centre", t); }
 }
 public void run() {
  ui.removeCallbacks(this); if (closed || !on) return;
  try {
   int s = Sides.split(left, right);
   // asked at every look: the engine's number is the truth (another Centre, closing after this one began, puts the stock's back:

   int was = split(s); width = was == NONE ? 0 : s;
   if (was != NONE && was != s) { refused = NONE; Log.i(Entry.TAG, "centre: beside a card the engine counts with " + s + ", it had " + was); }
   else if (was == NONE && refused != s) { refused = s; Log.i(Entry.TAG, "centre: beside a card the engine counts with " + s + ": not taken"); }
   int p = picture(0), now = look(SESSION);
   if (p != 0 && !(p == NONE && had)) { had = p == NONE; Log.i(Entry.TAG, p == NONE ? "centre: the engine moves the car for a picture itself" : "centre: a picture of the road ahead counts nothing, it had " + p); }
   if (still(SESSION) != 0) Log.i(Entry.TAG, "centre: no push away from the turn");
   if (now != NONE) {
    if (beside) ours = false;
    boolean room = pictured && p != NONE; int w = Sides.centre(now, left, right, room && !beside, ours);
    if (w != now && (width == s || ours || Math.abs(now) <= Sides.STRIP / 2)) { move(SESSION, w, true); ours = room && !beside; }   // beside a card only the engine moves (it would put its own back at once), and only with our width
    if (w != said) { said = w; Log.i(Entry.TAG, "centre: the engine's " + now + ", strips " + left + "/" + right + " -> " + w); }
   }
  } catch (Throwable t) { Log.w(Entry.TAG, "centre", t); on = false; return; }
  ui.postDelayed(this, SystemClock.uptimeMillis() < until ? SOON : LOOK);
 }
}
