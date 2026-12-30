/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

/** What Listen reads in the engine's log, and what it makes of it. No Android in it. */
final class Heard {
 /** The engine tells in its log when the word in the search box changed (with the word). */
 static final String CHANGED = "Request Method(Search_PlacesRecommendChangeKeyword)";
 /** NONE; COMES: the engine learns that the car listens; AWAY: its search page puts the keyboard away because of that (it does so twice, a second apart). */
 static final int NONE = 0, COMES = 1, AWAY = 2;
 private Heard() {}

 /** The word the box has now; null: the line does not say. */
 static String box(String line) {
  if (!line.contains(CHANGED)) return null;
  int a = line.indexOf("keyWord("), b = a < 0 ? -1 : line.indexOf("), arg1", a);
  return a >= 0 && b > a ? line.substring(a + 8, b) : null;
 }
 static int voice(String line) {
  if (line.contains("VR status updated: ")) return line.contains("curState(1)") ? COMES : NONE;
  if (!line.contains("StatusChanged, OnForeground=1, V")) return NONE;
  return line.contains(", VRStatus=1") || line.contains(", VUIStatus=1") ? AWAY : NONE;
 }
 /** Searched is only what was said: nothing else may stand in the box. */
 static boolean search(String said, String box) { return said != null && said.length() > 0 && said.equals(box); }
 /** Whether the theme's word belongs to the listening that goes on: not to an older one, and not to one that was ended (its number is 0 then). */
 static boolean ours(long now, long word) { return now != 0 && now == word; }
}
