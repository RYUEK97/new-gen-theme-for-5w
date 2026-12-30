/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import java.nio.ByteBuffer;

/** How the box of the next turn becomes the list of the turns and the other way round (Fold draws it), as measured on the real ccNC: an empty
 * plate holds its top right corner and grows to the left and downward, fast first and slow at the end, then the list's texts come; back, the large
 * plate shrinks to the box and fades meanwhile. Which of the two a frame of the engine has is seen on one line of it, just under the top edge
 * and above every letter: the plate is the only run of one dark colour that is exactly as wide as the box or the list. No Android in it. */
final class FoldLook {
 static final int NONE = 0, BOX = 1, LIST = 2;
 /** The line of the glass that is looked at, and the part of it. */
 static final int LINE = 102, X = 600, WIDE = 1920 - X;
 /** The list (right-30-list), the box (zzzzz-fin-70): BOX_H with one turn, TWO_H with the small box of the turn after it on top. */
 static final int LIST_W = 609, LIST_H = 518, HEAD = 78, RULE = 80, BOX_W = 410, SMALL_W = 345, BOX_H = 147, TWO_H = 213, LIST_ROUND = 16, BOX_ROUND = 12, TOP = 95;
 /** ms. FREE: the plate is as good as full, the engine's own list may be on the glass under it. */
 static final int OPEN = 250, FREE = 210, TEXT = 120, CLOSE = 300, LONGEST = 450, ALL = 1000, ARMED = 1500, SURE = 40;
 private static final int NEAR = 5, DARK = 120, SAME = 4;   // NEAR: the plate lets 2 % of the map through; the night map has grounds only 7 from the list's

 // what the line says
 int kind, right, colour; boolean two;
 /** The line, RGBA, from X on. top: where the plate begins (its corner is round there). */
 void look(ByteBuffer b, int n) {
  kind = NONE; int s = 0; set(b, 0);
  for (int x = 1; x <= n; x++) {
   if (x < n && near(b, x)) continue;
   int k = kind(x - s);
   if (k == NONE && x - s > SMALL_W) { set(b, x - 3); for (s = x - 3; s > 0 && near(b, s - 1); ) s--; k = kind(x - s); }   // a ground hardly lighter goes over into the plate through its soft edge: seen from the other side it does not
   int w = x - s;
   if (k > kind && dark()) { kind = k; right = X + x; two = w <= SMALL_W + 2; colour = colour(b, s + w / 2); }
   s = x; if (x < n) set(b, x);
  }
 }
 private static int kind(int w) { return w > LIST_W - 24 && w <= LIST_W + 2 ? LIST : w > SMALL_W - 24 && w <= SMALL_W + 2 || w > BOX_W - 24 && w <= BOX_W + 2 ? BOX : NONE; }
 /** The darkest of the run so far: what the map adds to the plate makes it lighter only. */
 private final int[] least = new int[3];
 private void set(ByteBuffer b, int x) { for (int i = 0; i < 3; i++) least[i] = b.get(x * 4 + i) & 255; }
 private boolean near(ByteBuffer b, int x) {
  for (int i = 0; i < 3; i++) if (Math.abs((b.get(x * 4 + i) & 255) - least[i]) > NEAR) return false;
  for (int i = 0; i < 3; i++) least[i] = Math.min(least[i], b.get(x * 4 + i) & 255);
  return true;
 }
 private boolean dark() { return least[0] <= DARK && least[1] <= DARK && least[2] <= DARK; }
 static int colour(ByteBuffer b, int x) { return 0xff000000 | (b.get(x * 4) & 255) << 16 | (b.get(x * 4 + 1) & 255) << 8 | b.get(x * 4 + 2) & 255; }
 static boolean near(int a, int b) { for (int s = 0; s <= 16; s += 8) if (Math.abs((a >> s & 255) - (b >> s & 255)) > NEAR) return false; return true; }
 /** A column of the glass from y on, the lowest line first (GL): the first line from above that has the plate's colour. */
 static int top(ByteBuffer b, int n, int y, int colour) { for (int i = n - 1; i >= 0; i--) if (near(colour(b, i), colour)) return y + n - 1 - i; return TOP; }
 /** The plate's right end: on the line that is looked at its round corner takes a little of it. */
 static int end(int right, int top, int round) { float d = Math.max(0, round - (LINE + .5f - top)); return right + Math.round(round - (float) Math.sqrt(round * round - d * d)); }

 // which of the two there was before: from the frames since the press, or, if the engine was faster than they came, from the last time and where the press was
 static boolean turned(int before, int beforeRight, int kind, int right) { return before != NONE && kind != NONE && kind != before && Math.abs(right - beforeRight) <= SAME; }
 static boolean fits(int before, int right, float x) { return before == BOX ? x > right - BOX_W && x <= right : before == LIST && x >= right - LIST_W && x < right - LIST_W + RULE; }
 /** Whether what there was before that press still counts at the first frame after it. A frame that soon has the state itself: no finger is up again within SURE ms. */
 static boolean known(long since, int before, int right, float x) { return since >= SURE && fits(before, right, x); }
 /** A press that may be meant for one of the two keys. */
 static boolean press(float x, float y) { return x >= X && y >= 85 && y < 340; }

 // the movement
 static float way(long t, int ms) { float f = 1 - Math.max(0, Math.min(1, t / (float) ms)); return 1 - f * f * f; }
 static float at(float from, float to, float way) { return from + (to - from) * way; }
 /** How much of the plate is seen. Opening: from the moment the engine's list is under it (since; -1: not yet). Closing: less and less all the way. */
 static float opening(long since) { return since < 0 ? 1 : 1 - Math.min(1, since / (float) TEXT); }
 static float closing(long t) { return 1 - Math.max(0, Math.min(1, t / (float) CLOSE)); }
 static int mix(int a, int b, float f) { int c = 0xff000000; for (int s = 0; s <= 16; s += 8) c |= Math.round((a >> s & 255) + ((b >> s & 255) - (a >> s & 255)) * f) << s; return c; }
}
