/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;






final class PopupRule {
    /** The box, its line of 2, the letters and signs. */
    static final int GROUND=0xff1c242f,LINE=0xff2e353f,INK=0xffd1d1d1;
    /** A button: #788CA1 at 20 %, held at 12 %, under the knob a line of 2 in #1AB7ED. */
    static final int BUTTON=0x33788ca1,HELD=0x1f788ca1,FOCUS=0xff1ab7ed;
    /** The line between the rows of a list, and the triangle of a warning. */
    static final int ROW_LINE=0x1fffffff,WARNING=0xffff8d1d;
    /** What cannot be pressed: 30 %. */
    static final int OFF=0x4d;
    /** The box's widths; the window is wider by the shadow on both sides. */
    static final int MIN=678,MID=896,MAX=1208,SHADOW=7,CORNER=15,BUTTON_CORNER=10;
    /** The shadow from the outside in: black at these parts of 255. */
    static final int[] SHADE={3,8,17,28,42,59,79};
    /** Letters 32 in lines of 48; 42 beside them; above them 18 under a sign and 36 without one; below 21 over buttons, 42 without. */
    static final int LETTERS=32,ROW=48,BESIDE=42,UNDER_SIGN=18,NO_SIGN=36,OVER_BUTTONS=21,NO_BUTTONS=42;
    /** The buttons: 74 high in a band of 111, 28 from the sides and the bottom, 16 between two. */
    static final int BUTTON_HIGH=74,BUTTON_BAND=111,BUTTON_EDGE=28,BUTTON_GAP=16;
    /** The sign: 68, its top 28 below the box's. */
    static final int SIGN=68,SIGN_TOP=28;
    static final int INFO=0,ALERT=1,WARN=2,QUESTION=3;
    private PopupRule(){}

    /**
     * The stock's popup has three widths as well (678, 972, 1260: alert_dialog_width_min/mid/max), chosen by the program that
     * shows it: the real one's width of the same step. Any other width is the program's own and stays.
     */
    static int window(int stock){
        int box=stock==678?MIN:stock==972?MID:stock==1260?MAX:0;
        return box==0?stock:box+2*SHADOW;
    }
    /** Colour of letters with the stock's part of opacity for what is off. */
    static int off(int colour){return colour&0xffffff|OFF<<24;}
}
