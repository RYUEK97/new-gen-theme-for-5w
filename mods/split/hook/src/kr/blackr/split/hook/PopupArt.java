/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;

/** What StockPopup draws: the real ccNC popup's box, button and signs, by code (PopupRule has the numbers). */
final class PopupArt {
    private PopupArt(){}

    /** The box with its shadow around it: the view's padding is PopupRule.SHADOW. */
    static final class Box extends Drawable {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF r=new RectF();
        @Override public void draw(Canvas c){
            Rect b=getBounds();int s=PopupRule.SHADOW;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);paint.setColor(0xff000000);
            for(int i=0;i<s;i++){
                paint.setAlpha(PopupRule.SHADE[i]);r.set(b.left+i+.5f,b.top+i+.5f,b.right-i-.5f,b.bottom-i-.5f);
                float round=PopupRule.CORNER+s-i-.5f;c.drawRoundRect(r,round,round,paint);
            }
            paint.setStyle(Paint.Style.FILL);paint.setColor(PopupRule.LINE);
            r.set(b.left+s,b.top+s,b.right-s,b.bottom-s);c.drawRoundRect(r,PopupRule.CORNER,PopupRule.CORNER,paint);
            paint.setColor(PopupRule.GROUND);r.inset(2,2);c.drawRoundRect(r,PopupRule.CORNER-2,PopupRule.CORNER-2,paint);
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }

    /** One colour with round corners, and a line inside its edge when it has one. */
    static final class Pill extends Drawable {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF r=new RectF();
        private final int fill,line;private final float corner;
        Pill(int fill,int line,float corner){this.fill=fill;this.line=line;this.corner=corner;}
        @Override public void draw(Canvas c){
            r.set(getBounds());
            if(fill!=0){paint.setStyle(Paint.Style.FILL);paint.setColor(fill);c.drawRoundRect(r,corner,corner,paint);}
            if(line!=0){paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2);paint.setColor(line);r.inset(1,1);c.drawRoundRect(r,corner-1,corner-1,paint);}
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
    static Drawable button(){
        StateListDrawable d=new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed},new Pill(PopupRule.HELD,0,PopupRule.BUTTON_CORNER));
        d.addState(new int[]{android.R.attr.state_focused},new Pill(PopupRule.BUTTON,PopupRule.FOCUS,PopupRule.BUTTON_CORNER));
        d.addState(new int[0],new Pill(PopupRule.BUTTON,0,PopupRule.BUTTON_CORNER));
        return d;
    }
    /** A row of a list: nothing, held the button's held colour, under the knob the line. */
    static Drawable row(){
        StateListDrawable d=new StateListDrawable();
        d.addState(new int[]{android.R.attr.state_pressed},new Pill(PopupRule.HELD,0,0));
        d.addState(new int[]{android.R.attr.state_focused},new Pill(0,PopupRule.FOCUS,0));
        d.addState(new int[]{android.R.attr.state_selected},new Pill(0,PopupRule.FOCUS,0));
        d.addState(new int[0],new Pill(0,0,0));
        return d;
    }
    static ColorStateList ink(){
        return new ColorStateList(new int[][]{{-android.R.attr.state_enabled},new int[0]},new int[]{PopupRule.off(PopupRule.INK),PopupRule.INK});
    }

    /**
     * pop_ic_info, pop_ic_alert, pop_ic_warning, pop_ic_question: 68 x 68. A disc of 50 in the letters' grey with the mark cut
     * out of it; the warning an orange triangle with its mark cut out.
     */
    static final class Sign extends Drawable {
        private final int kind;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG),cut=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path path=new Path();private final RectF r=new RectF();
        Sign(int kind){this.kind=kind;cut.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_OUT));cut.setColor(0xff000000);}
        @Override public int getIntrinsicWidth(){return PopupRule.SIGN;}
        @Override public int getIntrinsicHeight(){return PopupRule.SIGN;}
        @Override public void draw(Canvas c){
            Rect b=getBounds();float k=Math.min(b.width(),b.height())/(float)PopupRule.SIGN;
            int layer=c.saveLayer(b.left,b.top,b.right,b.bottom,null,Canvas.ALL_SAVE_FLAG);
            c.translate(b.left+(b.width()-PopupRule.SIGN*k)/2,b.top+(b.height()-PopupRule.SIGN*k)/2);c.scale(k,k);
            if(kind==PopupRule.WARN){
                paint.setColor(PopupRule.WARNING);path.rewind();
                path.moveTo(34,12);path.lineTo(59.5f,54);path.quadTo(60,56,58,56);path.lineTo(10,56);path.quadTo(8,56,8.5f,54);path.close();
                c.drawPath(path,paint);
                c.drawRect(32,28,36,43,cut);c.drawRect(32,46,36,50,cut);
            }else{
                paint.setColor(kind==PopupRule.QUESTION?0xffc1c1c1:PopupRule.INK);c.drawCircle(34,34,25,paint);
                if(kind==PopupRule.INFO){c.drawCircle(34,24,3.2f,cut);c.drawRect(32,32,36,48,cut);}
                else if(kind==PopupRule.ALERT){c.drawRect(32,22,36,38,cut);c.drawRect(32,44,36,48,cut);}
                else{
                    cut.setStyle(Paint.Style.STROKE);cut.setStrokeWidth(4.6f);path.rewind();
                    r.set(27.3f,21.3f,40.7f,34.7f);path.arcTo(r,180,215);path.lineTo(34,36.5f);path.lineTo(34,40.5f);
                    c.drawPath(path,cut);cut.setStyle(Paint.Style.FILL);c.drawRect(31.7f,44,36.3f,48.6f,cut);
                }
            }
            c.restoreToCount(layer);
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }
}
