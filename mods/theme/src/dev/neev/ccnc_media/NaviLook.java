/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;

/**
 * The stock navigation in its ccNC look (package neevc5g.navi-ccnc). It then has a bar with back, home and menu, a clock and
 * the media at the right end of its own, and other keys stand where the theme pressed the stock ones. So the theme puts
 * nothing on the map: no bar, no arrival line, no map keys, no expand button on the turn box. The package says so with a
 * system property before the navigation starts; it stays the same while the navigation runs, also when the look is
 * switched off meanwhile. Anything else than "1" (never installed, off, an unknown map) is the stock look.
 */
final class NaviLook {
    static final String PROPERTY = "neevc5g.navi.ccnc", CELL = "neevc5g.navi.Cell";
    private NaviLook() {}

    static boolean on() {
        try {
            return "1".equals(Class.forName("android.os.SystemProperties").getMethod("get", String.class, String.class).invoke(null, PROPERTY, ""));
        } catch (Exception | LinkageError unavailable) { return false; }
    }
    /**
     * Asked once a second by the split screen: does a bar stand on the map with the split open? The navigation's own does,
     * whenever the theme's would. At the same time its media part is told how much of its right end the climate bar covers.
     */
    static boolean bar(Activity activity, boolean wanted, boolean mapInFront, boolean splitOpen) {
        try {
            View cell = activity == null ? null : find(activity.getWindow().getDecorView(), 0);
            int covered = CustomSplitBarState.railInset();
            if (cell != null && cell.getPaddingRight() != covered) { cell.setPadding(0, 0, covered, 0); cell.invalidate(); }
        } catch (RuntimeException | LinkageError ignored) {}
        return wanted && mapInFront && splitOpen;
    }
    private static View find(View view, int depth) {
        if (view == null || CELL.equals(view.getClass().getName())) return view;
        if (depth < 6 && view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) view).getChildCount(); i++) {
            View found = find(((ViewGroup) view).getChildAt(i), depth + 1);
            if (found != null) return found;
        }
        return null;
    }
}
