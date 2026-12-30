/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;




final class Signs implements Runnable {
 static final String WORD = "neevc5g.navi.PICTURE", TO = "com.mobis.splitscreen.right";
 static final int AGAIN = 2000, LONGEST = 600000;   // no picture lasts ten minutes: then its end was missed
 private static final long RUN = SystemClock.elapsedRealtime();
 private final Context context; private final Handler ui;
 private boolean picture, front, told, more; private long since, at; private int ms, left;

 Signs(Context context, Handler ui) { this.context = context; this.ui = ui; }
 /** at, ms: it slides in or out then, so long; 0: at once. left: where it stands, or stood. */
 void picture(boolean yes, boolean more, long at, int ms, int left) { this.at = at; this.ms = ms; this.left = left; picture(yes, more); this.ms = 0; }
 private void picture(boolean yes, boolean more) { if (yes && !picture) since = SystemClock.elapsedRealtime(); boolean less = this.more && !more; picture = yes; this.more = more; if (!look() && !yes && less) say(); }
 void front(boolean yes) { front = yes; look(); }
 void close() { picture = front = false; look(); }
 public void run() { if (told && SystemClock.elapsedRealtime() - since > LONGEST) picture = false; if (told && !look()) say(); }
 private boolean look() {
  if (told == (picture && front)) return false;
  told = !told; Log.d(Entry.TAG, told ? "picture" : "no picture"); say(); return true;
 }
 private void say() {
  ui.removeCallbacks(this);
  try {
   Intent i = new Intent(WORD);
   if (ms > 0) i.putExtra("at", at).putExtra("ms", ms).putExtra("box", new int[] {left, Glass.TOP, left + Glass.W, Glass.TOP + Glass.H});
   context.sendBroadcast(i.setPackage(TO).addFlags(Intent.FLAG_RECEIVER_FOREGROUND | Intent.FLAG_RECEIVER_REGISTERED_ONLY)
     .putExtra("shown", told).putExtra("more", !told && front && more).putExtra("run", RUN).putExtra("time", SystemClock.elapsedRealtime()));
  } catch (RuntimeException e) { Log.w(Entry.TAG, "picture not told", e); }
  if (told) ui.postDelayed(this, AGAIN);
 }
}
