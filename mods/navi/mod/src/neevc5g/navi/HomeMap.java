/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import java.io.File;












final class HomeMap {
 static final int SESSION = 6, SCALE = 9, LEVEL = 3, STOCK_LEVEL = 4, EVERY = 250, SAY = 500;
 static final float DOWN = -90, STOCK_VIEW = -31;
 static final String FLAT = "neevc5g.navi.HOME_MAP", ASKED = "debug.neevc5g.home.flat", WORD = "2";
 static volatile boolean front;
 static native int look(int session, int[] to);
 static native int set(int session, int id, int value);
 static native int pitch(int session, float pitch);
 static native int car(int session, boolean shown);
 /** What is to be done with what the engine has: 0 nothing, 1 the scale (and then the view), 2 the view; the mark with either. */
 static int todo(int level, int pitch100, boolean mark) { return level != LEVEL ? 1 : pitch100 > DOWN * 100 + 50 || mark ? 2 : 0; }
 static void start(final Context app, File dir, final Handler h) {
  try { System.load(new File(dir, "libhome-map.so").getPath()); } catch (Throwable t) { Log.w(Entry.TAG, "home map: stays as the stock has it", t); return; }
  h.postDelayed(new Runnable() {
   private final int[] v = new int[6]; private int given, state = -9; private long said; private boolean flat;
   public void run() {
    try {
     int r = front ? -4 : !WORD.equals(Entry.property(ASKED)) ? -5 : look(SESSION, v);
     if (r == -3 && state == -3 && given++ > 240) return;        // a minute without the engine we know: no more asking
     if (r == 0) {
      int todo = todo(v[1], v[3], v[5] != 0);
      if (todo == 1) set(SESSION, SCALE, LEVEL);
      if (todo != 0) {
       pitch(SESSION, DOWN); car(SESSION, false); given++;
       if (given <= 5 || given % 100 == 0) Log.i(Entry.TAG, "home map: was level " + v[1] + " (" + v[2] + " m), view " + v[3] / 100 + ", mark " + v[5] + ", made level " + LEVEL + " from above (" + given + ")");
      }
      flat = true;
     } else if (r != -4) {                                       // while our own screen is in front the home map stays as it was left
      if (flat && r == -5) { set(SESSION, SCALE, STOCK_LEVEL); pitch(SESSION, STOCK_VIEW); car(SESSION, true); Log.i(Entry.TAG, "home map: the stock's again"); }
      flat = false;
     }
     if (r != state) { if (r == -3) given = 0; state = r; }
     long now = SystemClock.elapsedRealtime();
     if (flat && now - said >= SAY) { said = now; app.sendBroadcast(new Intent(FLAT).putExtra("flat", true).putExtra("time", now).addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY)); }
    } catch (Throwable t) { Log.w(Entry.TAG, "home map: left as it is", t); return; }
    h.postDelayed(this, EVERY);
   }
  }, 2000);
 }
}
