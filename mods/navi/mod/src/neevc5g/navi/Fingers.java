/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package neevc5g.navi;

import android.content.Context;
import android.view.MotionEvent;
import android.view.View;

/** Over the engine's picture and the row below it, under the sign: sees that a finger comes down and leaves it to whatever is there (a key keeps its own work). Nothing is drawn. */
final class Fingers extends View {
 private Listen to;
 Fingers(Context c) { super(c); setWillNotDraw(true); }
 void to(Listen l) { to = l; }
 @Override public boolean onTouchEvent(MotionEvent e) { if (e.getActionMasked() == MotionEvent.ACTION_DOWN) Fold.touched(e.getX(), e.getY()); if (e.getActionMasked() == MotionEvent.ACTION_DOWN && to != null && !to.empty(e.getRawX(), e.getRawY())) to.touched(); return false; }
}
