/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.climate;

import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import java.util.ArrayList;
import java.util.List;










public final class ClimateGlyphs {
    private ClimateGlyphs(){}

    public static final int INK=0xffd1d1d1,ICON=0xffcecece,HEAT=0xffff8d1d,COOL=0xff48c5f1,SYNC=0xff48c5f1,UP=0xffe03a00,DOWN=0xff159dcc;
    /** A mark that is not lit, on a window and on the black bar; the ground of a button, at rest and pressed. */
    public static final int UNLIT=0x33ffffff,UNLIT_BAR=0xff46494d,PLATE=0x33788ca1,PLATE_PRESSED=0x1f788ca1;
    /** How much is left of a picture that cannot be used, and of one under the finger. */
    public static final float OFF=.3f,PRESSED=.6f;
    /** What a seat button is. */
    public static final int SEAT=0,SEAT_HEAT=1,SEAT_VENT=2;

    public static final int FACE=1,FACE_FEET=2,FEET=3,FEET_GLASS=4,GLASS=10;

    public static int faint(int color,float share){return Math.round((color>>>24)*share)<<24|color&0xffffff;}

    /** One picture at its place, in one colour. */
    public static final class Glyph {
        private static final class Part {
            final Path path;final float width;final boolean round;
            Part(Path path,float width,boolean round){this.path=path;this.width=width;this.round=round;}
        }
        private final List<Part> parts=new ArrayList<Part>();
        /** What it covers: left, top, right, bottom. */
        public final float[] box={1e6f,1e6f,-1e6f,-1e6f};
        private Glyph(){}
        public void draw(Canvas c,Paint p,int color){
            int alpha=color>>>24;if(alpha==0)return;
            // The parts lie over each other: a faint picture is drawn whole first.
            int whole=alpha<255&&parts.size()>1?c.saveLayerAlpha(new RectF(box[0]-1,box[1]-1,box[2]+1,box[3]+1),alpha,Canvas.ALL_SAVE_FLAG):-1;
            p.setShader(null);p.setColor(whole<0?color:color|0xff000000);
            for(Part part:parts)stroke(c,p,part.path,part.width,part.round);
            p.setStyle(Paint.Style.FILL);
            if(whole>=0)c.restoreToCount(whole);
        }
    }
    private static void stroke(Canvas c,Paint p,Path path,float width,boolean round){
        if(width==0)p.setStyle(Paint.Style.FILL);
        else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(round?Paint.Cap.ROUND:Paint.Cap.BUTT);p.setStrokeJoin(round?Paint.Join.ROUND:Paint.Join.MITER);}
        c.drawPath(path,p);
    }

    /** Puts points of a drawing's own field at their place on the screen. x'=a*x+c*y+e, y'=b*x+d*y+f. */
    private static final class Pen {
        final Glyph to;final float size;private final float a,b,c,d,e,f;Path path;
        /** The furthest points of the path at hand, handles included. */
        private final float[] far={1e6f,1e6f,-1e6f,-1e6f};
        Pen(float x,float y,float scale,boolean mirrored){this(new Glyph(),scale,mirrored?-scale:scale,0,0,scale,x,y);}
        private Pen(Glyph to,float size,float a,float b,float c,float d,float e,float f){this.to=to;this.size=size;this.a=a;this.b=b;this.c=c;this.d=d;this.e=e;this.f=f;}
        /** A field inside this one: moved, then scaled, then turned (radians). */
        Pen in(float x,float y,float sx,float sy,double turn){
            float cos=(float)Math.cos(turn),sin=(float)Math.sin(turn);
            float p=sx*cos,q=sy*sin,r=-sx*sin,s=sy*cos;
            return new Pen(to,size,a*p+c*q,b*p+d*q,a*r+c*s,b*r+d*s,x(x,y),y(x,y));
        }
        float x(float x,float y){return a*x+c*y+e;}
        float y(float x,float y){return b*x+d*y+f;}
        private float px(float x,float y){float v=x(x,y);far[0]=Math.min(far[0],v);far[2]=Math.max(far[2],v);return v;}
        private float py(float x,float y){float v=y(x,y);far[1]=Math.min(far[1],v);far[3]=Math.max(far[3],v);return v;}
        Pen move(double x,double y){if(path==null)path=new Path();float u=(float)x,v=(float)y;path.moveTo(px(u,v),py(u,v));return this;}
        Pen line(double x,double y){float u=(float)x,v=(float)y;path.lineTo(px(u,v),py(u,v));return this;}
        /** Handle first, then the end. */
        Pen quad(double hx,double hy,double x,double y){float g=(float)hx,h=(float)hy,u=(float)x,v=(float)y;path.quadTo(px(g,h),py(g,h),px(u,v),py(u,v));return this;}
        Pen curve(double gx,double gy,double hx,double hy,double x,double y){
            float i=(float)gx,j=(float)gy,g=(float)hx,h=(float)hy,u=(float)x,v=(float)y;
            path.cubicTo(px(i,j),py(i,j),px(g,h),py(g,h),px(u,v),py(u,v));return this;
        }
        /** Part of a circle, angles in radians, clockwise on the screen; begins a new line. */
        Pen arc(double x,double y,double r,double from,double sweep){
            int n=(int)Math.ceil(Math.abs(sweep)/(Math.PI/2)-1e-9);double step=sweep/n,k=4/3.*Math.tan(step/4)*r;
            move(x+r*Math.cos(from),y+r*Math.sin(from));
            for(int i=0;i<n;i++){
                double s=from+i*step,t=s+step;
                curve(x+r*Math.cos(s)-k*Math.sin(s),y+r*Math.sin(s)+k*Math.cos(s),x+r*Math.cos(t)+k*Math.sin(t),y+r*Math.sin(t)-k*Math.cos(t),x+r*Math.cos(t),y+r*Math.sin(t));
            }
            return this;
        }
        Pen close(){path.close();return this;}
        void fill(){end(0,false);}
        void butt(double width){end((float)width*size,false);}
        void round(double width){end((float)width*size,true);}
        private void end(float width,boolean round){
            to.parts.add(new Glyph.Part(path,width,round));path=null;
            for(int i=0;i<2;i++){to.box[i]=Math.min(to.box[i],far[i]-width/2);to.box[i+2]=Math.max(to.box[i+2],far[i+2]+width/2);far[i]=1e6f;far[i+2]=-1e6f;}
        }
    }

    // ---- symbols
    /** A wavy arrow from (x,low) up to its point at (x,top). */
    private static void wave(Pen p,double x,double top,double low,double width,double head,int lean){
        double h=low-top,m=top+head*1.15;
        p.move(x-lean*1.5,low).curve(x-lean*4.2,low-h*.36,x+lean*2.,m+h*.26,x,m-.5).butt(width);
        p.move(x,top).line(x+head*.52,m).line(x-head*.52,m).close().fill();
    }
    /** Four blades; the field is the unit circle. */
    private static void blades(Pen p){
        for(int i=0;i<4;i++)p.in(0,0,1,1,i*Math.PI/2).move(-.08,0).curve(.24,-.20,.17,-.50,.05,-.80).curve(.02,-.93,.09,-.98,.22,-.98)
                .curve(.60,-.98,.86,-.80,.85,-.47).curve(.83,-.14,.46,-.05,0,.08).close().fill();
        p.arc(0,0,.17,0,2*Math.PI).close().fill();
    }
    /**
     * A seat in a field of 120x85 whose upper left corner is at (x,y); its middle is at (61,50). right: the seat on the other
     * side, mirrored and 2 to the right as on the real buttons. line: 2.9 on a button, 3 on the bar.
     */
    public static Glyph seat(int what,float x,float y,float scale,boolean right,float line){
        Pen p=new Pen(right?x+122*scale:x,y,scale,right);
        p.move(81.6,38.6).line(76.6,38.6).quad(74.3,38.7,73.4,40.8).line(61.4,64.2).line(42.6,61.8).quad(39.0,61.5,38.8,65.2)
                .line(38.8,72.0).quad(38.8,74.6,41.4,74.6).line(70.4,74.6).quad(72.5,74.6,72.9,72.6).close().round(line);
        p.move(81.6,38.6).line(83.6,28.6).quad(84.0,26.4,81.8,26.4).line(78.6,26.4).quad(76.7,26.4,76.0,28.3).line(74.3,32.6).quad(73.6,34.9,76.0,34.8).line(82.2,34.8).round(line);
        if(what==SEAT_HEAT)for(int i=0;i<3;i++)wave(p,44.4+i*6.55,36.0,57.0,2.2,5.6,1);
        if(what==SEAT_VENT)blades(p.in(50,47.4f,11.7f,11.7f,.03));
        return p.to;
    }
    /** The steering wheel with its heat, in the same field; its middle is at (61.4,50). */
    public static Glyph wheel(float x,float y,float scale){
        Pen p=new Pen(x,y,scale,false);double u=60.4,v=55.0,r=18.2;
        p.arc(u,v,r,-.22,2*Math.PI-1.44).butt(4);
        p.move(u-r+.4,v+4).line(u-6.4,v-.4).curve(u-3.6,v-7.4,u+3.6,v-7.4,u+6.4,v-.4).line(u+r-.4,v+4).line(u+r-2.6,v+9.6).line(u+4.6,v+5.4)
                .quad(u,v+6.6,u-4.6,v+5.4).line(u-r+2.6,v+9.6).close().fill();
        for(int i=0;i<3;i++)wave(p,62.8+i*7.9,25.0,48.0,2.6,6.9,-1);
        return p.to;
    }
    /** A fan around (x,y). */
    public static Glyph fan(float x,float y,float radius){Pen p=new Pen(0,0,1,false);blades(p.in(x,y,-radius,radius,.06));return p.to;}
    /** An arrow head without a stem: half as wide as w, as high as h, around (x,y). */
    public static Glyph chevron(float x,float y,boolean up,float w,float h,float line){
        Pen p=new Pen(x,y,1,false);double s=up?.5:-.5;p.move(-w,s*h).line(0,-s*h).line(w,s*h).butt(line);return p.to;
    }
    /** The arrows of the climate screen's temperatures. */
    public static Glyph chevron(float x,float y,boolean up){return chevron(x,y,up,23.2f,24.6f,5.4f);}
    /** The way back; (x,y) is its point. */
    public static Glyph back(float x,float y){Pen p=new Pen(x,y,1,false);p.move(17.6,-13).line(0,0).line(17.6,13).butt(3.6);return p.to;}

    private static void stream(Pen p,double ax,double ay,double hx,double hy,double bx,double by,double tx,double ty){
        p.move(ax,ay).quad(hx,hy,bx,by).butt(7.6);
        double dx=tx-bx,dy=ty-by,l=Math.sqrt(dx*dx+dy*dy);dx/=l;dy/=l;
        p.move(tx,ty).line(bx-dx-dy*6.6,by-dy+dx*6.6).line(bx-dx+dy*6.6,by-dy-dx*6.6).close().fill();
    }
    /** Where the air goes: a sitting person in a field of 186x92 with (x,y) at its upper left; the person's middle is at (97,45). */
    public static Glyph vent(int outlet,float x,float y,float scale){
        Pen p=new Pen(x,y,scale,false);
        p.arc(131.3,23.8,6.5,0,2*Math.PI).close().fill();
        p.move(129,38.2).line(122.6,56.6).line(103.4,56.6).line(91.4,72).round(9.6);
        if(outlet==FACE||outlet==FACE_FEET)stream(p,64.2,47.2,77.5,49.6,90.4,45.2,99.4,40.8);
        if(outlet==FACE_FEET||outlet==FEET||outlet==FEET_GLASS)stream(p,56,54.6,62,63.6,70.6,69.4,79,72.8);
        if(outlet==FEET_GLASS||outlet==GLASS){
            p.move(59.6,16.6).quad(75.5,7.4,91.4,16.6).line(84.6,30.6).quad(75.5,27.8,66.4,30.6).close().round(2.3);
            for(int i=0;i<3;i++)wave(p,70.2+i*5.3,18.6,35.4,1.9,4.6,1);
        }
        return p.to;
    }
    /** Air cleaning: a tree in a ring of arrows, 58x58 with (x,y) at its upper left. ground: the colour it stands on. */
    public static final class Air {
        private final float x,y;private final Glyph ring,behind,gap,tree;
        public Air(float left,float top,float scale){
            x=left+29*scale;y=top+29*scale;
            Pen p=new Pen(x,y,scale,false);
            for(int i=0;i<3;i++){
                double a=-2+i*2*Math.PI/3,e=a+1.36,q=e+.44;
                p.arc(0,0,25.6,a,1.36).butt(3.6);
                p.move(25.6*Math.cos(q),25.6*Math.sin(q)).line(31.2*Math.cos(e),31.2*Math.sin(e)).line(20*Math.cos(e),20*Math.sin(e)).close().fill();
            }
            ring=p.to;
            p=new Pen(x,y,scale,false);tree(p,-5.6,-10.4,.84).round(1.9);box(p,-6.6,8,2,7.6);behind=p.to;
            p=new Pen(x,y,scale,false);tree(p,3.4,-13.4,1.16).fill();gap=p.to;
            p=new Pen(x,y,scale,false);tree(p,3.2,-12.4,1.02).fill();box(p,1.2,9,4,7.6);tree=p.to;
        }
        private static Pen tree(Pen p,double x,double y,double s){
            return p.move(x,y).line(x+7.6*s,y+12*s).line(x+4.4*s,y+12*s).line(x+10.6*s,y+21.6*s).line(x-10.6*s,y+21.6*s).line(x-4.4*s,y+12*s).line(x-7.6*s,y+12*s).close();
        }
        private static void box(Pen p,double x,double y,double w,double h){p.move(x,y).line(x+w,y).line(x+w,y+h).line(x,y+h).close().fill();}
        /** turned: degrees of the ring; one turn a second while the car cleans. */
        public void draw(Canvas c,Paint p,int color,int ground,float turned){draw(c,p,color,ground,turned,true);}
        /** ringed false: the trees alone, as the car shows them while it only tells how the air is. */
        public void draw(Canvas c,Paint p,int color,int ground,float turned,boolean ringed){
            if(ringed){int save=c.save();c.rotate(turned,x,y);ring.draw(c,p,color);c.restoreToCount(save);}
            behind.draw(c,p,color);gap.draw(c,p,ground);tree.draw(c,p,color);
        }
    }
    // ---- how the air inside is: the car's climate controller says it with a sign and a colour, the head unit only draws them
    /** The sign: 2 trees, 3 trees and arrows, 4 trees and turning arrows, 5 and 6 the same two in white. Anything else: the car shows none. */
    public static boolean airSigned(int sign){return sign>=2&&sign<=6;}
    public static boolean airRinged(int sign){return sign>=3&&sign<=6;}
    public static boolean airTurning(int sign){return sign==4||sign==6;}

    public static int airColour(int step){
        switch(step){case 1:return 0xffd1d1d1;case 2:return 0xff0fbeff;case 3:return 0xff38ff74;case 4:return 0xfffd9b5a;case 5:return 0xffff5959;case 6:return 0xfff6ee1e;case 14:return 0xff666666;default:return 0;}
    }
    /** What the sign is drawn with: the car's colour, white for its white signs and where it names no colour. */
    public static int airInk(int sign,int step){int c=sign==5||sign==6?0:airColour(step);return c!=0?c:INK;}

    // ---- marks, plates, text
    /** on of n marks lit from the left, in the middle of mid, top at y. A single one is as wide as `one`. */
    public static void marks(Canvas c,Paint p,float mid,float y,int n,int on,int color,int unlit,float w,float h,float gap,float one){
        p.setShader(null);p.setStyle(Paint.Style.FILL);
        if(n<=1){p.setColor(on>0?color:unlit);c.drawRect(mid-one/2,y,mid+one/2,y+h,p);return;}
        float x=mid-(n*w+(n-1)*gap)/2;
        for(int i=0;i<n;i++,x+=w+gap){p.setColor(i<on?color:unlit);c.drawRect(x,y,x+w,y+h,p);}
    }
    public static void plate(Canvas c,Paint p,float x,float y,float w,float h,float radius,int color){
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawRoundRect(new RectF(x,y,x+w,y+h),radius,radius,p);
    }
    /** A line of text whose capitals and digits have their middle at y. The typeface is the paint's own. */
    public static void text(Canvas c,Paint p,String text,float x,float y,float size,int color,Paint.Align align){
        p.setShader(null);p.setStyle(Paint.Style.FILL);p.setColor(color);if(p.getTypeface()==null)p.setTypeface(kr.blackr.split.core.Fonts.regular(null));p.setTextSize(size);p.setTextAlign(align);
        Rect h=new Rect();p.getTextBounds("H",0,1,h);c.drawText(text,x,y-(h.top+h.bottom)/2f,p);
    }


    /** The seat in the middle, 280x310 with (x,y) at its upper left. */
    public static final class BigSeat {
        private final Path back,mid,outside,neck,low,cushion,pad,seam,top,lowLine;private final float x,y;
        public BigSeat(float x,float y){
            this.x=x;this.y=y;
            Pen p=new Pen(x,y,1,false);back(p);back=p.path;
            p=new Pen(x,y,1,false);seam(p);seam=p.path;
            p=new Pen(x,y,1,false);low(p);lowLine=p.path;
            p=new Pen(x,y,1,false);top(p);top=p.path;
            p=new Pen(x,y,1,false);p.move(133,240).curve(134,170,140,120,127,90).line(160,0).line(207,0).line(207,48).curve(208.6,66,223,75,223.6,92).curve(214,120,190,170,192,240).close();mid=p.path;
            p=new Pen(x,y,1,false);seam(p);p.line(250,0).line(250,240).close();outside=p.path;
            p=new Pen(x,y,1,false);p.move(160,46).quad(184,50,207,48).line(211,61).quad(190,65,166,57).close();neck=p.path;
            p=new Pen(x,y,1,false);low(p);p.line(188,218).line(142,205.4).close();low=p.path;
            p=new Pen(x,y,1,false);top(p);p.line(188,218).line(125,203.4).close();cushion=p.path;
            p=new Pen(x,y,1,false);p.move(44,240).curve(62,222,100,220,136,207).line(196,222).curve(160,234,128,244,116,256).line(104,259).close();pad=p.path;
        }
        private static void back(Pen p){
            p.move(125,206).curve(110,196,101,176,101,155).curve(101,131,113,113,127,91).line(137,71).curve(142,64,156,59,164,52).curve(166,49,164,42,165,36).curve(167,21,170,10.4,181,9.6)
                    .curve(192,8.8,203,9.6,211,11.6).curve(218.6,13.4,221.4,17,221.6,25).line(223.6,54).line(237,72).curve(241,78,241,87,240,97).line(224.6,212).curve(223,221,220.6,225,214,225.4)
                    .curve(206,225,198,221,188,218).line(142,205.4).quad(133,203,125,206).close();
        }
        private static void seam(Pen p){p.move(214,225.4).curve(209,218,208,203,208,186).curve(208,156,224.6,118,223.6,92).curve(223,75,208.6,66,207,48).line(207.6,22).quad(208,14,216,13);}
        private static void low(Pen p){
            p.move(125,203.4).curve(92,206,54,214,34,227).curve(30,231,29.6,246,31,252).curve(32,258,37,261,44,264).curve(74,276,112,290,134,291).curve(154,291,192,268,212,256)
                    .curve(217,252,219,240,219,232).quad(218.6,226,214,225.4);
        }
        private static void top(Pen p){p.move(34,227).quad(42,231,44,240).line(104,259).quad(110,255,118,256).curve(126,257,132,259,140,257.6).curve(166,250,192,234,214,225.4);}
        private void area(Canvas c,Paint p,Path path,int color){p.setColor(color);c.drawPath(path,p);}
        private void area(Canvas c,Paint p,int l,int t,int w,int h,int color){p.setColor(color);c.drawRect(x+l,y+t,x+l+w,y+t+h,p);}
        public void draw(Canvas c,Paint p){
            p.setShader(null);p.setStyle(Paint.Style.FILL);
            int save=c.save();c.clipPath(back);
            area(c,p,90,0,160,240,0xff101316);area(c,p,mid,0xff191c21);area(c,p,outside,0xff050607);area(c,p,neck,0xff000000);
            c.restoreToCount(save);save=c.save();c.clipPath(low);
            area(c,p,20,190,120,110,0xff101316);area(c,p,104,190,130,110,0xff040506);area(c,p,cushion,0xff101316);area(c,p,pad,0xff191c21);
            c.restoreToCount(save);
            p.setColor(0xbfa9b3bf);stroke(c,p,seam,1,true);stroke(c,p,top,1,true);
            p.setColor(0xff747e88);stroke(c,p,back,2.8f,true);stroke(c,p,lowLine,2.8f,true);
            p.setStyle(Paint.Style.FILL);
        }
    }

    /** The air in front of that seat, at the screen's own points (the seat at 948,233). Only the face stream was seen on the real one. */
    public static final class Wind {
        private static final int LINES=9;
        private final List<Path[]> bands=new ArrayList<Path[]>();private final List<float[]> ends=new ArrayList<float[]>();
        public Wind(int outlet){
            if(outlet==FACE||outlet==FACE_FEET)band(0,0,0);
            if(outlet==FACE_FEET||outlet==FEET||outlet==FEET_GLASS)band(-6,92,.42);
            if(outlet==FEET_GLASS||outlet==GLASS)band(34,-92,-.34);
        }
        private static double at(double a,double b,double t){return a+(b-a)*t;}
        /** Line t of a band, 0 the upper edge and 1 the lower one; back: from its end to its beginning, joined to what is there. */
        private static void line(Pen p,double t,boolean back){
            double[] q={at(772,784,t),at(382,397.5,t),at(812,824,t),at(396,417,t),at(842,858,t),at(382,404,t),at(880,896,t),at(360,386,t),at(910,932,t),at(343,368,t),at(942,968,t),at(334,368,t),at(973,1016,t),at(335,371,t)};
            if(back)p.line(q[12],q[13]).curve(q[10],q[11],q[8],q[9],q[6],q[7]).curve(q[4],q[5],q[2],q[3],q[0],q[1]);
            else p.move(q[0],q[1]).curve(q[2],q[3],q[4],q[5],q[6],q[7]).curve(q[8],q[9],q[10],q[11],q[12],q[13]);
        }
        private void band(float dx,float dy,double turn){
            Path[] all=new Path[LINES+1];Pen p=null;
            for(int i=0;i<=LINES;i++){
                p=new Pen(0,0,1,false).in(895+dx,372+dy,1,1,turn).in(-895,-372,1,1,0);
                if(i==LINES){line(p,0,false);line(p,1,true);p.close();}else line(p,i/(double)(LINES-1),false);
                all[i]=p.path;
            }
            bands.add(all);ends.add(new float[]{p.x(772,372),p.y(772,372),p.x(1016,372),p.y(1016,372)});
        }
        private static int light(double share){return (int)Math.round(share*255)<<24|0xbfc9d6;}
        public void draw(Canvas c,Paint p){
            for(int b=0;b<bands.size();b++){
                Path[] all=bands.get(b);float[] e=ends.get(b);
                p.setShader(null);p.setColor(0xff13161a);stroke(c,p,all[LINES],0,false);
                for(int i=0;i<LINES;i++){
                    double t=i/(double)(LINES-1),lo=.10+.12*t,hi=(i==0?.36:.30)+.26*t;boolean last=i==LINES-1;
                    p.setColor(0xffffffff);
                    p.setShader(new LinearGradient(e[0],e[1],e[2],e[3],new int[]{light(lo),light(hi),light(hi*(last?1:.55))},new float[]{0,.6f,1},Shader.TileMode.CLAMP));
                    stroke(c,p,all[i],last?2.4f:i==0?1.7f:1.2f,true);
                }
            }
            p.setShader(null);p.setStyle(Paint.Style.FILL);
        }
    }
}
