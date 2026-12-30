/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.opengl.GLES20;
import android.util.Log;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/** The last touch to a frame of a page that is shown from the top of the glass (Full), after the engine has drawn it and before it is
 * shown. Three things that are set in the engine's machine code and not in the screen file:
 * - the engine paints the letters that match the searched word green in the search's list (SceneSchPortal::setHighlightColor);
 *   they become the blue the result lists have in the screen file. Only what lies on the way from the list's ground to that green is changed;
 * - it draws a line of one point (#f0f0f0 by day, #121212 by night) where Android's bar would end: the page's first line stands there instead;
 * - the marks by which the mod knows the page's buttons (Full.mark) show one line above our row: once read, the line above covers them.
 * The engine finds its state as it was. If anything is missing here the frame stays the engine's. The engine's thread only. */
final class Touch {
 /** From the lowest line of the frame. The line of the bar's end (the engine's surface stands 89 higher than the glass: its line 89 is the glass's first), and the words of the search's list (page 1440..1864 x 98..594: the scroll bar and the signs are not in it). */
 static final int LINE = Glass.HIGH - Full.UP, X = 1440, W = 424, H = 496, Y = Glass.HIGH - Full.UP - 594, MARK = 8;
 /** The engine's green, the lists' blue. */
 static final int GREEN = 0x25c29b, BLUE = 0x2dc4f3;
 private static final int WIDE = 1920;
 private static final String VERTEX = "attribute vec2 p; uniform vec2 k; varying vec2 t; void main() { t = p * k; gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0); }",
  PLAIN = "precision mediump float; uniform sampler2D s; varying vec2 t; void main() { gl_FragColor = vec4(texture2D(s, t).rgb, 1.0); }",
  // how much of the green is in a point: green less blue is 39 in the green itself, -6 in the ground, less than that in every white and grey letter
  WORDS = "precision mediump float; uniform sampler2D s; varying vec2 t; void main() { vec3 c = texture2D(s, t).rgb;"
   + " float a = c.g > c.r ? clamp(((c.g - c.b) * 255.0 + 6.0) / 45.0, 0.0, 1.0) : 0.0; gl_FragColor = vec4(c + a * vec3(8.0, 2.0, 88.0) / 255.0, 1.0); }";
 private final FloatBuffer square = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
 private final int[] was = new int[1], view = new int[4], pic = new int[2]; private final boolean[] mask = new boolean[4];
 private static final int WRONG = 5;
 private Object context; private int at, plain, words; private boolean dead; private int wrong;
 Touch() { square.put(new float[] {0, 0, 1, 0, 0, 1, 1, 1}).position(0); }

 private static final int[] SWITCH = {GLES20.GL_BLEND, GLES20.GL_SCISSOR_TEST, GLES20.GL_DEPTH_TEST, GLES20.GL_STENCIL_TEST, GLES20.GL_CULL_FACE, GLES20.GL_DITHER};
 private int get(int what) { GLES20.glGetIntegerv(what, was, 0); return was[0]; }

 /** One frame of a page of this kind (Full). context: the one the engine draws in; what was made belongs to it. */
 void frame(int kind, Object context) {
  if (dead || kind == Full.NONE) return;
  while (GLES20.glGetError() != GLES20.GL_NO_ERROR) ;
  int frame = get(GLES20.GL_FRAMEBUFFER_BINDING), program = get(GLES20.GL_CURRENT_PROGRAM), unit = get(GLES20.GL_ACTIVE_TEXTURE), buffer = get(GLES20.GL_ARRAY_BUFFER_BINDING);
  GLES20.glGetIntegerv(GLES20.GL_VIEWPORT, view, 0); GLES20.glGetBooleanv(GLES20.GL_COLOR_WRITEMASK, mask, 0);
  GLES20.glActiveTexture(GLES20.GL_TEXTURE0); int texture = get(GLES20.GL_TEXTURE_BINDING_2D);
  int on = 0; for (int i = 0; i < SWITCH.length; i++) if (GLES20.glIsEnabled(SWITCH[i])) { on |= 1 << i; GLES20.glDisable(SWITCH[i]); }
  boolean ours = false;
  try {
   if (context != this.context) make(context);
   GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, 0); GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0); GLES20.glColorMask(true, true, true, true);
   GLES20.glEnableVertexAttribArray(at); ours = true; GLES20.glVertexAttribPointer(at, 2, GLES20.GL_FLOAT, false, 0, square);
   piece(plain, pic[0], WIDE, 1, 0, LINE - 1, WIDE, 1, 0, LINE);
   if (kind == Full.PLACES) for (int y = 1; y >= 0; y--) { piece(plain, pic[0], WIDE, 1, Full.ROUTE_MARK, y + 1, MARK, 1, Full.ROUTE_MARK, y); piece(plain, pic[0], WIDE, 1, Full.TOUR_MARK, y + 1, MARK, 1, Full.TOUR_MARK, y); }
   if (kind == Full.SEARCH) piece(words, pic[1], W, H, X, Y, W, H, X, Y);
   int e = GLES20.glGetError(); if (e != GLES20.GL_NO_ERROR) throw new IllegalStateException("GL " + e); wrong = 0;
  } catch (RuntimeException e) {   // one frame's stray error is no reason to leave them for good; several on end are
   dead = context != this.context || ++wrong >= WRONG; Log.w(Entry.TAG, dead ? "the pages stay as the engine draws them" : "one frame of a page without its last touch", e);
  }
  if (ours) GLES20.glDisableVertexAttribArray(at);
  GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture); GLES20.glActiveTexture(unit); GLES20.glUseProgram(program);
  GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, buffer); GLES20.glBindFramebuffer(GLES20.GL_FRAMEBUFFER, frame);
  GLES20.glViewport(view[0], view[1], view[2], view[3]); GLES20.glColorMask(mask[0], mask[1], mask[2], mask[3]);
  for (int i = 0; i < SWITCH.length; i++) if ((on & 1 << i) != 0) GLES20.glEnable(SWITCH[i]);
 }
 /** A part of the frame through a program to a place of the frame. */
 private void piece(int program, int texture, int tw, int th, int x, int y, int w, int h, int toX, int toY) {
  GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture); GLES20.glCopyTexSubImage2D(GLES20.GL_TEXTURE_2D, 0, 0, 0, x, y, w, h);
  GLES20.glUseProgram(program); GLES20.glUniform2f(GLES20.glGetUniformLocation(program, "k"), w / (float) tw, h / (float) th);
  GLES20.glViewport(toX, toY, w, h); GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
 }
 private void make(Object c) {
  at = get(GLES20.GL_MAX_VERTEX_ATTRIBS) - 1;   // the last one: the engine's own begin at 0
  plain = program(PLAIN); words = program(WORDS);
  GLES20.glGenTextures(2, pic, 0);
  for (int i = 0; i < 2; i++) {
   GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, pic[i]);
   GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_NEAREST); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_NEAREST);
   GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE); GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
   GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGB, i == 0 ? WIDE : W, i == 0 ? 1 : H, 0, GLES20.GL_RGB, GLES20.GL_UNSIGNED_BYTE, null);
  }
  context = c; Log.i(Entry.TAG, "the pages' last touch is ready");
 }
 private int program(String fragment) {
  int p = GLES20.glCreateProgram();
  for (int i = 0; i < 2; i++) { int s = GLES20.glCreateShader(i == 0 ? GLES20.GL_VERTEX_SHADER : GLES20.GL_FRAGMENT_SHADER); GLES20.glShaderSource(s, i == 0 ? VERTEX : fragment); GLES20.glCompileShader(s); GLES20.glAttachShader(p, s); GLES20.glDeleteShader(s); }
  GLES20.glBindAttribLocation(p, at, "p"); GLES20.glLinkProgram(p); GLES20.glGetProgramiv(p, GLES20.GL_LINK_STATUS, was, 0);
  if (was[0] == 0) throw new IllegalStateException(GLES20.glGetProgramInfoLog(p));
  return p;
 }
}
