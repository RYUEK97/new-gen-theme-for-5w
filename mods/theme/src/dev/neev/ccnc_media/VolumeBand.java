/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import java.lang.ref.WeakReference;






final class VolumeBand {
    static final int WIDTH = 896, HEIGHT = 90, CORNER = 16, SPEAKER = 41, BAR = 400;
    /** VolumePanelHook's own window on a 1920 screen, and its fade; the band is simply there until the fade's end. */
    static final int OLD_WIDTH = 882, FADE = 350;
    static final long STAY = 3000;
    static final int GROUND = 0xff263140, LINE = 0xff37414f, INK = 0xffd1d1d1, BLUE = 0xff1ab7ed, EMPTY = 0xff2e3b48, SLASH = 0xffb62a26;
    /** What a panel's tag says: the band is up, or it was touched and is on its way out. No tag: another style. */
    static final Object BAND = new Object(), CLOSED = new Object();
    private static WeakReference<VolumePanelHook.Panel> last;

    static void add(WindowManager windows, View panel, ViewGroup.LayoutParams window) { windows.addView(panel, form(panel, window)); }
    static void update(WindowManager windows, View panel, ViewGroup.LayoutParams window) { windows.updateViewLayout(panel, form(panel, window)); }
    /** With the stock's window wanted, this ends in VolumePanelHook's own way out of a window that cannot be shown: it takes ours away and gives the stock's back. */
    private static ViewGroup.LayoutParams form(View panel, ViewGroup.LayoutParams window) {
        if (UiStyle.volumeStock(panel.getContext())) { panel.setTag(null); last = null; throw new IllegalStateException("stock volume window wanted"); }
        boolean band = UiStyle.noticeStock(panel.getContext());
        panel.setTag(band ? BAND : null);
        last = band ? new WeakReference<VolumePanelHook.Panel>((VolumePanelHook.Panel) panel) : null;
        if (band) {
            WindowManager.LayoutParams p = (WindowManager.LayoutParams) window;
            p.height = Math.round(p.width * (float) HEIGHT / OLD_WIDTH);
            p.width = Math.round(p.width * (float) WIDTH / OLD_WIDTH);
            p.flags &= ~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        }
        return window;
    }
    /** How long it stays; and what a touch does. */
    static boolean later(final Handler handler, final Runnable leave, long ms) {
        final VolumePanelHook.Panel panel = last == null ? null : last.get();
        if (panel == null || panel.getTag() != BAND) return handler.postDelayed(leave, ms);
        panel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (panel.getTag() != BAND) return;
                panel.setTag(CLOSED); panel.invalidate();
                handler.removeCallbacks(leave); leave.run();
            }
        });
        return handler.postDelayed(leave, STAY - FADE);
    }
    /** true: drawn here (or closed by a touch, nothing to draw). */
    static boolean draw(VolumePanelHook.Panel panel, Canvas canvas) {
        Object state = panel.getTag();
        if (state != BAND && state != CLOSED) return false;
        if (state == BAND) {
            canvas.save();
            canvas.scale(panel.getWidth() / (float) WIDTH, panel.getHeight() / (float) HEIGHT);
            paint(canvas, panel.paint, panel.label, panel.value, panel.min, panel.max, panel.muted, UiStyle.rounded(panel.getContext()));
            canvas.restore();
        }
        return true;
    }

    /** Left edges of name, speaker, number and bar: the whole row stands in the middle. */
    static float[] row(float name) {
        float left = WIDTH / 2f + 1 - (name + 542) / 2;
        return new float[] { left, left + name + 32, left + name + 85, left + name + 142 };
    }
    static final float WIDEST = WIDTH - 2 * 24 - 542;
    static float ratio(int value, int min, int max) { return max > min ? Math.max(0f, Math.min(1f, (value - min) / (float) (max - min))) : 0f; }

    static void paint(Canvas c, Paint p, String name, int value, int min, int max, boolean muted, boolean rounded) {
        final float middle = 45;
        p.setStyle(Paint.Style.FILL);
        // The line runs along the upper edge and the sides; the lower edge is the screen's.
        int corner = rounded ? CORNER : 0;
        p.setColor(LINE); c.drawRoundRect(new RectF(0, 0, WIDTH, HEIGHT + CORNER), corner, corner, p);
        p.setColor(GROUND); c.drawRoundRect(new RectF(2, 2, WIDTH - 2, HEIGHT + CORNER), Math.max(0, corner - 2), Math.max(0, corner - 2), p);
        p.setTextAlign(Paint.Align.LEFT); p.setTypeface(Face.of(false, Typeface.create("devicedefault", Typeface.NORMAL))); p.setTextSize(32);
        float wide = p.measureText(name);
        if (wide > WIDEST) { p.setTextSize(32 * WIDEST / wide); wide = p.measureText(name); }
        float[] at = row(wide);
        p.setColor(INK); c.drawText(name, at[0], middle - (p.ascent() + p.descent()) / 2, p);
        speaker(c, p, at[1], middle, muted);
        p.setStyle(Paint.Style.FILL); p.setColor(BLUE); p.setTypeface(Face.of(true, Typeface.create("devicedefault", Typeface.BOLD))); p.setTextSize(32);
        c.drawText(String.valueOf(value), at[2], middle - (p.ascent() + p.descent()) / 2, p);
        p.setColor(EMPTY); c.drawRect(at[3], middle - 2, at[3] + BAR, middle + 2, p);
        float full = BAR * ratio(value, min, max);
        if (full > 0) { p.setColor(BLUE); c.drawRect(at[3], middle - 2, at[3] + full, middle + 2, p); }
    }
    /** 41 x 32: the box and its cone, and two waves or the red line of "mute". */
    private static void speaker(Canvas c, Paint p, float x, float y, boolean muted) {
        Path box = new Path();
        box.moveTo(x, y - 9); box.lineTo(x + 9, y - 9); box.lineTo(x + 23, y - 16); box.lineTo(x + 23, y + 16); box.lineTo(x + 9, y + 9); box.lineTo(x, y + 9); box.close();
        p.setStyle(Paint.Style.FILL); p.setColor(INK); c.drawPath(box, p);
        p.setStyle(Paint.Style.STROKE); p.setStrokeCap(Paint.Cap.ROUND);
        if (muted) {
            p.setStrokeWidth(9); p.setColor(GROUND); c.drawLine(x - 1, y + 16, x + 32, y - 17, p);
            p.setStrokeWidth(3); p.setColor(SLASH); c.drawLine(x - 1, y + 16, x + 32, y - 17, p);
        } else {
            p.setStrokeWidth(3);
            for (int r = 8; r <= 16; r += 8) c.drawArc(new RectF(x + 23.5f - r, y - r, x + 23.5f + r, y + r), -45, 90, false, p);
        }
        p.setStrokeWidth(0);
    }





    static final class Face {
        static String dir = "/data/ngcore/mods/new-gen-theme-for-5w/fonts/", stockMark = "/data/data/kr.blackr.customsplit/files/font-stock";
        private static final String[] FILES = { "AstaSans-Regular.ttf", "AstaSans-SemiBold.ttf" };
        private static final Typeface[] faces = new Typeface[2];
        private static final long[] tried = new long[2];
        private static boolean on = true; private static long asked;
        static synchronized Typeface of(boolean strong, Typeface stock) {
            try {
                long now = System.nanoTime() / 1000000L; if (now == 0) now = 1;
                if (asked == 0 || now - asked > 2000) { asked = now; on = !new java.io.File(stockMark).exists(); }
                if (!on) return stock;
                int i = strong ? 1 : 0;
                if (faces[i] == null) {
                    if (tried[i] != 0 && now - tried[i] < 5000) return stock;
                    tried[i] = now;
                    java.io.File f = new java.io.File(dir + FILES[i]);
                    if (f.isFile() && f.length() > 100000) faces[i] = Typeface.createFromFile(f.getPath());
                }
                return faces[i] != null ? faces[i] : stock;
            } catch (RuntimeException unreadable) { return stock; } catch (LinkageError unreadable) { return stock; }
        }
        private Face() {}
    }
    private VolumeBand() {}
}
