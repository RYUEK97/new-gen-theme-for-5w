/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

/** How the message over the bottom row looks (Seek), measured from films of the real ccNC. No Android here (tests/SeekTest.java). */
final class SeekLook {
 static final int H = 90, GROUND = 0xff263140, EDGE = 0xff37414f, LINE = 2;   // the same by day and by night. The real one's window in the middle of the glass has 0xff1c242f / 0xff2e353f
 static final int BARS = 0xff1ab7ed, WORDS = 0xffeef1f3;
 static final int SIGN = 32, GAP = 20, SIZE = 32, LEAST = 20, MARGIN = 40;    // LEAST: no smaller letters, a longer text is cut
 static final int STEP = 33, STEPS = 40, FADE = 120;                          // ms
 private SeekLook() { }

 /** The first bar in a sign of 68 x 68, top and bottom, step by step; the others do the same LATER steps after it. */
 private static final float[] MOVE = {
  4.4f, 20.7f, 3.6f, 21.6f, 3.6f, 22.8f, 3.6f, 24.4f, 3.9f, 26.5f, 5.5f, 29.0f, 7.2f, 32.0f, 9.3f, 35.5f,
  12.2f, 39.6f, 15.5f, 44.4f, 19.4f, 48.6f, 23.9f, 52.5f, 28.4f, 56.5f, 32.5f, 58.7f, 36.0f, 61.4f, 39.0f, 62.5f,
  41.5f, 63.6f, 43.6f, 64.6f, 45.2f, 64.4f, 46.4f, 64.4f, 47.3f, 63.6f, 46.4f, 64.4f, 45.2f, 64.4f, 43.6f, 64.4f,
  41.5f, 64.1f, 39.0f, 62.5f, 36.0f, 60.8f, 32.5f, 58.7f, 28.4f, 55.8f, 23.6f, 52.5f, 19.4f, 48.6f, 15.5f, 44.1f,
  11.5f, 39.6f, 9.3f, 35.5f, 6.6f, 32.0f, 5.5f, 29.0f, 4.4f, 26.5f, 3.4f, 24.4f, 3.6f, 22.8f, 3.6f, 21.6f
 };
 private static final int[] LATER = {0, 10, 5, 15};
 private static final float[] LEFT = {6.1f, 22.1f, 37.9f, 53.9f}; private static final float WIDE = 8, OF = 68;
 /** The step so many ms after the message came. */
 static int step(long ms) { return ms < 0 ? 0 : (int) (ms / STEP % STEPS); }
 private static float move(int step, int bar, int end) { return MOVE[((step - LATER[bar]) % STEPS + STEPS) % STEPS * 2 + end] * SIGN / OF; }
 static float top(int step, int bar) { return move(step, bar, 0); }
 static float bottom(int step, int bar) { return move(step, bar, 1); }
 static float left(int bar) { return LEFT[bar] * SIGN / OF; }
 static float right(int bar) { return (LEFT[bar] + WIDE) * SIGN / OF; }

 /** The engine shows its own sign with these two of its messages: a way is searched, or searched again. */
 static boolean bars(int popup) { return popup == 488 || popup == 489; }
 /** One line: the engine breaks some of its texts itself. */
 static String line(String s) { return s == null ? "" : s.replaceAll("[\\s\\u00a0]+", " ").trim(); }
 /** The room for the words. */
 static float room(int width, boolean bars) { return width - 2 * MARGIN - (bars ? SIGN + GAP : 0); }
 /** The size of the letters for a text that is so wide at SIZE. */
 static float size(float wide, float room) { return wide <= room || wide <= 0 ? SIZE : Math.max(LEAST, (float) Math.floor(SIZE * room / wide)); }
 /** Where sign and words together begin, in the middle of the row. */
 static float start(int width, float words, boolean bars) { return Math.round((width - words - (bars ? SIGN + GAP : 0)) / 2f); }
 static float words(float start, boolean bars) { return start + (bars ? SIGN + GAP : 0); }
}
