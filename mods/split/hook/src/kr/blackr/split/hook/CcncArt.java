/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;


final class CcncArt {
    private CcncArt(){}
    private static Paint fill(int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);return p;}
    private static Paint line(int color,float width){
        Paint p=fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);return p;
    }
    static void info(Canvas c,float x,float y,int color,int inside){
        c.drawCircle(x,y,21,fill(color));
        Paint p=fill(inside);
        c.drawCircle(x,y-8.5f,2.7f,p);c.drawRect(x-2,y-2,x+2,y+12,p);
    }
    /** Two firs, the one behind only as an outline; 136x157. color: how the air inside is, see CcncShape.tree. */
    static void trees(Canvas c,float x,float y,int color){
        int save=c.save();c.translate(x-68,y-78.5f);
        Paint edge=line(color,10);
        c.drawPath(fir(44,24,33,70,28,38,116),edge);
        c.drawLine(44,118,44,152,line(color,14));
        // The front one keeps a gap to the one behind.
        Path front=fir(88,8,30,66,22,43,126);
        c.drawPath(front,line(CcncShape.CARD,26));c.drawPath(front,line(color,9));c.drawPath(front,fill(color));
        c.drawRect(77.5f,126,98.5f,157,fill(color));
        c.restoreToCount(save);
    }
    /** Two triangles one over the other: top, half width and foot of the upper one, half width at the waist, half width and foot of the lower one. */
    private static Path fir(float x,float top,float upper,float middle,float waist,float lower,float foot){
        Path p=new Path();
        p.moveTo(x,top);p.lineTo(x+upper,middle);p.lineTo(x+waist-6,middle);p.lineTo(x+lower,foot);
        p.lineTo(x-lower,foot);p.lineTo(x-waist+6,middle);p.lineTo(x-upper,middle);p.close();
        return p;
    }
    /** Windscreen with its wiper and three jets of water; 66x66. */
    static void washer(Canvas c,float x,float y){
        int save=c.save();c.translate(x-33,y-33);
        Paint p=line(CcncShape.DOT,4);
        Path glass=new Path();
        glass.moveTo(2,34);glass.quadTo(33,14,64,34);glass.lineTo(52,64);glass.quadTo(33,54,14,64);glass.close();
        c.drawPath(glass,p);
        c.drawLine(34,58,22,34,p);
        for(int i=-1;i<=1;i++)for(int k=0;k<2;k++){float a=k*9f;
            c.drawLine(33+i*(9+a*.55f),14-a,33+i*(9+(a+3)*.55f),14-a-3,p);}
        c.restoreToCount(save);
    }
    /** A car from the side with an arrow that turns back inside it; 100x44. */
    static void recirculation(Canvas c,float x,float y){
        int save=c.save();c.translate(x-50,y-22);
        Paint p=line(CcncShape.DOT,4);
        Path car=new Path();
        car.moveTo(14,36);car.lineTo(6,36);car.quadTo(2,36,2,31);car.lineTo(2,24);car.quadTo(3,18,10,17);car.lineTo(22,15);
        car.lineTo(35,4);car.quadTo(38,2,42,2);car.lineTo(66,2);car.quadTo(71,2,74,5);car.lineTo(84,15);car.lineTo(92,17);
        car.quadTo(98,19,98,25);car.lineTo(98,31);car.quadTo(98,36,93,36);car.lineTo(88,36);
        car.moveTo(32,36);car.lineTo(70,36);
        c.drawPath(car,p);
        c.drawCircle(23,36,7,p);c.drawCircle(79,36,7,p);
        Path turn=new Path();
        turn.moveTo(42,12);turn.lineTo(61,12);turn.cubicTo(70,12,70,26,61,26);turn.lineTo(40,26);
        turn.moveTo(46,20);turn.lineTo(40,26);turn.lineTo(46,32);
        c.drawPath(turn,line(CcncShape.DOT,3.5f));
        c.restoreToCount(save);
    }
    /** In place of the CarPlay sign when it cannot be read. */
    static void phone(Canvas c,float x,float y){
        Paint p=line(CcncShape.TEXT,6);
        c.drawRoundRect(new RectF(x-35,y-63,x+35,y+63),14,14,p);c.drawLine(x-9,y+48,x+9,y+48,p);
    }
    /** Handset in a 24x24 box (Material "call" outline, Apache 2.0). */
    static final Path HANDSET=handset();
    private static Path handset(){
        Path p=new Path();
        p.moveTo(20.01f,15.38f);
        p.cubicTo(18.78f,15.38f,17.59f,15.18f,16.48f,14.82f);
        p.cubicTo(16.13f,14.70f,15.74f,14.79f,15.47f,15.06f);
        p.lineTo(13.90f,17.03f);
        p.cubicTo(11.07f,15.68f,8.42f,13.13f,7.01f,10.20f);
        p.lineTo(8.96f,8.54f);
        p.cubicTo(9.23f,8.26f,9.31f,7.87f,9.20f,7.52f);
        p.cubicTo(8.83f,6.41f,8.64f,5.22f,8.64f,3.99f);
        p.cubicTo(8.64f,3.45f,8.19f,3.00f,7.65f,3.00f);
        p.lineTo(4.19f,3.00f);
        p.cubicTo(3.65f,3.00f,3.00f,3.24f,3.00f,3.99f);
        p.cubicTo(3.00f,13.28f,10.73f,21.00f,20.01f,21.00f);
        p.cubicTo(20.72f,21.00f,21.00f,20.37f,21.00f,19.82f);
        p.lineTo(21.00f,16.37f);
        p.cubicTo(21.00f,15.83f,20.55f,15.38f,20.01f,15.38f);
        p.close();
        return p;
    }
    /** Its hollow side to the upper right. */
    private static void handset(Canvas c,float x,float y,float size,float turn,int color){
        int save=c.save();c.translate(x-size/2,y-size/2);c.scale(size/24f,size/24f);c.rotate(turn,12,12);
        c.drawPath(HANDSET,fill(color));
        c.restoreToCount(save);
    }
    /** The ringing call: a handset and an arrow that comes in; 34x32. */
    static void incoming(Canvas c,float x,float y,int color){
        handset(c,x-3,y+2,33,0,color);
        Paint p=line(color,3);
        c.drawLine(x+3,y-5,x+16,y-5,p);c.drawLine(x+3,y-5,x+8.5f,y-10.5f,p);c.drawLine(x+3,y-5,x+8.5f,y+.5f,p);
    }
    static final int ANSWER=0,HOLD=1,REJECT=2;
    /** What stands before the word on a button of the call. */
    static void button(Canvas c,float x,float y,int which,int color){
        if(which==REJECT){
            handset(c,x,y-1,33,135,color);
            c.drawLine(x-15,y+12,x+15,y+12,line(color,3));return;
        }
        handset(c,x-2,y+1,33,0,color);
        if(which==ANSWER){
            Paint p=line(color,3);
            c.drawArc(new RectF(x-7,y-10,x+9,y+6),-80,72,false,p);
            c.drawArc(new RectF(x-14,y-17,x+16,y+13),-80,72,false,p);
        }else for(int i=0;i<3;i++)c.drawCircle(x+3+i*6,y-7,2.1f,fill(color));
    }
    /** Head and shoulders in a circle. */
    static void person(Canvas c,float x,float y,float radius){
        float s=radius/60f;
        int save=c.save();c.translate(x,y);c.scale(s,s);
        c.drawCircle(0,0,60,fill(CcncShape.PERSON));
        Path round=new Path();round.addCircle(0,0,60,Path.Direction.CW);c.clipPath(round);
        Paint p=fill(CcncShape.PERSON_INK);
        c.drawRoundRect(new RectF(-17,-38,17,7),17,17,p);
        c.drawRoundRect(new RectF(-37,13,37,82),26,26,p);
        c.restoreToCount(save);
    }
    static void check(Canvas c,float left,float top,boolean on){
        Paint p=line(CcncShape.PERSON,2);
        c.drawRect(left+1,top+1,left+41,top+41,p);
        if(!on)return;
        Path tick=new Path();tick.moveTo(left+10,top+22);tick.lineTo(left+18,top+30);tick.lineTo(left+32,top+13);
        c.drawPath(tick,line(0xffffffff,4));
    }
}
