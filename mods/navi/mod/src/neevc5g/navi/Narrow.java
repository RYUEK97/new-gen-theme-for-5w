/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.os.SystemClock;
import android.util.Log;
import android.view.SurfaceView;
import android.view.View;
import android.view.ViewGroup;
import java.lang.reflect.Method;

/** A page that the engine draws below the place of Android's bar (search, lists) is shown from the top of the glass (Bar, Full):
 * the surface is laid 90 higher and is as high as what the engine draws, 1920 x 720. Nothing is scaled, and nothing is moved
 * sideways: the theme's climate strips are not there on pages, and on the map our screen files make room. */
final class Narrow {
 private final Activity owner; private SurfaceView map; private int own, high, up;
 Narrow(Activity a) { owner = a; }
 /** The surface is shown so far up: a page that the engine draws below the place of Android's bar begins at the top of the glass. */
 void lift(int u) { if (u != up) put(u); }
 private void put(int u) {
  try {
   if (map == null || !map.isAttachedToWindow()) { map = find(owner.getWindow().getDecorView(), 0); if (map == null) { Log.w(Entry.TAG, "no surface"); return; } own = map.getLayoutParams().width; high = map.getLayoutParams().height; }
   final long t = SystemClock.uptimeMillis();
   map.getHolder().setFixedSize(Edge.WIDE, Edge.HIGH);
   ViewGroup.LayoutParams p = map.getLayoutParams(); p.width = own; p.height = u > 0 ? Edge.HIGH : high;
   if (p instanceof ViewGroup.MarginLayoutParams) ((ViewGroup.MarginLayoutParams) p).topMargin = -u; else map.setY(-u);
   map.setLayoutParams(p); up = u;
   map.addOnLayoutChangeListener(new View.OnLayoutChangeListener() { public void onLayoutChange(View v, int l, int a, int r, int b, int ol, int oa, int or, int ob) { v.removeOnLayoutChangeListener(this); again(t); } });
   map.requestLayout();
  } catch (RuntimeException e) { Log.w(Entry.TAG, "page not lifted", e); }
 }
 /** The surface asks for its new place only when its own numbers change; those are the engine's 1920 x 720, so it is told. */
 private void again(long t) {
  try { Method m = SurfaceView.class.getDeclaredMethod("updateWindow", boolean.class, boolean.class); m.setAccessible(true); m.invoke(map, true, false); Log.i(Entry.TAG, "surface " + map.getWidth() + " wide" + (up > 0 ? ", " + up + " up" : "") + " after " + (SystemClock.uptimeMillis() - t) + " ms"); }
  catch (Exception e) { Log.w(Entry.TAG, "surface not told", e); }
 }
 private static SurfaceView find(View v, int depth) {
  if (v instanceof SurfaceView) return (SurfaceView) v;
  if (depth < 8 && v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) { SurfaceView s = find(((ViewGroup) v).getChildAt(i), depth + 1); if (s != null) return s; }
  return null;
 }
}
