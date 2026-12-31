/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** The navigation's own classes have short names that differ from car to car. First the author's name; where that is not there, or is
 * something else, the one of the Kia K7 (YGPE, 260902). What a name stands for is looked at, not only whether it is there. No Android in it. */
final class Names {
 private static final String AT = "com.mnsoft.navi.";

 /** The handler that shows and hides the bar: NaviApp.ch() or cm(). */
 static Object handler(ClassLoader c, Class<?> kind) throws Exception { return call(c, "NaviApp", kind, "ch", "cm"); }
 /** The drawing thread: al.jj() (a number on the K7) or jf(). */
 static Object drawing(ClassLoader c) throws Exception { return call(c, "al", Object.class, "jj", "jf"); }
 /** What the drawing thread holds its EGL with: the field "dr" (a boolean on the K7) or "di". */
 static Field egl(Object thread) throws NoSuchFieldException {
  for (String n : new String[] {"dr", "di"}) try {
   Field f = thread.getClass().getDeclaredField(n); if (f.getType().isPrimitive()) continue; f.setAccessible(true); return f;
  } catch (NoSuchFieldException e) { }
  throw new NoSuchFieldException("the drawing thread's EGL");
 }
 /** To the engine: util.b.a(int, int, int, int, String) or b.b.a. */
 static Method tell(ClassLoader c) throws Exception { return method(c, new String[] {"util.b", "b.b"}, int.class, int.class, int.class, int.class, String.class); }
 /** To the engine, with a place: util.k.a(int, double, double, String) or b.k.a. */
 static Method post(ClassLoader c) throws Exception { return method(c, new String[] {"util.k", "b.k"}, int.class, double.class, double.class, String.class); }
 /** Where the listener for Android's notices is kept, an interface with onNotiStatusChanged: ab.lW or lM. */
 static Field notices(Class<?> ab) throws NoSuchFieldException {
  for (String n : new String[] {"lW", "lM"}) try {
   Field f = ab.getDeclaredField(n);
   if (f.getType().isInterface()) for (Method m : f.getType().getMethods()) if ("onNotiStatusChanged".equals(m.getName())) { f.setAccessible(true); return f; }
  } catch (NoSuchFieldException e) { }
  throw new NoSuchFieldException("the listener for notices");
 }

 private static Object call(ClassLoader c, String where, Class<?> kind, String... names) throws Exception {
  Class<?> k = c.loadClass(AT + where);
  for (String n : names) try {
   Method m = k.getDeclaredMethod(n); if (!Modifier.isStatic(m.getModifiers()) || !kind.isAssignableFrom(m.getReturnType())) continue;
   m.setAccessible(true); return m.invoke(null);
  } catch (NoSuchMethodException e) { }
  throw new NoSuchMethodException(where + ": " + kind.getSimpleName());
 }
 private static Method method(ClassLoader c, String[] where, Class<?>... takes) throws Exception {
  for (String w : where) try {
   Method m = c.loadClass(AT + w).getDeclaredMethod("a", takes); if (!Modifier.isStatic(m.getModifiers())) continue;
   m.setAccessible(true); return m;
  } catch (ClassNotFoundException e) { } catch (NoSuchMethodException e) { }
  throw new NoSuchMethodException(where[0] + ".a");
 }
}
