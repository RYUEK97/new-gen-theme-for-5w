/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;


final class QuickArt {
    private QuickArt(){}
    private static final Paint P=new Paint(Paint.ANTI_ALIAS_FLAG);
    private static final RectF R=new RectF();
    private static Paint fill(int color){P.setStyle(Paint.Style.FILL);P.setColor(color);return P;}
    private static Paint line(int color,float width){
        P.setStyle(Paint.Style.STROKE);P.setStrokeWidth(width);P.setStrokeCap(Paint.Cap.ROUND);P.setStrokeJoin(Paint.Join.ROUND);P.setColor(color);return P;
    }
    static void up(Canvas c,float x,float y,int color){
        Path p=new Path();p.moveTo(x-12.5f,y+6.5f);p.lineTo(x,y-6.5f);p.lineTo(x+12.5f,y+6.5f);
        c.drawPath(p,line(color,3.6f));
    }
    static void gear(Canvas c,float x,float y,int color){
        Path p=new Path();
        for(int i=0;i<16;i++){
            double a=Math.PI/8*i,wide=Math.PI/16*(i%2==0?.74:.98);float r=i%2==0?18.6f:14.1f;
            for(int s=-1;s<=1;s+=2){float px=(float)Math.sin(a+s*wide)*r,py=(float)-Math.cos(a+s*wide)*r;if(i==0&&s<0)p.moveTo(x+px,y+py);else p.lineTo(x+px,y+py);}
        }
        p.close();p.addCircle(x,y,6.6f,Path.Direction.CCW);p.setFillType(Path.FillType.EVEN_ODD);
        c.drawPath(p,fill(color));
    }
    /** A screen with a stroke through it. */
    static void screenOff(Canvas c,float x,float y,int color){
        Path p=new Path();
        p.moveTo(x-22,y-14.5f);p.quadTo(x-22,y-16,x-20.5f,y-16);p.lineTo(x+5.7f,y-16);p.lineTo(x-20.2f,y+16);p.quadTo(x-22,y+16,x-22,y+14.5f);p.close();
        p.moveTo(x+16.9f,y-16);p.lineTo(x+20.5f,y-16);p.quadTo(x+22,y-16,x+22,y-14.5f);p.lineTo(x+22,y+14.5f);p.quadTo(x+22,y+16,x+20.5f,y+16);p.lineTo(x-6.9f,y+16);p.close();
        c.drawPath(p,fill(color));
        c.drawLine(x-17.6f,y+21.4f,x+15.8f,y-20.6f,line(color,3));
    }
    /** A screen with a part at its right. */
    static void split(Canvas c,float x,float y,int color){
        R.set(x-20.2f,y-14.7f,x+20.2f,y+14.7f);c.drawRoundRect(R,1.5f,1.5f,line(color,3.6f));
        c.drawRect(x+3,y-10,x+15.5f,y+10,fill(color));
    }
    /** The moon with two stars. */
    static void sleep(Canvas c,float x,float y,int color){
        Path moon=new Path();
        moon.arcTo(new RectF(x-17.2f,y-19.6f,x+22,y+19.6f),-84.8f,239.9f);moon.arcTo(new RectF(x-22,y-22.2f,x+12,y+11.8f),127.7f,-185);moon.close();
        c.drawPath(moon,fill(color));
        star(c,x-4.3f,y-11.3f,7.4f,color);star(c,x-16.6f,y-1.4f,4.8f,color);
    }
    private static void star(Canvas c,float x,float y,float r,int color){
        Path p=new Path();float k=r*.12f;
        p.moveTo(x,y-r);p.quadTo(x+k,y-k,x+r,y);p.quadTo(x+k,y+k,x,y+r);p.quadTo(x-k,y+k,x-r,y);p.quadTo(x-k,y-k,x,y-r);p.close();
        c.drawPath(p,fill(color));
    }
    /** With rays the car sets the light, with dots the driver. */
    static void sun(Canvas c,float x,float y,int color,boolean rays){
        c.drawCircle(x,y,10,fill(color));
        for(int i=0;i<8;i++){
            double a=Math.PI/4*i;float s=(float)Math.sin(a),k=(float)Math.cos(a);
            if(rays)c.drawLine(x+s*16.5f,y+k*16.5f,x+s*20.5f,y+k*20.5f,line(color,3));
            else c.drawCircle(x+s*18,y+k*18,2,fill(color));
        }
    }
    static void speaker(Canvas c,float x,float y,int color,boolean silent){
        Path p=new Path();p.moveTo(x-18,y-6.5f);p.lineTo(x-10.5f,y-6.5f);p.lineTo(x,y-15.5f);p.lineTo(x,y+15.5f);p.lineTo(x-10.5f,y+6.5f);p.lineTo(x-18,y+6.5f);p.close();
        c.drawPath(p,fill(color));
        if(silent){Paint l=line(color,3);c.drawLine(x+7,y-5.5f,x+18,y+5.5f,l);c.drawLine(x+18,y-5.5f,x+7,y+5.5f,l);return;}
        Paint l=line(color,3);
        R.set(x-8,y-8,x+8,y+8);c.drawArc(R,-48,96,false,l);
        R.set(x-15,y-15,x+15,y+15);c.drawArc(R,-48,96,false,l);
    }
    /** What the guidance says: a speech bubble with an arrow that turns. */
    static void words(Canvas c,float x,float y,int color){
        Path p=new Path();
        p.addRoundRect(new RectF(x-19,y-17,x+19,y+11),6,6,Path.Direction.CW);
        Path tail=new Path();tail.moveTo(x-9,y+10);tail.lineTo(x-9,y+19);tail.lineTo(x+1,y+10);tail.close();
        c.drawPath(p,line(color,3));c.drawPath(tail,fill(color));
        Path way=new Path();way.moveTo(x-7,y+5);way.lineTo(x-7,y-1);way.quadTo(x-7,y-4.5f,x-3.5f,y-4.5f);way.lineTo(x+8,y-4.5f);
        way.moveTo(x+3.5f,y-9);way.lineTo(x+8,y-4.5f);way.lineTo(x+3.5f,y);
        c.drawPath(way,line(color,2.8f));
    }
    static void bell(Canvas c,float x,float y,int color){
        Path p=new Path();p.moveTo(x-15,y+10);
        p.cubicTo(x-11,y+6,x-11.5f,y+1,x-11.5f,y-3);p.cubicTo(x-11.5f,y-11,x-6,y-15.5f,x,y-15.5f);
        p.cubicTo(x+6,y-15.5f,x+11.5f,y-11,x+11.5f,y-3);p.cubicTo(x+11.5f,y+1,x+11,y+6,x+15,y+10);p.close();
        c.drawPath(p,fill(color));c.drawCircle(x,y-16.5f,2.6f,fill(color));
        R.set(x-5,y+7,x+5,y+17);c.drawArc(R,20,140,true,fill(color));
    }
    /** The stroke that says no; it keeps a gap to the picture. */
    static void no(Canvas c,float x,float y,int color,int ground){
        c.drawLine(x-17+3,y+19-1,x+17+3,y-19-1,line(ground,5));
        c.drawLine(x-17,y+19,x+17,y-19,line(color,3));
    }
    static void tick(Canvas c,float x,float y,int color){
        Path p=new Path();p.moveTo(x-9,y);p.lineTo(x-2.5f,y+7);p.lineTo(x+9.5f,y-7);c.drawPath(p,line(color,3.6f));
    }
}
