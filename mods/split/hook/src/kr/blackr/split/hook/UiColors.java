/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.drawable.GradientDrawable;





final class UiColors {
    private UiColors(){}
    /** Notices (banners, call banner). */
    static boolean pleos(){return BluetoothConnectionNotice.CORNER==24;}
    /** The split widget and its buttons. */
    static boolean widgetPleos(){return BluetoothConnectionNotice.WIDGET_CORNER==24;}

    private static volatile boolean ccncColours=true;
    static boolean widgetCcnc(){return ccncColours && !widgetPleos();}
    static boolean widgetCcnc(boolean next){boolean changed=next!=ccncColours;ccncColours=next;return changed;}
    /** The corner of the split card. Over the ccNC map ({@code narrow}: 456 wide there) it is the one ccNC's own cards have. */
    static int widgetCorner(boolean narrow){return narrow && widgetCcnc()?CcncShape.CORNER:BluetoothConnectionNotice.WIDGET_CORNER;}




    static volatile int tintLight,tintDark;
    static int tint(boolean light){return pleos()?0:(light?tintLight:tintDark);}
    static int ink(int background){
        int r=(background>>16)&255,g=(background>>8)&255,b=background&255;
        return r*299+g*587+b*114>145000?0xff121619:0xffffffff;
    }
    /** The screen mode chosen in the settings: 1 black, 2 white, 0 follows the car's day and night. */
    static volatile int mode;
    static void mode(String name){mode="black".equals(name)?1:"white".equals(name)?2:0;}
    static boolean light(android.content.res.Resources r){
        return mode!=0?mode==2:(r.getConfiguration().uiMode&android.content.res.Configuration.UI_MODE_NIGHT_MASK)==android.content.res.Configuration.UI_MODE_NIGHT_NO;
    }
    /** A coloured button while it is held: the same colour, darker. Nothing else about it changes. */
    static int held(int color){
        return color&0xff000000|(((color>>16)&255)*3/4)<<16|(((color>>8)&255)*3/4)<<8|(color&255)*3/4;
    }
    /** Screen / widget background. */
    static int background(boolean light,int ccnc){return widgetPleos()?(light?0xffffffff:0xff131417):ccnc;}

    static int card(boolean light){int t=tint(light);if(t!=0)return t;return pleos()?(light?0xfff0f0f3:0xff313236):(light?0xff45545f:0xff34445a);}
    /** Sets card colour, and in Pleos the 1dp edge line. */
    static void card(GradientDrawable d,boolean light){
        d.setColor(card(light));
        if(pleos())d.setStroke(1,edge(light));
    }
    static int edge(boolean light){return light?0xffe4e4e8:0xff444549;}
    static int text(boolean light){int t=tint(light);if(t!=0)return ink(t);return pleos()?(light?0xff141414:0xfff4f5f8):(light?0xfff5f6f4:0xfff1f5f7);}
    static int sub(boolean light){int t=tint(light);if(t!=0)return (ink(t)&0x00ffffff)|0xb8000000;return pleos()?(light?0xff656468:0xff9e9fa4):(light?0xffd5dce0:0xffaebdc6);}
    static int accent(boolean light){int t=tint(light);if(t!=0)return ink(t);return pleos()?0xff35a8ed:(light?0xff8edcf4:0xff80ceef);}
    static int onAccent(boolean light){int t=tint(light);if(t!=0)return t;return pleos()?0xffffffff:0xff10202a;}
    static int timer(boolean light){return (accent(light)&0x00ffffff)|(light?0x99000000:0xb3000000);}
    static int button(boolean light,boolean pressed){
        if(widgetPleos())return light?(pressed?0xffcfd0d2:0xffe4e4e8):(pressed?0xff55575f:0xff44464e);
        return light?(pressed?0xffd5dfdf:0xfff4f3f1):(pressed?0xff414e56:0xff262d34);
    }
    static int buttonText(boolean light){return widgetPleos()?(light?0xff141414:0xfff4f5f8):(light?0xff34474b:0xffe3ebed);}
    static int buttonEdge(boolean light){return widgetPleos()?edge(light):(light?0xff939c9e:0xff69737b);}
    static int glyph(boolean light){int t=tint(light);if(t!=0)return ink(t);return pleos()?text(light):(light?0xff24343a:0xffffffff);}
}
