/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

/** The theme's climate strips (76 wide) stand at the right edge, at the left edge or at both, above the bottom row only
 * (y < 630), and only while a map is in front. The engine has one value to be told "a strip" with; which things step aside for
 * it is in the screen file, and there are three of those (the package's service lays the one for the theme's choice):
 *   RIGHT  what stands at the right end goes 76 to the left          (screen)
 *   LEFT   what stands at the left end goes 76 to the right          (screen@left)
 *   BOTH   both                                                       (screen@both)
 * In none of them the bottom row (630..720) moves, and the surface is always shown whole: nothing is moved or scaled here.
 * No Android in it. */
final class Sides {
 static final int WIDE = 1920, STRIP = 76, BOTTOM = 630, RIGHT = 0, BOTH = 1, LEFT = 2;
 /** The screen file the engine runs with (the service's word neevc5g.navi.both). */
 static volatile int file = RIGHT;
 private Sides() { }
 static int file(String word) { return "1".equals(word) ? BOTH : "2".equals(word) ? LEFT : RIGHT; }
 /** Whether the engine is told "a strip". map: a map screen is in front (else there is no strip at all). A strip the
  * screen file has no room for (the theme's choice was changed, the navigation has not started again yet) is not told. */
 static boolean told(int file, int left, int strip, boolean map) {
  if (!map) return false;
  return file == LEFT ? left > 0 : file == BOTH ? left > 0 || strip > 0 : strip > 0;
 }
 /** How far what stands at the right end is to the left (our own views there: the clock, the place of the junction's picture). */
 static int right(int file, int left, int strip, boolean map) { return file != LEFT && told(file, left, strip, map) ? STRIP : 0; }
 /** How far what stands at the left end is to the right. */
 static int left(int file, int left, int strip, boolean map) { return file != RIGHT && told(file, left, strip, map) ? STRIP : 0; }
 /** What the theme hears of the screen in front (neevc5g.navi.SCREEN, kind). top: the engine's name of it; moved: the map is moved
  * by hand; park: that map is the one of an indoor car park; window: a window of the engine that darkens the screen is open. */
 static String kind(String top, boolean moved, boolean park, boolean window) {
  if (top == null || top.length() == 0 || "Map_Normal".equals(top)) return window ? "menu" : moved ? park ? "park" : "moved" : "map";
  if ("Map_Overview".equals(top)) return "route";
  if ("Search_Places".equals(top)) return "search";
  if (top.startsWith("Search_") || "Map_Preview".equals(top) || "Popup_RouteAddWaypoint".equals(top)) return "list";
  if (top.startsWith("Menu") || top.startsWith("Setting")) return "menu";
  return "other";
 }









 static final int SPLIT = 640, CARD = 488;
 static int split(int left, int right) { return CARD - left + right; }
 static int centre(int now, int left, int right, boolean pictured, boolean ours) {
  int whole = (left - right) / 2, rest = -split(left, right) / 2;
  if (now == 0 || now == STRIP / 2 || now == -STRIP / 2) return pictured ? rest : whole;
  if (now == -SPLIT / 2 || now == -split(0, 0) / 2 || now == -split(STRIP, 0) / 2 || now == -split(0, STRIP) / 2) return ours && !pictured ? whole : rest;
  return now;
 }
 /** The strips are there on these only. */
 static boolean map(String kind) { return "map".equals(kind) || "guide".equals(kind) || "moved".equals(kind) || "park".equals(kind); }
}
