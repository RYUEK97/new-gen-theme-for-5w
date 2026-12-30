/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.util.Log;

import java.util.Locale;

/** What plays, from the same broadcasts the stock home screen's media widget reads. */
final class Media {
 /** part: how much of the song is over, 0..1; below 0 when it is not known */
 interface Seen { void media(String title, String second, Bitmap art); void part(float part); }
 private static final String ASK = "com.hkmc.request.widgetupdate", CHANGED = "com.hkmc.intent.action.MODE_CHANGED";
 private static final Object[][] FROM = {   // the source's number in the car's mode service, its app, its broadcast
  {2, "com.hkmc.av.app.radioge", "com.hkmc.radio.widgetupdate"}, {3, "com.hkmc.av.app.radioge", "com.hkmc.radio.widgetupdate"}, {4, "com.hkmc.av.app.radioge", "com.hkmc.radio.widgetupdate"},
  {49, "com.daudio.av.app.usbmusic", "com.hkmc.audio.usb.widgetupdate"}, {54, "com.daudio.av.app.btaudio.ui", "com.hkmc.audio.btaudio.widgetupdate"},
  {115, "com.daudio.app.dipo", "com.hkmc.dipoaudio.widgetupdate"}, {116, "com.google.android.projection.sink", "com.hkmc.gpmaudio.widgetupdate"},
  {129, "com.hkmc.av.app.naturesound", "com.hkmc.nature_sound.widgetupdate"},
  {131, "com.daudio.app.musicstreaming", "com.hkmc.genie_music.widgetupdate"}, {132, "com.daudio.app.musicstreaming", "com.hkmc.melon_music.widgetupdate"}};
 private final Activity a; private final Handler ui, back; private final Seen seen;
 private Object modes, power;
 private boolean watched, listening, off;
 private int mode = -1, turn;
 private String title, second; private Bitmap art; private long at = -1, length = -1;   // both as the source counts them, only their ratio is used
 // Asked again after another screen, the phone's music app says the song but not its picture: the one that was here is still right.
 private String keptTitle; private Bitmap keptArt; private int keptMode;

 Media(Activity a, Handler ui, Seen seen) {
  this.a = a; this.ui = ui; this.seen = seen;
  HandlerThread t = new HandlerThread("navi-ccnc-media", android.os.Process.THREAD_PRIORITY_BACKGROUND); t.start(); back = new Handler(t.getLooper());
 }

 /** Only while the part is on the screen. */
 void watch(boolean yes) {
  if (yes == watched) return;
  watched = yes;
  if (yes) {
   IntentFilter f = new IntentFilter(CHANGED);
   for (Object[] x : FROM) if (!f.hasAction((String) x[2])) f.addAction((String) x[2]);
   try { a.registerReceiver(got, f); listening = true; } catch (RuntimeException e) { Log.w(Entry.TAG, "media", e); }
   mode = -2; at = length = -1; show(); back.post(look);
  } else {
   back.removeCallbacks(look);
   if (mode > 4 && title != null) { keptTitle = title; keptArt = art; keptMode = mode; }
   if (listening) { listening = false; try { a.unregisterReceiver(got); } catch (RuntimeException e) { } }
  }
 }

 private final Runnable look = new Runnable() { public void run() {
  final int m = readMode(); final boolean o = readOff();
  ui.post(new Runnable() { public void run() {
   if (!watched) return;
   if (m != mode || o != off) { mode = m; off = o; title = second = null; art = null; at = length = -1; turn++; show(); ask(); }
  } });
  back.removeCallbacks(this); back.postDelayed(this, 2000);
 } };

 private final BroadcastReceiver got = new BroadcastReceiver() { public void onReceive(Context c, Intent i) {
  try {
   if (CHANGED.equals(i.getAction())) { back.removeCallbacks(look); back.post(look); return; }
   Object[] x = source(); if (off || x == null || !x[2].equals(i.getAction())) return;
   if (mode < 5) {
    if (i.hasExtra("frq_total")) { String b = i.getStringExtra("radio_mode"); float f = i.getFloatExtra("frq_total", 0);
     String t = (b == null ? "FM" : b) + " " + (f >= 200 ? String.format(Locale.US, "%.0f", f) : String.format(Locale.US, "%.1f", f)); if (!t.equals(title)) { title = t; second = null; art = null; turn++; } }
    if (i.hasExtra("broad_name")) second = i.getStringExtra("broad_name");
   } else {
    String k = mode == 129 ? "title" : "filename";   // the sounds of nature
    if (i.hasExtra(k)) { String t = i.getStringExtra(k); if (t != null && !t.equals(title)) { title = t; second = null; at = length = -1; turn++; if (mode != 54 && mode != 115) art = null; if (art == null && t.equals(keptTitle) && mode == keptMode) art = keptArt; } }
    if (i.hasExtra("artist_name")) second = i.getStringExtra("artist_name");
    at = number(i, "audio_current_time", at); length = number(i, "audio_total_time", length);
   }
   if (i.hasExtra("artwork_raw_image")) Log.d(Entry.TAG, "picture, kind " + i.getIntExtra("albumart_type", -1) + ", own " + i.getIntExtra("artwork_index", -1) + ", from the phone " + i.getBooleanExtra("isAVRCPAlbumArt", false));
   if (i.hasExtra("artwork_index") && i.getIntExtra("albumart_type", 1) == 0) { art = null; turn++; }   // one of the stock's own landscapes for a song without a picture
   else if (i.hasExtra("artwork_raw_image")) picture(i.getByteArrayExtra("artwork_raw_image"));
   show();
  } catch (RuntimeException e) { Log.w(Entry.TAG, "media", e); }
 } };

 private void picture(final byte[] b) {
  if (b == null || b.length == 0) { art = null; return; }
  final int t = turn;
  back.post(new Runnable() { public void run() {
   Bitmap r = null;
   try {
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeByteArray(b, 0, b.length, o);
    for (o.inSampleSize = 1; Math.min(o.outWidth, o.outHeight) / (o.inSampleSize * 2) >= 90; ) o.inSampleSize *= 2;
    o.inJustDecodeBounds = false; r = BitmapFactory.decodeByteArray(b, 0, b.length, o);
   } catch (RuntimeException e) { } catch (OutOfMemoryError e) { }
   final Bitmap x = r;
   ui.post(new Runnable() { public void run() { if (t == turn) { art = x; show(); } } });
  } });
 }

 /** The sources send their place in the song by themselves, about once a second while it plays: nothing here counts on. */
 private static long number(Intent i, String key, long old) {
  if (!i.hasExtra(key)) return old;
  Object v = i.getExtras().get(key);
  if (v instanceof Number) return ((Number) v).longValue();
  long n = 0; try { for (String w : String.valueOf(v).split(":")) n = n * 60 + Long.parseLong(w.trim()); } catch (NumberFormatException e) { return -1; }   // "215" or "3:35"
  return n;
 }
 private Object[] source() { for (Object[] x : FROM) if ((Integer) x[0] == mode) return x; return null; }
 private void ask() { Object[] x = source(); if (x == null || off) return; try { a.sendBroadcast(new Intent(ASK).setPackage((String) x[1])); } catch (RuntimeException e) { } }
 private void show() {
  if (off || mode == 0) seen.media("Media Off", null, null);
  else if (mode == -2) seen.media("", null, null);
  else seen.media(title == null || title.trim().length() == 0 ? ("ko".equals(Locale.getDefault().getLanguage()) ? "재생 정보 없음" : "No information") : title.trim(), second == null ? null : second.trim(), art);
  seen.part(!off && mode > 4 && title != null && length > 0 && at >= 0 && at <= length ? (float) ((double) at / length) : -1);
 }

 /** The screen of what plays, as a press on the stock home screen's media widget opens it. */
 void open() {
  final int m = mode; final boolean o = off;
  back.post(new Runnable() { public void run() {
   if (!o && m > 0) try {
    modes().getClass().getMethod("launchModeByWidget", int.class, boolean.class, String.class, String.class).invoke(modes(), m, true, Entry.SCREEN, Entry.APP);
    return;
   } catch (Exception e) { Log.w(Entry.TAG, "media screen", e); }
   try { a.startActivity(new Intent(Intent.ACTION_MAIN).setClassName("com.hkmc.av.app.mediagate", "com.hkmc.av.app.mediagate.MediaGateActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
   catch (RuntimeException e) { Log.w(Entry.TAG, "media screen", e); }
  } });
 }

 private Object modes() throws Exception {
  if (modes != null && ((android.os.IInterface) modes).asBinder().isBinderAlive()) return modes;
  IBinder b = (IBinder) Class.forName("android.os.ServiceManager").getMethod("checkService", String.class).invoke(null, "com.hkmc.micom.mode");
  if (b == null) throw new IllegalStateException("no mode service");
  return modes = Class.forName("com.hkmc.mode.IModeManager$Stub", false, a.getClassLoader()).getMethod("asInterface", IBinder.class).invoke(null, b);
 }
 private int readMode() { try { return (Integer) modes().getClass().getMethod("getCurrentMode").invoke(modes()); } catch (Exception e) { return -1; } }
 private boolean readOff() {
  try {
   if (power == null) power = Class.forName("com.hkmc.power.MicomPowerManager", false, a.getClassLoader()).getConstructor(Context.class).newInstance(a);
   return Boolean.TRUE.equals(power.getClass().getMethod("isAvDisabled").invoke(power));
  } catch (Exception e) { return false; }
 }
}
