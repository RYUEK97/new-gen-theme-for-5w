/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Which pair stands in the middle cell (Goal), as chosen, kept in a file of the navigation's own; and the texts cut
 * into figures and units. No Android here (tests/GoalTest.java). */
final class GoalMode {
 static final int ARRIVAL = 0, LEFT = 1, BATTERY = 2, FAR = 4;   // the four things
 /** The choices: how far and when (GOING), the battery at the goal and the time left (REST), the two pairs in turn. The numbers are those in the file of before. */
 static final int GOING = ARRIVAL, REST = LEFT, TURNS = 3, FIRST = TURNS;   // FIRST: until something is chosen
 static final int[] MODES = {GOING, REST, TURNS};
 static final String[] NAMES = {"\uac70\ub9ac \u00b7 \ub3c4\ucc29 \uc2dc\uac04", "\ub3c4\ucc29 \uc608\uc0c1 \ubc30\ud130\ub9ac \u00b7 \ub0a8\uc740 \uc2dc\uac04", "\ubc88\uac08\uc544 \ud45c\uc2dc"};
 static final int SHORT = 2, LONG = 15;   // seconds a pair stays
 private final File file; private int mode = FIRST, time = 6;
 GoalMode(File f) { file = f; kept(); }
 int get() { return mode; }
 int time() { return time; }
 void set(int m) { if (m == GOING || m == REST || m == TURNS) { mode = m; keep(); } }
 void time(int s) { if (s >= SHORT && s <= LONG && s != time) { time = s; keep(); } }
 private void keep() {
  try { File n = new File(file.getPath() + ".new"); FileOutputStream o = new FileOutputStream(n); try { o.write('0' + mode); o.write('0' + time); o.getFD().sync(); } finally { o.close(); } if (!n.renameTo(file)) n.delete(); } catch (IOException e) { }
 }
 /** Two signs, counted from 0; a file of before has only the first. */
 private void kept() {
  try { FileInputStream i = new FileInputStream(file); try { int c = i.read() - '0', s = i.read() - '0'; if (c == GOING || c == TURNS) mode = c; else if (c == REST || c == BATTERY) mode = REST; if (s >= SHORT && s <= LONG) time = s; } finally { i.close(); } } catch (IOException e) { }
 }
 /** The forecast comes now and then only: the last one stays as long as the car is guided, a new one takes its place. b: -2 no way, -1 nothing
  * known just now. While a way is searched again there may be none for a moment: that ends nothing. */
 static final class Last {
  private static final long GAP = 3000;
  private int battery = -1; private long gone = -1;
  int of(int b, long now) {
   if (b == -2) { if (gone < 0) gone = now; return b; }
   if (gone >= 0 && now - gone > GAP) battery = -1;
   gone = -1; if (known(b)) battery = b;
   return battery;
  }
 }
 /** The pair of a choice; without a battery to speak of only the time. */
 boolean turns() { return mode == TURNS; }
 int[] pair(int what, int battery) { return what == GOING ? new int[] {FAR, ARRIVAL} : known(battery) ? new int[] {BATTERY, LEFT} : new int[] {LEFT}; }
 private static boolean known(int battery) { return battery >= 0 && battery <= 100; }
 /** What stands there now. was: what did; turned: its time is over. */
 int shown(int was, boolean turned) {
  if (mode != TURNS) return mode;
  if (was != GOING && was != REST) return GOING;
  return turned ? GOING + REST - was : was;
 }
 /** The upper edge of the engine's window on the way with so many stops before the goal. */
 static int top(int stops) { return stops <= 0 ? 215 : stops == 1 ? 164 : 113; }
 static String percent(int battery) { return battery < 0 || battery > 100 ? "\u2014" : battery + "%"; }
 static boolean strong(String run) { return run.length() > 0 && figure(run.charAt(0)); }
 private static boolean figure(char c) { return c >= '0' && c <= '9' || c == ':' || c == '.' || c == ',' || c == '-' || c == '\u2014' || c == '~'; }
 /** "379 km" -> 379, km; "5시간 12분" -> 5, 시간, 12, 분. No blanks. */
 static List<String> runs(String s) {
  List<String> l = new ArrayList<String>(); int from = -1; boolean f = false;
  for (int i = 0; i <= s.length(); i++) {
   char c = i < s.length() ? s.charAt(i) : ' '; boolean blank = c <= ' ' || c == '\u00a0';
   if (from >= 0 && (blank || figure(c) != f)) { l.add(s.substring(from, i)); from = -1; }
   if (!blank && from < 0) { from = i; f = figure(c); }
  }
  return l;
 }
}
