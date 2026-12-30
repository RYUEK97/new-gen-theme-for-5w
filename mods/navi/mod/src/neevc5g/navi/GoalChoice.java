/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;

/** The engine's window on the way (a press on the middle cell) gets a row beside it, above its upper edge, in the same look: what the
 * cell shows (GoalMode), and with the pairs in turn how many seconds each stays. There as long as that window is. */
final class GoalChoice extends View {
 static final String WINDOW = "Popup_Route_DestinationInformation";
 static final int WIDE = 1194, HIGH = 92, LEFT = 361;
 private static final int PAD = 8, GAP = 8, GROUND = 0xff141921, RIM = 0xff2e3c49, KEY = 0xff262e37, WORD = 0xffeef1f3, ON = 0xff4cc0f0;
 private final Goal goal; private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG); private final TextPaint text = new TextPaint(Paint.ANTI_ALIAS_FLAG); private final RectF box = new RectF(); private int down = -1;

 GoalChoice(Context c, Goal goal) {
  super(c); this.goal = goal; Typeface f = Typeface.DEFAULT; try { f = Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"); } catch (RuntimeException e) { }
  text.setTypeface(Fonts.regular(f)); text.setTextSize(31); text.setTextAlign(Paint.Align.CENTER); setVisibility(INVISIBLE);
 }
 static FrameLayout.LayoutParams place() { FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(WIDE, HIGH, Gravity.LEFT | Gravity.TOP); p.leftMargin = LEFT; return p; }
 /** The upper edge of the engine's window is at y, its middle at x. */
 void show(boolean yes, int x, int y) {
  float l = x - WIDE / 2 - LEFT, t = y - 10 - HIGH; if (l != getTranslationX() || t != getTranslationY()) { setTranslationX(l); setTranslationY(t); down = -1; }
  if (yes == (getVisibility() == VISIBLE)) return;   // new values of the way come all the time: a finger that is down stays
  down = -1; invalidate();
  setVisibility(yes ? VISIBLE : INVISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this);
 }
 private static final int LESS = 3, SECONDS = 4, MORE = 5;
 /** The three choices, and the seconds between - and + behind them. */
 private static final int[] KEYS = {250, 416, 190, 94, 94, 94};
 private static float key(int i) { float x = PAD; for (int k = 0; k < i; k++) x += KEYS[k] + GAP; return x; }
 private boolean dead(int i) { GoalMode m = goal.mode(); return i >= LESS && !m.turns() || i == LESS && m.time() <= GoalMode.SHORT || i == MORE && m.time() >= GoalMode.LONG; }
 private int at(MotionEvent e) {
  for (int i = 0; i < KEYS.length && e.getY() >= 0 && e.getY() < HIGH; i++) if (e.getX() >= key(i) && e.getX() < key(i + 1)) return i;
  return -1;
 }
 @Override protected void onDraw(Canvas c) {
  fill.setStyle(Paint.Style.FILL); fill.setColor(GROUND); box.set(1, 1, WIDE - 1, HIGH - 1); c.drawRoundRect(box, 14, 14, fill);
  fill.setStyle(Paint.Style.STROKE); fill.setStrokeWidth(2); fill.setColor(RIM); c.drawRoundRect(box, 14, 14, fill);
  fill.setStyle(Paint.Style.FILL); fill.setColor(KEY); int now = goal.mode().get();
  for (int i = 0; i < KEYS.length; i++) {
   box.set(key(i), PAD, key(i + 1) - GAP, HIGH - PAD); if (i != SECONDS) c.drawRoundRect(box, 6, 6, fill);
   text.setColor(i < LESS && GoalMode.MODES[i] == now ? ON : WORD); text.setAlpha(dead(i) ? 77 : i == down && i != SECONDS ? 153 : 255); c.drawText(i < LESS ? GoalMode.NAMES[i] : i == LESS ? "\u2212" : i == MORE ? "+" : goal.mode().time() + "\ucd08", box.centerX(), HIGH / 2f + 12, text);
  }
 }
 @Override public boolean onTouchEvent(MotionEvent e) {
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN: down = at(e); invalidate(); break;
   case MotionEvent.ACTION_MOVE: if (down >= 0 && at(e) != down) { down = -1; invalidate(); } break;
   case MotionEvent.ACTION_CANCEL: down = -1; invalidate(); break;
   case MotionEvent.ACTION_UP: int k = down; down = -1; if (k >= 0 && at(e) == k) { if (k < LESS) goal.choose(GoalMode.MODES[k]); else if (!dead(k)) goal.time(goal.mode().time() + k - SECONDS); } invalidate();
  }
  return true;   // no finger goes through to the map: it would close the window
 }
}
