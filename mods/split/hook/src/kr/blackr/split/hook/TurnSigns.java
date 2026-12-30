/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;

/**
 * The sign of a turn box, for the home screen's map card and the page "내비 안내": what HomeTurns.direction gives, the thousands
 * the kind of the sign and the rest its degrees. Where the navigation shows a picture (a tunnel, a toll gate, a bridge road, the
 * way onto or off a motorway, a ferry, a roundabout) these are drawings of our own in the manner of the arrows: the way in the
 * colour given, what stands around it in the ink, thinner. A sign not known here is the arrow straight on: a box is never empty.
 */
final class TurnSigns {
    private TurnSigns(){}
    /** Within a box of side s around x, y. color: of the way; ink: of what stands around it. */
    static void draw(Canvas c,float x,float y,float s,float code,int color,int ink){
        if(code<0)return;
        int sign=(int)(code/1000);float d=code-sign*1000,k=s/50;
        int soft=(ink&0x00ffffff)|0xa6000000;
        int save=c.save();c.translate(x,y);
        try{
            switch(sign*1000){
                case 0:CcncHomeArt.turn(c,0,0,s,d,color);break;
                case (int)HomeTurns.END:c.scale(s/44,s/44);CcncHomeArt.flag(c,0,0,color);break;
                case (int)HomeTurns.RING:ring(c,k,d,color,soft);break;
                case (int)HomeTurns.OVER:over(c,k,d,color,soft);break;
                case (int)HomeTurns.BESIDE:beside(c,k,d,color,soft);break;
                case (int)HomeTurns.TUNNEL:tunnel(c,k,color,soft);break;
                case (int)HomeTurns.TOLL:toll(c,k,color,soft);break;
                case (int)HomeTurns.IN:in(c,k,d,color,soft);break;
                case (int)HomeTurns.OUT:out(c,k,d,color,soft);break;
                case (int)HomeTurns.FERRY:ferry(c,k,color);break;
                default:CcncHomeArt.turn(c,0,0,s,0,color);
            }
        }finally{c.restoreToCount(save);}
    }
    private static Paint pen(int color,float width){Paint p=CcncHomeArt.line(color,width);p.setStrokeCap(Paint.Cap.BUTT);return p;}
    /** The point of an arrow at x, y, showing the way d. */
    private static void head(Canvas c,float x,float y,float d,float k,int color){
        int save=c.save();c.translate(x,y);c.rotate(d);
        Path h=new Path();h.moveTo(0,0);h.lineTo(13*k,14*k);h.lineTo(-13*k,14*k);h.close();c.drawPath(h,CcncHomeArt.fill(color));c.restoreToCount(save);
    }
    /** -1 to the left, 1 to the right, 0 straight on. */
    private static int side(float d){return d>10&&d<170?1:d>190&&d<350?-1:0;}
    /** Round the ring against the clock, as one drives here, and out of it at d. */
    private static void ring(Canvas c,float k,float d,int color,int soft){
        if(d>165&&d<195)d=205;   // back the way it came: beside the way in
        float r=10*k,cy=3*k;
        c.drawCircle(0,cy,r,pen(soft,5*k));
        double a=Math.toRadians(d);float ux=(float)Math.sin(a),uy=-(float)Math.cos(a);
        float sweep=((180-d)%360+360)%360;if(sweep==0)sweep=359;
        Path w=new Path();w.moveTo(0,24*k);w.lineTo(0,cy+r);w.arcTo(new RectF(-r,cy-r,r,cy+r),90,-sweep);w.lineTo(ux*(r+4*k),cy+uy*(r+4*k));
        c.drawPath(w,pen(color,6*k));head(c,ux*(r+13*k),cy+uy*(r+13*k),d,.8f*k,color);
    }
    /** Onto the road on the bridge: the arrow stands on its deck. */
    private static void over(Canvas c,float k,float d,int color,int soft){
        Paint p=pen(soft,4*k);
        c.drawLine(-23*k,13*k,23*k,13*k,p);
        for(int i=-1;i<2;i++)c.drawLine(i*16*k,13*k,i*16*k,24*k,p);
        CcncHomeArt.turn(c,0,-7*k,36*k,d,color);
    }
    /** Along the ground beside the bridge road: the bridge stands on the other side. */
    private static void beside(Canvas c,float k,float d,int color,int soft){
        int s=side(d);if(s==0){over(c,k,d,color,soft);return;}
        Paint p=pen(soft,4*k);
        float l=-s*23*k,r=-s*5*k;
        c.drawLine(l,-19*k,r,-19*k,p);c.drawLine(l+s*3*k,-19*k,l+s*3*k,-9*k,p);c.drawLine(r-s*3*k,-19*k,r-s*3*k,-9*k,p);
        CcncHomeArt.turn(c,s*4*k,2*k,46*k,d,color);
    }
    /** Into the tunnel: its mouth around the way. */
    private static void tunnel(Canvas c,float k,int color,int soft){
        Path m=new Path();m.moveTo(-19*k,24*k);m.lineTo(-19*k,-4*k);m.arcTo(new RectF(-19*k,-23*k,19*k,15*k),180,180);m.lineTo(19*k,24*k);
        c.drawPath(m,pen(soft,5*k));
        c.drawLine(0,24*k,0,-3*k,pen(color,6*k));head(c,0,-13*k,0,.72f*k,color);
    }
    /** Through the toll gate: its roof on two posts. */
    private static void toll(Canvas c,float k,int color,int soft){
        Paint p=CcncHomeArt.fill(soft);
        c.drawRect(-24*k,-23*k,24*k,-15*k,p);c.drawRect(-21*k,-15*k,-17*k,24*k,p);c.drawRect(17*k,-15*k,21*k,24*k,p);
        c.drawLine(0,24*k,0,2*k,pen(color,6*k));head(c,0,-8*k,0,.72f*k,color);
    }
    /** Onto the motorway: the way joins the large road. */
    private static void in(Canvas c,float k,float d,int color,int soft){
        int s=side(d);
        if(s==0){lanes(c,k,soft);CcncHomeArt.turn(c,0,0,46*k,0,color);return;}
        c.drawLine(s*9*k,24*k,s*9*k,0,pen(soft,6*k));
        Path w=new Path();w.moveTo(-s*11*k,24*k);w.lineTo(-s*11*k,14*k);w.cubicTo(-s*11*k,3*k,s*9*k,7*k,s*9*k,-5*k);w.lineTo(s*9*k,-11*k);
        c.drawPath(w,pen(color,6*k));head(c,s*9*k,-23*k,0,.85f*k,color);
    }
    /** Off the motorway: the large road goes on, the way leaves it. */
    private static void out(Canvas c,float k,float d,int color,int soft){
        int s=side(d);
        if(s==0){lanes(c,k,soft);CcncHomeArt.turn(c,0,0,46*k,0,color);return;}
        c.drawLine(-s*8*k,24*k,-s*8*k,-24*k,pen(soft,6*k));
        CcncHomeArt.turn(c,s*4*k,0,50*k,s>0?45:315,color);
    }
    private static void lanes(Canvas c,float k,int soft){Paint p=pen(soft,4*k);c.drawLine(-17*k,24*k,-17*k,-24*k,p);c.drawLine(17*k,24*k,17*k,-24*k,p);}
    private static void ferry(Canvas c,float k,int color){
        Paint p=CcncHomeArt.fill(color);
        Path h=new Path();h.moveTo(-23*k,5*k);h.lineTo(23*k,5*k);h.lineTo(15*k,16*k);h.lineTo(-15*k,16*k);h.close();c.drawPath(h,p);
        c.drawRect(-12*k,-6*k,12*k,2*k,p);c.drawRect(-4*k,-16*k,4*k,-9*k,p);
        Path w=new Path();w.moveTo(-21*k,22*k);w.quadTo(-14*k,18*k,-7*k,22*k);w.quadTo(0,26*k,7*k,22*k);w.quadTo(14*k,18*k,21*k,22*k);
        c.drawPath(w,pen(color,3*k));
    }
}
