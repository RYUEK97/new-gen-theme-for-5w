/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;



final class Picture {
 private static final Pattern
  // Who is meant: the engine keeps this for several maps (the split's, a preview), and the line with the change does not name it.
  WHO = Pattern.compile("\\[MC\\] (?:setDetailedViewMode : session\\((\\w+)\\) activity|setIlsMode session\\((\\w+)\\), activity|show session\\((\\w+)\\), activity)\\((\\w+)\\)"),

  KIND = Pattern.compile("\\[CMapData\\] setDetailedViewMode m_dispInfo\\.detailedViewMode\\(\\d+\\)=>\\((\\d+)\\)"),
  // the turns ahead in two lists (a short and a whole one), rd: how many metres to each; written about once a second under the name "Navi"
  TURN = Pattern.compile("\\[TBT\\]\\[Items\\] typ:([01]) (\\d+) rd:(\\d+) ");
 private static final int PASSED = 40, NEAR = 500;   // m: a picture comes about 400 before its turn
 private boolean ours, guided, shown, more;

 /** A quick look first: the engine writes a hundred lines a second. */
 static boolean about(String l) { return l.contains("] setDetailedViewMode ") || l.contains("[MC] setIlsMode session(") || l.contains("[MC] show session("); }

 void line(String l) {
  Matcher m = KIND.matcher(l);
  if (m.find()) { if (ours) set(m.group(1).equals("1") || m.group(1).equals("2")); return; }
  m = WHO.matcher(l);
  if (!m.find()) return;
  ours = "Mainview".equals(m.group(4)) && "Front".equals(m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3));
  if (!ours) return;
  guided = l.contains("_bShowByRG(1)");
  if (m.group(1) != null && l.contains(" detailview(0)")) set(false);   // as it is before the change: the line of its end was lost
 }
 private void set(boolean yes) { if (shown && !yes) more = guided; shown = yes; }

 boolean shown() { return shown; }
 /** It went because the guidance is past it, so the next one may follow; not by a finger, nor because the map was left. */
 boolean more() { return more; }
 /** From the last turns the engine wrote: one is so near that its picture comes at once. If it wrote none, one may be. */
 static boolean soon(BufferedReader r) throws IOException {
  boolean any = false; boolean[] near = new boolean[2];
  for (String l; (l = r.readLine()) != null; ) {
   Matcher m = TURN.matcher(l);
   if (!m.find()) continue;
   int list = m.group(1).charAt(0) - '0'; long d = Long.parseLong(m.group(3));
   if ("1".equals(m.group(2))) near[list] = false;   // written anew
   any = true; if (d > PASSED && d <= NEAR) near[list] = true;
  }
  return !any || near[0] || near[1];
 }
}
