/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.os.Handler;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Which screen the engine shows: it tells the Java side nothing of it, but writes it to this process's own log. */
final class Scene implements Runnable {
 /** kind: NONE, the BAR of the map, or a bottom in three PIECES (back, home, menu | buttons | our part). dim: a window of the engine is open that darkens everything behind it, the bar too */
 interface Seen { void scene(int kind, boolean dim); void picture(boolean shown, boolean more); void row(boolean taken); }
 /** The engine's messages that lie over the whole bottom row (its screen 4c565461), our part of it too: a route is searched, or searched again, and what stands in the same place. */
 private static final Pattern ROW = Pattern.compile("change popup complete: screen\\(1\\), popup\\(Popup_(?:Route(?:Re)?Calculating|Route_CalcFailTo(?:OfflineCal|Guide)|Route_NotifyChangeRecommendPOI_Toast|CalculatingDTEArea|InvaildMapVersion|ExpiredTestMap)\\)");
 static boolean row(String line) { return ROW.matcher(line).find(); }
 static final int NONE = 0, BAR = 1, PIECES = 2;
 // MOVED: the map of a car park has its own word for it, and ends without END!
 private static final Pattern
  TOP = Pattern.compile("(?:top scene updated: screen\\(1\\),.*curScene|Layout Update screen\\(1\\),.*Result scene)\\(([^)]+)\\)"),   // the first screen has only the second
  MOVED = Pattern.compile("setScrollMode session\\(Front\\), activity\\((?:Mainview\\), _bScrollMode\\((?=[01]\\) END!)|ParkingDetailView\\), _bScrollMode\\()([01])\\)"),
  WINDOW = Pattern.compile("(?:Local popup dim info: screen\\(1\\),.*isDimPopup|change popup complete: screen\\(1\\), popup)\\(([^)]+)\\)"),
  SIZE = Pattern.compile("Layout onSize screen\\(1\\), .*Width\\((\\d+)\\)"),
  DEMO = Pattern.compile("\\[SIMUL\\] Update shared data : m_eSimulationState \\[(\\d+)\\]");   // the route driven for show has a bottom row of its own
 private final Handler ui; private final Seen seen; private final Set<String> pieces;   // the other screens with such a bottom
 private volatile boolean closed; private volatile java.lang.Process log; private Thread reader;
 private String top = ""; private boolean moved, window, split, dim, demo, park, quick, taken;   // park: the map that is moved is the one of an indoor car park
 private final Picture picture = new Picture(); private boolean pictured;

 Scene(Handler ui, Seen seen, Set<String> pieces) { this.ui = ui; this.seen = seen; this.pieces = pieces; }
 void open() { if (reader != null || closed) return; reader = new Thread(this, "navi-ccnc-scene"); reader.setDaemon(true); reader.start(); }
 void close() { closed = true; final java.lang.Process p = log; if (p != null) new Thread() { public void run() { p.destroy(); } }.start(); }

 /** The next line; before it is waited for, a picture that came or went meanwhile. Not in the middle of the old lines that logcat begins with. */
 private String next(BufferedReader r, String me) throws java.io.IOException {
  boolean now = picture.shown() && (top.length() == 0 || "Map_Normal".equals(top)), more = picture.more();
  if (now != pictured && !r.ready()) { pictured = now; tell(now, more); if (!now && more && !soon()) tell(false, false); }
  String l = r.readLine();
  if (l != null && Picture.about(l)) { String[] w = l.split("\\s+", 4); if (w.length == 4 && w[2].equals(me)) { boolean was = picture.shown(); picture.line(l); if (was != picture.shown()) Motion.hint(!was); } }
  return l;
 }

 private void row(final boolean now, boolean was) { if (now == was) return; taken = now; ui.post(new Runnable() { public void run() { if (!closed) seen.row(now); } }); }
 private void tell(final boolean now, final boolean more) { ui.post(new Runnable() { public void run() { if (!closed) seen.picture(now, more); } }); }
 /** Whether the next picture may come at once: asked once at a picture's end, for the turns are among the many lines that are not read else (1500 are some three seconds). */
 private static boolean soon() {
  java.lang.Process p = null;
  try {
   p = new ProcessBuilder("/system/bin/logcat", "-b", "main", "-d", "-t", "1500", "-v", "brief", "-s", "Navi:I").redirectErrorStream(true).start();
   return Picture.soon(new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"), 8192));
  } catch (Exception e) { return true; }
  finally { if (p != null) p.destroy(); }
 }

 public void run() {
  int again = 0;
  while (!closed && again++ < 20) {
   long begun = SystemClock.uptimeMillis();
   try {
    log = new ProcessBuilder("/system/bin/logcat", "-v", "threadtime", "-s", "ExSL:V").redirectErrorStream(true).start();
    BufferedReader r = new BufferedReader(new InputStreamReader(log.getInputStream(), "UTF-8"), 8192);
    String me = Integer.toString(Process.myPid()), l; boolean c;
    while (!closed && (l = next(r, me)) != null) {
     Clock.line(l); Voice.line(l); Listen.line(l);
     if (l.contains("quick menu state updated: screen(1), state(")) {   // the menu that lies on the map's left part: no map screen for the strips while it is open
      String[] q = l.split("\\s+", 5); boolean on = !l.contains("state(0)");
      if (q.length >= 5 && q[2].equals(me) && on != quick) { quick = on; Right.screen(top, moved, park, window || quick); }
      continue;
     }
     boolean a = l.contains("top scene updated") || l.contains("Layout Update screen(1)"), b = !a && l.contains("setScrollMode session(Front)");
     boolean d = !a && !b && (l.contains("Local popup dim info: screen(1)") || l.contains("change popup complete: screen(1)")), e = !a && !b && !d && l.contains("Layout onSize screen(1)"), f = !a && !b && !d && !e && l.contains("m_eSimulationState [");
     if (!a && !b && !d && !e && !f) {
      if (top.length() > 0 || !l.contains("checkOverviewWhileStop session(Front) activity(Mainview)")) continue;
      c = true;   // written every few seconds while the map is shown: the line that named the first screen was missed
     } else c = false;
     String[] w = l.split("\\s+", 5);   // 12-27 21:30:00.000 pid tid ...
     if (w.length < 5 || !w[2].equals(me)) continue;
     Matcher m = (a ? TOP : d ? WINDOW : e ? SIZE : f ? DEMO : MOVED).matcher(l);
     if (!c && !m.find()) continue;
     if (d && l.contains("change popup complete")) row(row(l), taken);
     if (d || e) {
      if (d && l.contains("popup(")) Goal.window(GoalChoice.WINDOW.equals(m.group(1)));
      if (e) { split = !"1920".equals(m.group(1)); Right.layout(split); Goal.beside(split); }   // beside another app: the engine darkens its own part only, and we are not in it
      else if ("1".equals(m.group(1))) window = true;
      else if ("0".equals(m.group(1)) || "None".equals(m.group(1))) window = false;   // else another window after the last one: its own line says
      Clock.tell(ui, top, moved, window, park); Voice.screen(top, window); Bar.screen(top, window); Right.screen(top, moved, park, window || quick); Goal.dark(window);
      if (dim == (window && !split)) continue;
      dim = !dim;
     } else if (c) top = "Map_Normal"; else if (a) { top = m.group(1); if (!"Map_Normal".equals(top)) quick = false; } else if (f) { boolean on = !"0".equals(m.group(1)); if (on == demo) continue; demo = Edge.demo = on; } else { moved = "1".equals(m.group(1)); park = l.contains("activity(ParkingDetailView)"); }
     Clock.tell(ui, top, moved, window, park); Right.screen(top, moved, park, window || quick); Bar.screen(top, window); Voice.screen(top, window);
     final boolean dark = dim; final int kind = demo ? NONE : "Map_Normal".equals(top) ? moved ? PIECES : BAR : pieces.contains(top) ? PIECES : NONE;
     Log.d(Entry.TAG, "scene " + top + (moved ? ", map moved" : "") + (dim ? ", dimmed" : "") + (demo ? ", demo" : ""));
     ui.post(new Runnable() { public void run() { if (!closed) seen.scene(kind, dark); } });
    }
   } catch (Exception e) { Log.w(Entry.TAG, "scene", e); }
   finally { row(false, taken); java.lang.Process p = log; log = null; if (p != null) p.destroy(); }
   if (SystemClock.uptimeMillis() - begun > 60000) again = 0;   // it read for a while: no row of failures
   try { Thread.sleep(3000); } catch (InterruptedException e) { return; }
  }
 }
}
