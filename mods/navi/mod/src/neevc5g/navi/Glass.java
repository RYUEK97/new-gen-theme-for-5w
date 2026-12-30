/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.opengl.GLES20;
import android.os.SystemClock;
import android.util.Log;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import javax.microedition.khronos.egl.EGL10;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.egl.EGLContext;
import javax.microedition.khronos.egl.EGLDisplay;
import javax.microedition.khronos.egl.EGLSurface;






final class Glass implements EGL10 {
 interface Seen { void come(ByteBuffer pixels, int left); void fresh(ByteBuffer pixels); void gone(); void shown(); void keys(int state); }   // the engine's thread
 static final int W = 456, H = 520, TOP = 94, LEFT = 1448, HIGH = 720;
 private static final int MARK = 493, STEP = 4, NEAR = 10; private static final int[] ONE = {0x10, 0x30, 0x40}, TWO = {0x30, 0x18, 0x40};
 private static final int AGAIN = 1000;
 static final int LONGEST = 1200;   // ms: no frame is kept back longer than this

 private final EGL10 to; private final Object owner; private final Field surface; private final Seen seen;
 private volatile long look, keep, again; private volatile boolean lent; private ByteBuffer room;   // again: when the next copy is due, 0 none; lent: the last one is still being read
 private volatile boolean want, tell; private volatile int left = LEFT;
 private final ByteBuffer two = ByteBuffer.allocateDirect(2 * STEP * 4).order(ByteOrder.nativeOrder()); private final int[] v = new int[1], pack = new int[1];

 private Glass(EGL10 to, Object owner, Field surface, Seen seen) { this.to = to; this.owner = owner; this.surface = surface; this.seen = seen; }
 /** Into the place of the EGL that the navigation's drawing thread holds; null: not there yet, or this navigation is another. */
 static Glass open(Activity a, Seen seen) {
  try {
   ClassLoader c = a.getClassLoader(); Method m = c.loadClass("com.mnsoft.navi.al").getDeclaredMethod("jj"); m.setAccessible(true); Object thread = m.invoke(null); if (thread == null) return null;
   Field f = thread.getClass().getDeclaredField("dr"); f.setAccessible(true); Object own = f.get(thread); if (own == null) return null;
   Field e = own.getClass().getDeclaredField("mEgl"), s = own.getClass().getDeclaredField("mEglSurface"); e.setAccessible(true); s.setAccessible(true);
   Object old = e.get(own); if (!(old instanceof EGL10)) return null;
   Glass g = new Glass((EGL10) old, own, s, seen); e.set(own, g); return g;
  } catch (Exception e) { Log.w(Entry.TAG, "the picture will not move", e); return null; }
 }
 /** The drawing thread may have begun anew with an EGL of its own. */
 boolean there() { try { Field e = owner.getClass().getDeclaredField("mEgl"); e.setAccessible(true); return e.get(owner) == this; } catch (Exception e) { return false; } }
 void close() {
  look = keep = again = 0; tell = false; keys = false; page = Full.NONE;
  try { Field e = owner.getClass().getDeclaredField("mEgl"); e.setAccessible(true); if (e.get(owner) == this) e.set(owner, to); } catch (Exception e) { Log.w(Entry.TAG, "EGL stays", e); }
 }
 /** From now on, ms long, each frame is asked whether the picture is there (or no longer). */
 void look(boolean want, int left, int ms) { this.want = want; this.left = left; if (!want && again != 0) again = 1; look = SystemClock.uptimeMillis() + ms; }
 void rest() { look = 0; }
 /** While a picture stands: a new copy of it once a second, for its way out. It costs the engine a few ms. */
 void renew(boolean yes) { again = yes ? 1 : 0; if (!yes) room = null; }
 void read() { lent = false; }
 /** The frames may be shown again; Seen.shown after the first of them. */
 void free() { tell = true; keep = 0; }

 /** The buttons of a list page (Full.mark): from now on each frame is asked what they are, and every change is told (Seen.keys); the first frame tells in any case. */
 void keys(boolean yes) { fresh = true; keys = yes; }
 /** The kind of the page in front (Full), shown from the top of the glass: each of its frames gets its last touch (Touch), after the marks are read. */
 void page(int kind) { page = kind; }
 private volatile int page; private final Touch touch = new Touch();
 private void touch(EGLSurface s) {
  try { if (s == surface.get(owner)) touch.frame(page, to.eglGetCurrentContext()); } catch (Exception e) { page = Full.NONE; Log.w(Entry.TAG, "no last touch", e); }
 }
 private volatile boolean keys, fresh; private int last = Full.UNKNOWN;
 private void probe(EGLSurface s) {
  try {
   if (s != surface.get(owner)) return;
   int st = Full.state(mark(Full.ROUTE_MARK), mark(Full.TOUR_MARK));
   if (fresh) { fresh = false; last = Full.UNKNOWN; }
   if (st != last) { last = st; seen.keys(st); }
  } catch (Exception e) { keys = false; Log.w(Entry.TAG, "the buttons' marks could not be read", e); seen.keys(Full.UNKNOWN); }
 }
 private int mark(int x) {
  two.clear(); if (read(x, 0, 2 * STEP, 1, two) == null) throw new IllegalStateException("no frame");
  return Full.mark(two.get(4) & 255, two.get(5) & 255, two.get(6) & 255, two.get(20) & 255, two.get(21) & 255, two.get(22) & 255);
 }
 /** True: this frame is not for the eye. */
 private boolean kept(EGLSurface s) {
  long t = SystemClock.uptimeMillis(), n = again; boolean asked = t < look;
  if (asked || n != 0 && t >= n) try {
   if (s != surface.get(owner)) return t < keep;
   boolean there = marked();
   if (n != 0 && t >= n) again = t + AGAIN; else n = 0;
   if (there && n != 0 && !lent) { ByteBuffer b = room = read(LEFT - Right.strip(), HIGH - TOP - H, W, H, room); if (b != null) { lent = true; seen.fresh(b); } }
   if (asked && there == want) {
    look = 0;
    if (want) { ByteBuffer b = read(left, HIGH - TOP - H, W, H, null); if (b != null) { keep = t + LONGEST; seen.come(b, left); } }
    else { again = 0; keep = t + LONGEST; seen.gone(); }
   }
  } catch (Exception e) { look = keep = again = 0; Log.w(Entry.TAG, "a frame could not be read", e); }
  catch (OutOfMemoryError e) { look = keep = again = 0; }
  return SystemClock.uptimeMillis() < keep;
 }
 /** A part of the frame, from the glass's top; the lowest line first. */
 boolean part(int x, int y, int w, int h, ByteBuffer b) { return read(x, HIGH - y - h, w, h, b) != null; }
 private boolean marked() {
  two.clear(); if (read(MARK, 0, 2 * STEP, 1, two) == null) return false;
  return near(1, ONE) && near(STEP + 2, TWO);
 }
 private boolean near(int at, int[] c) { for (int i = 0; i < 3; i++) if (Math.abs((two.get(at * 4 + i) & 255) - c[i]) > NEAR) return false; return true; }
 /** A part of the frame, the lowest line first. The engine finds everything as it was. */
 private ByteBuffer read(int x, int y, int w, int h, ByteBuffer b) {
  GLES20.glGetIntegerv(GLES20.GL_FRAMEBUFFER_BINDING, v, 0); int frame = v[0];
  GLES20.glGetIntegerv(GLES20.GL_PACK_ALIGNMENT, pack, 0);
  if (b == null) b = ByteBuffer.allocateDirect(w * h * 4).order(ByteOrder.nativeOrder());
  b.clear();   // whoever read it left it at its end
  if (frame != 0) GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0);
  if (pack[0] != 4) GLES20.glPixelStorei(GLES20.GL_PACK_ALIGNMENT, 4);
  while (GLES20.glGetError() != GLES20.GL_NO_ERROR) ;
  GLES20.glReadPixels(x, y, w, h, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, b); int e = GLES20.glGetError();
  if (pack[0] != 4) GLES20.glPixelStorei(GLES20.GL_PACK_ALIGNMENT, pack[0]);
  if (frame != 0) GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame);
  if (e != GLES20.GL_NO_ERROR) { Log.w(Entry.TAG, "reading a frame: " + e); return null; }
  return b;
 }

 private static volatile long still;
 /** The next ms no frame of the map's surface is shown, the last one stays; 0: they are shown again. Any thread. */
 static void hold(int ms) { still = ms <= 0 ? 0 : SystemClock.uptimeMillis() + ms; }
 private boolean held(EGLSurface s) { if (SystemClock.uptimeMillis() >= still) { still = 0; return false; } try { return s == surface.get(owner); } catch (Exception e) { still = 0; return false; } }

 private boolean mine(EGLSurface s) { try { return s == surface.get(owner); } catch (Exception e) { return false; } }
 public boolean eglSwapBuffers(EGLDisplay d, EGLSurface s) {
  if (mine(s) && Seek.frame()) return true;   // the engine's own search message is in it: ours is to be seen
  if (still != 0 && held(s)) return true;
  if (keys) probe(s);
  if ((look != 0 || keep != 0 || again != 0) && kept(s)) return true;
  if (mine(s) && Fold.frame(this)) return true;   // the turns' list has just come or gone: our plate is not there yet
  if (page != Full.NONE) touch(s);
  boolean ok = to.eglSwapBuffers(d, s);
  Goal.frame(); Fold.shown();
  if (tell) { tell = false; seen.shown(); }
  return ok;
 }
 public boolean eglChooseConfig(EGLDisplay d, int[] a, EGLConfig[] c, int n, int[] m) { return to.eglChooseConfig(d, a, c, n, m); }
 public boolean eglCopyBuffers(EGLDisplay d, EGLSurface s, Object p) { return to.eglCopyBuffers(d, s, p); }
 public EGLContext eglCreateContext(EGLDisplay d, EGLConfig c, EGLContext s, int[] a) { return to.eglCreateContext(d, c, s, a); }
 public EGLSurface eglCreatePbufferSurface(EGLDisplay d, EGLConfig c, int[] a) { return to.eglCreatePbufferSurface(d, c, a); }
 @Deprecated public EGLSurface eglCreatePixmapSurface(EGLDisplay d, EGLConfig c, Object p, int[] a) { return to.eglCreatePixmapSurface(d, c, p, a); }
 public EGLSurface eglCreateWindowSurface(EGLDisplay d, EGLConfig c, Object w, int[] a) { return to.eglCreateWindowSurface(d, c, w, a); }
 public boolean eglDestroyContext(EGLDisplay d, EGLContext c) { return to.eglDestroyContext(d, c); }
 public boolean eglDestroySurface(EGLDisplay d, EGLSurface s) { return to.eglDestroySurface(d, s); }
 public boolean eglGetConfigAttrib(EGLDisplay d, EGLConfig c, int a, int[] o) { return to.eglGetConfigAttrib(d, c, a, o); }
 public boolean eglGetConfigs(EGLDisplay d, EGLConfig[] c, int n, int[] m) { return to.eglGetConfigs(d, c, n, m); }
 public EGLContext eglGetCurrentContext() { return to.eglGetCurrentContext(); }
 public EGLDisplay eglGetCurrentDisplay() { return to.eglGetCurrentDisplay(); }
 public EGLSurface eglGetCurrentSurface(int r) { return to.eglGetCurrentSurface(r); }
 public EGLDisplay eglGetDisplay(Object n) { return to.eglGetDisplay(n); }
 public int eglGetError() { return to.eglGetError(); }
 public boolean eglInitialize(EGLDisplay d, int[] m) { return to.eglInitialize(d, m); }
 public boolean eglMakeCurrent(EGLDisplay d, EGLSurface w, EGLSurface r, EGLContext c) { return to.eglMakeCurrent(d, w, r, c); }
 public boolean eglQueryContext(EGLDisplay d, EGLContext c, int a, int[] o) { return to.eglQueryContext(d, c, a, o); }
 public String eglQueryString(EGLDisplay d, int n) { return to.eglQueryString(d, n); }
 public boolean eglQuerySurface(EGLDisplay d, EGLSurface s, int a, int[] o) { return to.eglQuerySurface(d, s, a, o); }
 public boolean eglTerminate(EGLDisplay d) { return to.eglTerminate(d); }
 public boolean eglWaitGL() { return to.eglWaitGL(); }
 public boolean eglWaitNative(int e, Object b) { return to.eglWaitNative(e, b); }
}
