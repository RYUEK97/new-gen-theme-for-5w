/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import java.util.Locale;

/** The 90 points below a page that is shown from the top of the glass (Full): the engine draws 630 lines of such a page and
 * no more. Search: the back tile and the three words, as the real ccNC search has them (GLOBALSEARCH_Main_Form: close button
 * 0,630 160x90, row of three from 180 on; the list's card ends on the page, at 612). Lists: back, home and menu as on the map's bar; the music part (Cell) lies on our ground.
 * Back and menu are Android's keys, as the keys of Android's bar are; home is Android's home. A word is pressed in the engine at the
 * key our screen file has for it on the page's lowest line.
 * Colours are the real ccNC's: ground #070709, tile #85baff 12 % with a lighter edge, signs and words #d1d1d1, pressed 60 %. */
final class Low extends View {
 static final int WIDE = 1920, H = Full.UP, INK = 0xffd1d1d1, GROUND = 0xff070709, TILE = 0x1f85baff, RIM = 0x31b7d6ff, RULE = 0x1fffffff, PRESS = 60, DISABLED = 38;
 private final Activity owner;
 private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG), line = new Paint(Paint.ANTI_ALIAS_FLAG), word = new Paint(Paint.ANTI_ALIAS_FLAG);
 private final Path path = new Path(); private final RectF box = new RectF();
 private final String[] words;
 private final String[] buttons;
 /** The row of the map screens (PLACES), as our screen file's pictures show it over the usual map (bake search/glass.py): ground and upper line by night and by day, the line the music part begins with; the buttons of the real ccNC's bottom row. */
 static final int[] BAR = {0xff19222d, 0xff41505d}, BAR_LINE = {0xff2e353e, 0xff606c76}, CUT = {0xff2a343e, 0xff58646e};
 static final int FIRST = 0xff0f779b, FIRST_LINE = 0xff25718c, OTHER = 0xff2a3a49, BUTTON_INK = 0xfff2f5f8;
 private static volatile Low now; private static volatile boolean night = true;
 private int kind, down = -1, state = Full.BOTH; private boolean dim, covered; private Sign sign;
 /** How long the buttons are not drawn while the first frame of the page has not told what they are; after it, both as the stock usually has them. */
 static final int FIRST_FRAME = 600;
 /** From the engine's frames (Glass, its thread): what the page's stock buttons are. UNKNOWN: they cannot be read. */
 static void keys(final int s) { final Low l = now; if (l != null) l.post(new Runnable() { public void run() { l.state(s); } }); }
 private void state(int s) {
  if (kind != Full.PLACES || dim && s != Full.UNKNOWN) return;   // under one of the engine's windows the marks may be unreadable: what was there stays
  removeCallbacks(usual); if (s == Full.UNKNOWN) s = Full.BOTH;
  if (s != state) { Log.d(Entry.TAG, "buttons below the page: " + Full.of(s, 0) + " " + Full.of(s, 1)); state = s; down = -1; invalidate(); }
 }
 private final Runnable usual = new Runnable() { public void run() { if (kind == Full.PLACES && state == Full.UNKNOWN) { state = Full.BOTH; invalidate(); } } };
 /** From the engine's log (Clock): day or night. */
 static void look(boolean n) { if (n == night) return; night = n; Low l = now; if (l != null) l.postInvalidate(); }

 Low(Activity a) {
  super(a); owner = a;
  Typeface f = Typeface.DEFAULT;
  try { f = Fonts.regular(Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")); } catch (RuntimeException e) { }
  word.setTypeface(f); word.setTextSize(32); word.setTextAlign(Paint.Align.CENTER);
  line.setStyle(Paint.Style.STROKE); line.setStrokeCap(Paint.Cap.BUTT); line.setStrokeJoin(Paint.Join.MITER);
  words = "ko".equals(Locale.getDefault().getLanguage()) ? new String[] {"최근 목적지", "주변 검색", "등록 지점"} : new String[] {"Previous Destinations", "POI Categories", "Saved Places"};
  buttons = "ko".equals(Locale.getDefault().getLanguage()) ? new String[] {"목적지 설정", "경유지 추가"} : new String[] {"Set as Destination", "Add Waypoint"};
  setVisibility(INVISIBLE); now = this;
 }
 static FrameLayout.LayoutParams place() { return new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, H, Gravity.LEFT | Gravity.BOTTOM); }
 /** The sign of the search box lies on the page as long as the search is shown from the top of the glass with nothing over it. */
 void sign(Sign s) { sign = s; }
 void show(int k) {
  if (k == kind) return;
  Motion.page(k); boolean was = kind == Full.PLACES; kind = k; down = -1; removeCallbacks(usual);
  if (k == Full.PLACES) { if (Motion.keys(true)) { state = Full.UNKNOWN; postDelayed(usual, FIRST_FRAME); } else state = Full.BOTH; }
  else if (was) Motion.keys(false);
  look();
 }
 /** Another program's screen is in front of ours and lets ours be seen (the stock voice window, which fills the right third and
  * draws its own top): our row would stand under it as if it were part of that screen, so it is not shown until ours is in front again, and the page stands where the stock has it (not lifted) meanwhile. */
 void cover(boolean yes) { if (yes != covered) { covered = yes; down = -1; look(); Right.lift(kind != Full.NONE && !covered ? Full.UP : 0); } }
 boolean covered() { return covered; }
 private void look() {
  boolean show = kind != Full.NONE && !covered;
  if (show != (getVisibility() == VISIBLE)) { setVisibility(show ? VISIBLE : INVISIBLE); if (getParent() != null) getParent().requestTransparentRegion(this); }
  if (sign != null) sign.show(kind == Full.SEARCH && !covered && !dim);
  invalidate();
 }
 void dim(boolean yes) { if (yes != dim) { dim = yes; down = -1; look(); if (!yes && kind == Full.PLACES) Motion.keys(true); } }   // after the window: told anew

 @Override protected void onDraw(Canvas c) {
  if (kind == Full.PLACES) { places(c); if (dim) c.drawColor(Cell.DARK); return; }
  c.drawColor(GROUND);
  if (kind == Full.SEARCH) {
   tile(c, 0, 160, false); back(c, 80, 45, down == 0);
   for (int i = 0; i < 3; i++) {
    float x = Full.WORD + Full.WORDS * i;
    word.setColor(INK); if (down == 10 + i) word.setAlpha(255 * PRESS / 100);
    c.drawText(words[i], x + Full.WORDS / 2f, 45 - (word.ascent() + word.descent()) / 2, word);
    if (i > 0) { fill.setColor(RULE); c.drawRect(x - 1, 32, x + 1, 58, fill); }
   }
  } else if (kind == Full.LIST) {
   tile(c, 0, 4 + 3 * 154, false); back(c, 4 + 79, 45, down == 0); home(c, 4 + 154 + 77, 45, down == 1); menu(c, 4 + 308 + 77, 45, down == 2);
  }
  if (kind == Full.LIST) tile(c, getWidth() - Cell.W, getWidth(), true);   // under the music part
  if (dim) c.drawColor(Cell.DARK);
 }
 /** The row as on the map screens, and the two buttons in the middle of the room between the keys and the music part. */
 private void places(Canvas c) {
  int n = night ? 0 : 1, w = getWidth();
  c.drawColor(BAR[n]); fill.setColor(BAR_LINE[n]); c.drawRect(0, 0, w, 1, fill); fill.setAlpha(128); c.drawRect(0, 1, w, 2, fill);
  fill.setColor(CUT[n]); c.drawRect(w - Cell.W, 2, w - Cell.W + 1, H, fill);
  back(c, 4 + 79, 45, down == 0); home(c, 4 + 154 + 77, 45, down == 1); menu(c, 4 + 308 + 77, 45, down == 2);
  word.setTextSize(30);
  for (int i = 0; i < 2; i++) {
   float x = Full.left(state, i); if (x < 0) continue;
   int a = Full.of(state, i) == Full.OFF ? 255 * DISABLED / 100 : down == 20 + i ? 255 * PRESS / 100 : 255;
   box.set(x, 0, x + Full.BTN, Full.BTN_H); fill.setColor(i == 0 ? FIRST : OTHER); fill.setAlpha(a); c.drawRoundRect(box, 10, 10, fill);
   word.setColor(BUTTON_INK); word.setAlpha(a); c.drawText(buttons[i], x + Full.BTN / 2f, Full.BTN_H / 2f - (word.ascent() + word.descent()) / 2, word);
  }
  word.setTextSize(32);
 }
 /** A tile of the bar: one upper corner round, a lighter line along the top (co_bg_gnb_menu). */
 private void tile(Canvas c, float x0, float x1, boolean leftRound) {
  float r = 16; path.rewind(); box.set(x0, 0, x1, H);
  path.addRoundRect(box, leftRound ? new float[] {r, r, 0, 0, 0, 0, 0, 0} : new float[] {0, 0, r, r, 0, 0, 0, 0}, Path.Direction.CW);
  fill.setColor(TILE); c.drawPath(path, fill);
  c.save(); c.clipPath(path); line.setColor(RIM); line.setStrokeWidth(4); c.drawPath(path, line); c.restore();   // half of the line's width is inside: 2
 }
 private void ink(boolean pressed, float w) { line.setColor(INK); if (pressed) line.setAlpha(255 * PRESS / 100); line.setStrokeWidth(w); line.setStrokeMiter(6); }
 /** The real back sign (co_btn_back, 80 x 80): from 46.5,26.75 over 28.75,40 to 46.5,53.25, 3.5 thick, cut ends, a pointed tip (fitted to the real picture). */
 private void back(Canvas c, float cx, float cy, boolean pressed) {
  ink(pressed, 3.5f); float x = cx - 40, y = cy - 40;
  path.rewind(); path.moveTo(x + 46.5f, y + 26.75f); path.lineTo(x + 28.75f, y + 40); path.lineTo(x + 46.5f, y + 53.25f); c.drawPath(path, line);
 }
 private void home(Canvas c, float cx, float cy, boolean pressed) {
  ink(pressed, 3); path.rewind(); path.moveTo(cx - 13.5f, cy - 1.8f); path.lineTo(cx, cy - 12.2f); path.lineTo(cx + 13.5f, cy - 1.8f); path.lineTo(cx + 13.5f, cy + 12.5f); path.lineTo(cx - 13.5f, cy + 12.5f); path.close(); c.drawPath(path, line);
 }
 private void menu(Canvas c, float cx, float cy, boolean pressed) {
  fill.setColor(INK); if (pressed) fill.setAlpha(255 * PRESS / 100);
  for (int i = -1; i <= 1; i++) c.drawRect(cx - 15, cy + 11 * i - 2, cx + 15, cy + 11 * i + 1, fill);
 }

 private int at(MotionEvent e) { return Full.key(kind, e.getX(), e.getY(), state); }
 @Override public boolean onTouchEvent(MotionEvent e) {
  switch (e.getActionMasked()) {
   case MotionEvent.ACTION_DOWN: if (dim) { give(e.getX(), MotionEvent.ACTION_DOWN, true); return true; } down = at(e); invalidate(); return true;
   case MotionEvent.ACTION_MOVE: if (down >= 0 && at(e) != down) { down = -1; invalidate(); } return true;
   case MotionEvent.ACTION_CANCEL: down = -1; invalidate(); return true;
   case MotionEvent.ACTION_UP:
    if (dim) { give(e.getX(), MotionEvent.ACTION_UP, true); return true; }
    int k = down; down = -1; invalidate();
    if (k >= 0 && at(e) == k) press(k);
  }
  return true;
 }
 private void press(int key) {
  final int x = Full.press(key); Log.d(Entry.TAG, "below the page: key " + key);
  try {
   if (key == 0) key(KeyEvent.KEYCODE_BACK);          // as the key of Android's bar: the navigation tells its engine
   else if (key == 1) owner.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
   else if (key == 2) key(KeyEvent.KEYCODE_MENU);
  } catch (RuntimeException e) { Log.w(Entry.TAG, "key below the page", e); }
  if (x < 0) return;
  give(x, MotionEvent.ACTION_DOWN, false);
  postDelayed(new Runnable() { public void run() { give(x, MotionEvent.ACTION_UP, false); } }, 60);
 }
 private void key(int code) {
  long t = SystemClock.uptimeMillis();
  owner.dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0)); owner.dispatchKeyEvent(new KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0));
 }
 /** To the engine, on the page's lowest line. beside: a window of the engine is open, a press beside it closes it as on the page. */
 private void give(float x, int action, boolean beside) {
  long t = SystemClock.uptimeMillis(); MotionEvent e = MotionEvent.obtain(t, t, action, x, beside ? Full.UP + Full.PAGE - 1 : Full.KEYS, 0);
  try { owner.onTouchEvent(e); } finally { e.recycle(); }
 }
}
