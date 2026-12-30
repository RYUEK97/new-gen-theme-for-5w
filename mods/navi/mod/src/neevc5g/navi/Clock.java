/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Process;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.view.View;

import java.io.File;
import java.util.Calendar;

/** The clock where the map is moved by hand, or a place is looked at on the map: the engine takes its own away there and
 * stops counting it on, for it wants the corner for the button back to the car, which is at the left now. Same signs,
 * same place, same ground as the engine's; a touch goes on to the map, for we take none. */
final class Clock extends View implements Right.Slides {
 // it stays at the right end whatever card is open, and slides to the left for the climate strip only. WIDE: as in Cell
 // ROOM: for the signs beside the clock
 static final int ROOM = 96, WIDE = ROOM + 250 + Right.STRIP, H = 96, END = 232, TOP = 22;   // the letters end at 1900
 /** The ground: as high as this, from 20 px before the first digit on to the edge. Its colours by day and by night, as CC::F_clock in our screen file. */
 private static final int BOX = 84, DAY = 0xDBE2DCD6, DARK = 0xCC0B1017;

 private static final int[] AT = {0, 31, 62, 93, 124, 155, 186, 217, 248, 279, 310, 323, 381, 439};
 private static final int COLON = 10, AM = 11;
 /** Signs beside the clock: this big, this far down, from one to the next, away from where the clock's own ground begins, ground before the last. As in signs/gen.py for the engine's. */
 private static final int SIGN = 40, DOWN = 27, NEXT = 46, AWAY = 7, BEFORE = 20, TICK = 100;

 private static final String LOOK = "DayNight and SystemTheme Changed theme(", MAP = "setDayNightAllTheme dayNight(";
 private static volatile Clock now;          // the one on the screen: Scene tells it what it reads
 private static final Beside beside = new Beside();
 private static volatile boolean night, known; private static boolean told;      // told: one of LOOK was there; known: one of either (the log runs over while the engine starts, and all may be missed). They live as long as the engine's process
 private final Bitmap[] signs, marks; private final Paint ground = new Paint(); private final Rect from = new Rect(), to = new Rect();
 private boolean shown, dim, listens, bare; private float by;   // bare: no ground, as the engine's own clock over the map of an indoor car park (our screen file hides it there)
 private final BroadcastReceiver tick = new BroadcastReceiver() { public void onReceive(Context c, Intent i) { invalidate(); } };

 /** dir: the folder with clock-day.png, clock-night.png, signs-day.png, signs-night.png. */
 Clock(Context c, File dir) {
  super(c);
  signs = new Bitmap[] {read(dir, "clock-day.png"), read(dir, "clock-night.png")}; marks = new Bitmap[] {read(dir, "signs-day.png"), read(dir, "signs-night.png")};
  setVisibility(INVISIBLE);
  now = this;
 }
 private static Bitmap read(File dir, String name) {
  Bitmap b = BitmapFactory.decodeFile(new File(dir, name).getPath());
  if (b == null) throw new IllegalStateException(name); return b;
 }
 void close() { if (now == this) now = null; listen(false); }

 /** Every line of the engine's log goes through here: whether it is night is in one of them, a call and the like in others. */
 static void line(String l) {
  if (Beside.about(l)) {
   String[] w = l.split("\\s+", 4); boolean b = false; if (w.length == 4 && w[2].equals(Integer.toString(Process.myPid()))) synchronized (beside) { b = beside.line(l); }
   Clock c = now; if (b && c != null) c.postInvalidate(); return;
  }
  int i = l.indexOf(LOOK), j = i < 0 ? l.indexOf(MAP) : -1; if (i < 0 && (j < 0 || told)) return;
  if (i >= 0) { String[] w = l.split("\\s+", 4); told = w.length == 4 && w[2].equals(Integer.toString(Process.myPid())); }   // not one of an engine that is gone, which the log still holds
  boolean n = l.startsWith("1", i < 0 ? j + MAP.length() : i + LOOK.length()); if (known && n == night) return;
  night = n; known = true; Clock c = now; if (c != null) c.postInvalidate();
  Low.look(n);
  word(n);
 }
 /** For the package's service, which lays the indoor car park's night files in place before the engine reads them: 1 or 0 in a file of this app. */
 static volatile java.io.File flag;
 private static void word(final boolean n) {
  final java.io.File f = flag; if (f == null) return;
  new Thread("neevc5g-night") { public void run() {
   try { java.io.File d = f.getParentFile(); if (d != null) d.mkdirs(); java.io.FileOutputStream o = new java.io.FileOutputStream(f); try { o.write(n ? '1' : '0'); } finally { o.close(); } f.setReadable(true, false); }
   catch (java.io.IOException e) { android.util.Log.w(Entry.TAG, "day and night not written", e); }
  } }.start();
 }
 /** Which look the engine has now; only to be compared. */
 static Object look() { return night; }
 static void tell(Handler ui, String top, boolean moved, final boolean dim, boolean park) {
  final Clock c = now; final boolean show = "Map_Normal".equals(top) ? moved : "Map_Preview".equals(top) || "Map_Overview".equals(top), bare = park && moved && "Map_Normal".equals(top);
  if (c != null) ui.post(new Runnable() { public void run() { c.look(show, dim, bare); } });
 }
 public void slide(float x) { by = x; invalidate(); }
 private void look(boolean show, boolean dim, boolean bare) {
  if (dim != this.dim || bare != this.bare) { this.dim = dim; this.bare = bare; invalidate(); }
  if (show == shown) return;
  shown = show; setVisibility(show ? VISIBLE : INVISIBLE); listen(show && now == this);
  if (getParent() != null) getParent().requestTransparentRegion(this);   // as in Cell
 }
 private void listen(boolean yes) {
  if (yes == listens) return;
  listens = yes; Context c = getContext().getApplicationContext();
  if (!yes) { c.unregisterReceiver(tick); return; }
  IntentFilter f = new IntentFilter(Intent.ACTION_TIME_TICK); f.addAction(Intent.ACTION_TIME_CHANGED); f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
  c.registerReceiver(tick, f);
  // the log runs over while the engine starts, and the line of a phone that lay there before may be missed: the car keeps the last word itself
  Intent i = c.registerReceiver(null, new IntentFilter("com.mobis.intent.action.WPC_STATUS_CHANGED"));
  if (i != null) synchronized (beside) { beside.wireless(i.getIntExtra("com.mobis.intent.extra.WPC_STATUS", 0)); }
 }

 @Override protected void onDraw(Canvas c) {
  c.translate(ROOM + Right.STRIP - by, 0);
  if (dim) c.saveLayer(-ROOM, 0, WIDE, H, null, Canvas.ALL_SAVE_FLAG);
  Calendar t = Calendar.getInstance(); boolean whole = DateFormat.is24HourFormat(getContext());
  int h = t.get(whole ? Calendar.HOUR_OF_DAY : Calendar.HOUR), m = t.get(Calendar.MINUTE), x = END, n = (known ? night : (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) ? 1 : 0;
  if (!whole && h == 0) h = 12;
  int half = AM + t.get(Calendar.AM_PM), wide = AT[COLON + 1] - AT[COLON] + (whole || h > 9 ? 4 : 3) * AT[1] + (whole ? 0 : AT[half + 1] - AT[half]);
  int first, second; synchronized (beside) { first = beside.at(0); second = beside.at(1); }
  int left = END - wide - (whole ? 16 : h > 9 ? 13 : 17), at = left - AWAY - SIGN;
  ground.setColor(n > 0 ? DARK : DAY); if (!bare) c.drawRect(first == 0 ? left : at - (second == 0 ? 0 : NEXT) - BEFORE, 0, WIDE, BOX, ground);   // 20 less what is free before the digit in its cell; it goes on behind the strip
  long now = SystemClock.uptimeMillis(); if (first != 0) mark(c, n, first, now, at); if (second != 0) mark(c, n, second, now, at - NEXT);
  if (Beside.moves(first) || Beside.moves(second)) postInvalidateDelayed(TICK);      // not drawn while hidden, and then it ends
  if (!whole) x = sign(c, n, half, x);
  x = sign(c, n, m / 10, sign(c, n, m % 10, x) ); x = sign(c, n, COLON, x); x = sign(c, n, h % 10, x);
  if (whole || h > 9) sign(c, n, h / 10, x);
  if (dim) { c.drawColor(Cell.DARK, PorterDuff.Mode.SRC_ATOP); c.restore(); }
 }
 private void mark(Canvas c, int n, int sign, long t, int x) {
  int i = Beside.picture(sign, t); if (i < 0) return;
  from.set(i * SIGN, 0, (i + 1) * SIGN, SIGN); c.drawBitmap(marks[n], from, room(x, DOWN, SIGN, SIGN), null);
 }
 /** One figure that ends at x; where it began. */
 private int sign(Canvas c, int n, int i, int x) {
  int w = AT[i + 1] - AT[i], h = signs[n].getHeight();
  from.set(AT[i], 0, AT[i + 1], h); c.drawBitmap(signs[n], from, room(x - w, TOP, w, h), null);
  return x - w;
 }
 private Rect room(int l, int t, int w, int h) { to.set(l, t, l + w, t + h); return to; }
}
