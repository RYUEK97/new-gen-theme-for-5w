/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;


final class CcncHomeArt {
    static final int INK=0xffd1d1d1,SOFT=0x80dfedfe,COPPER=0xffb58466,RING=0xffffb966,PHONE=0xff6fa7aa,ROUTE=0xff20b4ec;
    static final int UPPER=0xff14191f,LOWER=0xff0e131a,GLASS_UPPER=0xb81c232b,GLASS_LOWER=0xb8131a24,EDGE=0xff20252c;
    private static final int COVER=CcncHomeMedia.SIDE;
    private CcncHomeArt(){}
    static Paint fill(int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);p.setColor(color);return p;}
    static Paint line(int color,float width){
        Paint p=fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);return p;
    }

    // ---- made once, on the worker ----
    /** The ground of the page, a quarter of its size: night with a few long blue clouds. A little noise keeps its steps from showing. */
    static Bitmap ground(){
        int w=480,h=180;int[] px=new int[w*h];
        // middle, half length, half width, slope, strength
        float[][] clouds={{132,8,70,9,.62f,.8f},{158,30,46,6,.75f,.85f},{118,2,70,26,.5f,.35f},{196,64,60,22,.6f,.4f},{205,40,50,5,.45f,.3f},{390,172,90,9,-.14f,.6f},{420,168,120,22,-.1f,.35f},{300,120,90,26,.3f,.22f},{12,150,60,24,-.3f,.12f}};
        java.util.Random noise=new java.util.Random(5);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            float a=0,warp=5*(float)Math.sin(x*.05f+1.3f*(float)Math.sin(y*.07f))+3*(float)Math.sin(x*.13f+y*.09f);
            for(float[] c:clouds){float dx=x-c[0],dy=y-c[1]+warp,u=(dx*(float)Math.cos(c[4])+dy*(float)Math.sin(c[4]))/c[2],v=(dy*(float)Math.cos(c[4])-dx*(float)Math.sin(c[4]))/c[3];a+=c[5]*(float)Math.exp(-(u*u+v*v)*1.3f);}
            float n=noise.nextFloat()-.5f;
            px[y*w+x]=0xff000000|level(a*27+n)<<16|level(a*36+n)<<8|level(1+a*50+n);
        }
        return Bitmap.createBitmap(px,w,h,Bitmap.Config.ARGB_8888);
    }
    private static int level(float v){return Math.max(0,Math.min(255,Math.round(v)));}
    /** One corner of a card, r + 1 wide: the ground outside the bow, the line along it, nothing inside. which: 0 top left, 1 top right, 2 bottom left, 3 bottom right. */
    static Bitmap corner(Bitmap ground,int x,int y,int r,int which){
        int n=r+1;Bitmap b=Bitmap.createBitmap(n,n,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        ground(c,ground,-x,-y,new Rect(0,0,n,n));
        float l=(which&1)==0?0:n-2*r-20,t=(which&2)==0?0:n-2*r-20;RectF all=new RectF(l,t,l+2*r+20,t+2*r+20);
        Paint out=fill(0);out.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));c.drawRoundRect(all,r,r,out);
        all.inset(.5f,.5f);c.drawRoundRect(all,r-.5f,r-.5f,line(EDGE,1));
        return b;
    }
    /** The part of the ground that lies in the window at; dx, dy: where the page's 0,0 is. */
    static void ground(Canvas c,Bitmap ground,float dx,float dy,Rect at){
        int save=c.save();c.clipRect(at);c.drawBitmap(ground,null,new RectF(dx,dy,dx+1920,dy+720),fill(0xff000000));c.restoreToCount(save);
    }
    static Bitmap cover(Bitmap raw){
        Bitmap b=Bitmap.createBitmap(COVER,COVER,Bitmap.Config.ARGB_8888);
        int side=Math.min(raw.getWidth(),raw.getHeight());float k=(float)COVER/side;
        Matrix m=new Matrix();m.setTranslate(-(raw.getWidth()-side)/2f,-(raw.getHeight()-side)/2f);m.postScale(k,k);
        BitmapShader s=new BitmapShader(raw,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP);s.setLocalMatrix(m);
        Paint p=fill(0xff000000);p.setShader(s);new Canvas(b).drawRoundRect(new RectF(0,0,COVER,COVER),10,10,p);
        return b;
    }
    /** So small that drawn large it is a blur. */
    static Bitmap blur(Bitmap raw){
        int side=Math.min(raw.getWidth(),raw.getHeight());int h=side*371/600;
        Bitmap b=Bitmap.createBitmap(12,8,Bitmap.Config.ARGB_8888);
        Bitmap half=Bitmap.createScaledBitmap(raw,48,48,true);
        int[] in=new int[48*48];half.getPixels(in,0,48,0,0,48,48);if(half!=raw)half.recycle();
        int top=(48-48*h/side)/2,rows=48*h/side;
        for(int y=0;y<8;y++)for(int x=0;x<12;x++){
            int r=0,g=0,u=0,n=0;
            for(int j=top+rows*y/8-2;j<top+rows*(y+1)/8+2;j++)for(int i=x*4-2;i<x*4+6;i++){if(i<0||i>47||j<0||j>47)continue;int p=in[j*48+i];r+=p>>16&255;g+=p>>8&255;u+=p&255;n++;}
            b.setPixel(x,y,0xff000000|r/n<<16|g/n<<8|u/n);
        }
        return b;
    }

    static Bitmap plain(){
        // painted at the size it is shown at: drawn at half the size and made large it was a blur
        Bitmap b=Bitmap.createBitmap(COVER,COVER,Bitmap.Config.ARGB_8888);MediaArt.cover(new Canvas(b),COVER);
        Canvas c=new Canvas(b);Paint star=fill(0xa0c8d8e8);
        for(int i=0;i<STARS.length;i+=2)c.drawCircle(STARS[i],STARS[i+1],i%6==0?1.4f:1,star);
        Bitmap round=cover(b);b.recycle();return round;
    }
    /** Where the real picture has its stars, in its 310 x 310. */
    private static final float[] STARS={240,29,284,34,264,76,275,79,275,108,297,115,111,124,92,181,71,208,33,214,55,252,95,264,14,272,133,162,253,61,298,55};

    // ---- signs ----
    /** Three thin bars, 34 wide, as on the real page (50..84, at 33, 45 and 58). */
    static void menu(Canvas c,float x,float y){Paint p=fill(INK);for(int i=-1;i<2;i++){float t=Math.round(y-13.5f+(i+1)*12.4f);c.drawRect(x-16.5f,t,x+17.5f,t+3,p);}}
    static void bluetooth(Canvas c,float x,float y,int color){
        Path p=new Path();p.moveTo(x-8.5f,y-8);p.lineTo(x+8.5f,y+8);p.lineTo(x,y+16);p.lineTo(x,y-16);p.lineTo(x+8.5f,y-8);p.lineTo(x-8.5f,y+8);
        c.drawPath(p,line(color,2.8f));
    }
    /** A call, as beside the clock on the map (the navigation package's own sign, signs/draw): a handset and its waves, 40x40 around x,y. */
    static void call(Canvas c,float x,float y,int color){
        int save=c.save();c.translate(x-20,y-20);
        Path p=new Path();p.moveTo(8.2f,9.6f);p.quadTo(10.6f,7.4f,13.2f,7.3f);p.quadTo(14.7f,9.5f,15.6f,14.6f);p.quadTo(15.9f,16.8f,13.6f,18.2f);
        p.quadTo(16.6f,24.4f,22.2f,28.0f);p.quadTo(24.2f,26.2f,26.4f,27.0f);p.quadTo(30.6f,28.4f,31.4f,30.4f);p.quadTo(31.0f,33.4f,27.4f,34.6f);
        p.quadTo(19.6f,35.6f,12.4f,26.6f);p.quadTo(6.0f,18.6f,8.2f,9.6f);p.close();c.drawPath(p,fill(color));
        Paint l=line(color,1.9f);l.setStrokeCap(Paint.Cap.ROUND);
        c.drawArc(new RectF(18.2f-8.4f,16.4f-8.4f,18.2f+8.4f,16.4f+8.4f),-52,74,false,l);c.drawArc(new RectF(18.2f-14.2f,16.4f-14.2f,18.2f+14.2f,16.4f+14.2f),-52,74,false,l);
        c.restoreToCount(save);
    }
    /** The phone on the charging pad: a battery between waves, with a bolt, or with an orange mark when it fails. */
    static void charge(Canvas c,float x,float y,boolean fails,int color){
        int save=c.save();c.translate(x-20,y-20);
        c.drawRoundRect(new RectF(14.8f,3.2f,25.2f,7.8f),1,1,fill(color));c.drawRoundRect(new RectF(11,7,29,35),1.6f,1.6f,line(color,2));
        Paint l=line(color,1.8f);l.setStrokeCap(Paint.Cap.ROUND);
        for(int i=0;i<2;i++){
            float o=i*4.8f,h=i==0?4.6f:8.2f;Path p=new Path();
            p.moveTo(7.4f-o,21-h);p.quadTo(4.0f-o*1.05f,21,7.4f-o,21+h);p.moveTo(32.6f+o,21-h);p.quadTo(36.0f+o*1.05f,21,32.6f+o,21+h);c.drawPath(p,l);
        }
        Path p=new Path();
        if(fails){c.drawRect(18.3f,26,21.7f,29,fill(0xffff5000));p.moveTo(18,13.6f);p.lineTo(22,13.6f);p.lineTo(21.3f,24.2f);p.lineTo(18.7f,24.2f);p.close();c.drawPath(p,fill(0xffff5000));}
        else{p.moveTo(22.0f,11.4f);p.lineTo(14.8f,22.2f);p.lineTo(19.2f,22.2f);p.lineTo(17.6f,31.0f);p.lineTo(25.2f,19.4f);p.lineTo(20.6f,19.4f);p.close();c.drawPath(p,fill(color));}
        c.restoreToCount(save);
    }
    static void wifi(Canvas c,float x,float y,int color){
        Paint p=line(color,3.4f);y+=11;
        for(int i=1;i<4;i++)c.drawArc(new RectF(x-i*8,y-i*8,x+i*8,y+i*8),-135,90,false,p);
        c.drawCircle(x,y-1,3,fill(color));
    }
    /** An arrow head as on a compass: where the car is. */
    static void here(Canvas c,float x,float y,float r,Paint p){
        Path a=new Path();a.moveTo(x,y-r);a.lineTo(x+r*.86f,y+r*.82f);a.lineTo(x,y+r*.42f);a.lineTo(x-r*.86f,y+r*.82f);a.close();c.drawPath(a,p);
    }
    /**
     * The car on the map: a light round plate with a ring and an arrow head, as the navigation in the ccNC look has it on its own
     * map (plate e7e7e8, ring and arrow 0e779b, ring a twelfth of the radius). r: the radius.
     */
    static void car(Canvas c,float x,float y,float r){
        float ring=r/12;
        c.drawCircle(x,y,r,fill(MARK_RING));c.drawCircle(x,y,r-ring,fill(MARK_PLATE));
        here(c,x,y,r*.49f,fill(MARK_RING));
    }
    static final int MARK_PLATE=0xffe7e7e8,MARK_RING=0xff0e779b;
    /** The flag at the end of a way: a pole and a waving cloth in squares. */
    static void flag(Canvas c,float x,float y,int color){
        Paint p=fill(color);c.drawRect(x-16.5f,y-19,x-13.5f,y+19,p);
        Path f=new Path();
        for(int i=0;i<4;i++)for(int k=0;k<3;k++){
            if((i+k)%2==1)continue;
            float l=x-13.5f+i*7.4f,t=y-19+k*7.4f;
            f.moveTo(l,t+wave(i));f.lineTo(l+7.4f,t+wave(i+1));f.lineTo(l+7.4f,t+7.4f+wave(i+1));f.lineTo(l,t+7.4f+wave(i));f.close();
        }
        c.drawPath(f,p);
        Path e=new Path();e.moveTo(x-13.5f,y-19);for(int i=1;i<5;i++)e.lineTo(x-13.5f+i*7.4f,y-19+wave(i));e.lineTo(x+16.1f,y+3.2f+wave(4));for(int i=3;i>=0;i--)e.lineTo(x-13.5f+i*7.4f,y+3.2f+wave(i));
        c.drawPath(e,line(color,1.2f));
    }
    private static float wave(int i){return i==1?2.2f:i==2?1.2f:i==3?-.6f:i==4?.8f:0;}
    /** cut: what is behind the picture, for the door and the windows. Sizes as read off the real page: the house 35 x 30, the office 28 x 32. */
    static void house(Canvas c,float x,float y,int color,int cut){
        Path h=new Path();h.moveTo(x,y-14);h.lineTo(x+16.5f,y-.5f);h.lineTo(x+11.5f,y-.5f);h.lineTo(x+11.5f,y+14);h.lineTo(x-11.5f,y+14);h.lineTo(x-11.5f,y-.5f);h.lineTo(x-16.5f,y-.5f);h.close();
        c.drawPath(h,fill(color));c.drawPath(h,line(color,2));c.drawRect(x-4,y+5,x+4,y+16,fill(cut));
    }
    static void office(Canvas c,float x,float y,int color,int cut){
        c.drawRoundRect(new RectF(x-14,y-16,x+14,y+16),2,2,fill(color));
        Paint w=fill(cut);for(int i=0;i<3;i++)c.drawRect(x-9,y-12.2f+i*5.4f,x+9,y-9.8f+i*5.4f,w);
        c.drawRect(x-3.5f,y+8,x+3.5f,y+16.5f,w);
    }
    /** Not set yet: the picture is dim and a small + stands at its lower right. */
    static final int UNSET=0x85d1d1d1;
    static void plus(Canvas c,float x,float y,int color,int ground){
        c.drawRect(x-7,y-7,x+8,y+8,fill(ground));Paint p=line(color,2.2f);p.setStrokeCap(Paint.Cap.BUTT);c.drawLine(x-5,y,x+5,y,p);c.drawLine(x,y-5,x,y+5,p);
    }
    /** Play, pause and the sources (a box of records with a note): the real page's own shapes (CcncHomeShapes), 40 x 40 around x,y. */
    static void play(Canvas c,float x,float y,int color){CcncHomeShapes.icon(c,CcncHomeShapes.PLAY,x,y,color);}
    static void pause(Canvas c,float x,float y,int color){CcncHomeShapes.icon(c,CcncHomeShapes.PAUSE,x,y,color);}
    static void sources(Canvas c,float x,float y,int color,int cut){CcncHomeShapes.icon(c,CcncHomeShapes.SOURCES,x,y,color);}
    /** The receiver with two waves of the real page's phone card (CcncHomeShapes), its middle at x,y (the real one's lies at 1114, 279.5). */
    static void phone(Canvas c,float x,float y){int save=c.save();c.translate(x,y-.5f);CcncHomeShapes.phone(c,PHONE);c.restoreToCount(save);}
    /** A smooth closed line through points. */
    private static Path round(float[] v){
        Path p=new Path();int n=v.length/2;p.moveTo(v[0],v[1]);
        for(int i=0;i<n;i++){
            int a=(i+n-1)%n*2,b=i*2,d=(i+1)%n*2,e=(i+2)%n*2;
            p.cubicTo(v[b]+(v[d]-v[a])/6,v[b+1]+(v[d+1]-v[a+1])/6,v[d]-(v[e]-v[b])/6,v[d+1]-(v[e+1]-v[b+1])/6,v[d],v[d+1]);
        }
        p.close();return p;
    }
    /**
     * The way at the next turn, within a box of side s: it comes from below, bends at the middle and leaves in the direction given
     * (degrees clockwise from straight ahead).
     */
    static void turn(Canvas c,float x,float y,float s,float direction,int color){
        float d=((direction%360)+360)%360,k=s/50;
        Paint p=line(color,7*k);p.setStrokeCap(Paint.Cap.BUTT);
        int save=c.save();c.translate(x,y);
        if(d>157&&d<203){   // back the way it came: always to the left here
            Path u=new Path();u.moveTo(12*k,24*k);u.lineTo(12*k,-8*k);u.arcTo(new RectF(-12*k,-20*k,12*k,4*k),0,-180);u.lineTo(-12*k,4*k);c.drawPath(u,p);
            head(c,-12*k,18*k,180,k,color);c.restoreToCount(save);return;
        }
        double a=Math.toRadians(d);float ux=(float)Math.sin(a),uy=-(float)Math.cos(a);
        float side=Math.abs(ux)<.05f?0:-Math.signum(ux)*Math.min(1,Math.abs(ux)*1.3f)*13*k,mid=(d>=22&&d<=338?-6:0)*k+Math.max(0,uy)*-6*k;   // the foot stands away from the turn
        float reach=(Math.abs(ux)<.05f?14:22+4*Math.abs(ux))*k,ex=side+ux*reach,ey=mid+uy*reach;
        Path w=new Path();w.moveTo(side,24*k);
        if(Math.abs(ux)<.05f)w.lineTo(ex,ey);
        else{float bend=9*k;w.lineTo(side,mid+bend);w.quadTo(side,mid,side+ux*bend,mid+uy*bend);w.lineTo(ex,ey);}
        c.drawPath(w,p);head(c,ex+ux*11*k,ey+uy*11*k,d,k,color);
        c.restoreToCount(save);
    }
    private static void head(Canvas c,float x,float y,float direction,float k,int color){
        int save=c.save();c.translate(x,y);c.rotate(direction);
        Path h=new Path();h.moveTo(0,0);h.lineTo(13*k,14*k);h.lineTo(-13*k,14*k);h.close();c.drawPath(h,fill(color));c.restoreToCount(save);
    }
}
