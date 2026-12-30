/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import java.util.Map;

/** Which screens of the engine are shown without Android's bar at the top, as the real ccNC shows its search and lists. The
 * engine asks for the bar by the number of the screen and lays these pages out 630 high below it (both in its machine code,
 * which is not changed); so the page is shown 90 higher, from the top of the glass, and the 90 below it are ours (Low).
 * No Android in it. */
final class Full {
 /** The bar's height: so far the page is lifted. */
 static final int UP = 90, PAGE = 630;
 /** What stands below the page. SEARCH: the back tile and the three words of the search. LIST: back, home, menu and the music part. */
 static final int NONE = 0, SEARCH = 1, LIST = 2, PLACES = 3;
 /** PLACES: a list with the map beside it (result of a search). Below it the row of the map screens: back, home, menu, the music
  * part, and in the middle of the room between them the page's two buttons (set as destination, add as waypoint), as the real ccNC
  * has its buttons in the bottom row: 298 wide, 16 apart, 74 high. They are pressed in the engine at the keys the screen file has on the page's lowest line. */
 static final int KEYS_END = 4 + 3 * 154, MUSIC = 1920 - 473, BTN = 298, GAP = 16, BTN_H = 74, BTN_X = (KEYS_END + MUSIC - 2 * BTN - GAP) / 2;
 /** Where the screen file has those two keys on the page's lowest line (their middles). */
 static final int ROUTE_X = 1171, TOUR_X = 1528;
 /** The stock buttons tell what they are through the frame itself: the screen file gives each of them, instead of its ground, a small
  * mark of two fields at the left end of its key on the page's lowest line (search/mk.py: Q::mk_on, Q::mk_off). The first field is
  * magenta, the second cyan while the button can be pressed and yellow while it cannot; a button the engine does not show has no mark.
  * Only which channels are there counts, so a mark under the engine's dark veil is still read. */
 static final int ROUTE_MARK = 1000, TOUR_MARK = 1357, GONE = 0, ON = 1, OFF = 2, BOTH = ON | ON << 2, UNKNOWN = -1;
 private static boolean two(int a, int b, int none) { return none <= 8 && a >= 14 && b >= 14 && Math.abs(a - b) <= 10; }
 /** One button from the two fields of its mark (red, green, blue of each). */
 static int mark(int r1, int g1, int b1, int r2, int g2, int b2) { return !two(r1, b1, g1) ? GONE : two(g2, b2, r2) ? ON : two(r2, g2, b2) ? OFF : GONE; }
 static int state(int route, int tour) { return route | tour << 2; }
 static int of(int state, int i) { return state < 0 ? GONE : state >> 2 * i & 3; }
 /** Where button i stands in the bottom row: two side by side in the middle, one alone in the middle; -1: not shown. */
 static int left(int state, int i) {
  if (of(state, i) == GONE) return -1;
  return of(state, 1 - i) == GONE ? (KEYS_END + MUSIC - BTN) / 2 : BTN_X + (BTN + GAP) * i;
 }
 /** How long the bar the engine asks for is held back until the engine's log has named the screen it is for. */
 static final int WAIT = 350;
 /** The lowest line of the page, in the engine's points: there our screen file has keys for the three words that stand below the search. */
 static final int KEYS = UP + PAGE - 4;
 static final int WORD = 180, WORDS = 341;
 private Full() {}

 /** A line of the list of screens: "name kind". */
 static void line(Map<String, Integer> to, String l) {
  String[] w = l.trim().split("\\s+");
  if (w.length == 2 && w[0].charAt(0) != '#') { int k = "search".equals(w[1]) ? SEARCH : "list".equals(w[1]) ? LIST : "places".equals(w[1]) ? PLACES : NONE; if (k != NONE) to.put(w[0], k); }
 }
 static int kind(Map<String, Integer> names, String top) { Integer k = top == null ? null : names.get(top); return k == null ? NONE : k; }
 /** What is done when the engine asks for the bar: SHOW it, keep it AWAY, or wait (LATER) for the screen's name: the bar is
  * away now and no name came just before, so the last one known is of the screen that is being left (the map). */
 static final int SHOW = 0, AWAY = 1, LATER = 2;
 static int asked(boolean full, boolean barShown, boolean named) { return full ? AWAY : barShown || named ? SHOW : LATER; }

 /** What a finger at x, y below the page (y from the page's end on) means. -1: nothing. 0: back. 1: home. 2: menu. 10..12: the words. 20, 21: the two buttons. */
 static int key(int kind, float x, float y) { return key(kind, x, y, BOTH); }
 /** The same with what the stock buttons are just now (state: Full.state). A button that is not shown or cannot be pressed is no key. */
 static int key(int kind, float x, float y, int state) {
  if (y < 0 || y >= UP || x < 0) return -1;
  if (kind == SEARCH) return x < 160 ? 0 : x >= WORD && x < WORD + 3 * WORDS ? 10 + (int) ((x - WORD) / WORDS) : -1;
  if (kind == LIST || kind == PLACES) {
   if (x >= 4 && x < KEYS_END) return (int) ((x - 4) / 154);
   if (kind == PLACES && y < BTN_H) for (int i = 0; i < 2; i++) { int x0 = left(state, i); if (x0 >= 0 && of(state, i) == ON && x >= x0 && x < x0 + BTN) return 20 + i; }
  }
  return -1;
 }
 /** Where the engine is pressed for a word (x on its lowest line); -1: not the engine's (back, home, menu). */
 static int press(int key) { return key >= 10 && key <= 12 ? WORD + WORDS * (key - 10) + WORDS / 2 : key == 20 ? ROUTE_X : key == 21 ? TOUR_X : -1; }
}
