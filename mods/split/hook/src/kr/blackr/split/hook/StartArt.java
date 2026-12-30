/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;






final class StartArt {
    private StartArt(){}
    static final int INK=0xffd1d1d1,FAINT=0xff8a96a5,OFF=0xff505355,PLATE=0xff181c20,PRESSED=0xff0f1114,FOCUS=0xff35a8ed,
            DISC=0xff788ca1,FIGURE=0xff0b0e12,BADGE=0xff2e3b49,BARS=0xff35a8ed;
    static final int WIDTH=1920,HEIGHT=720,CORNER=10;

    // ---- the light behind everything ----
    private static final int SMALL_W=240,SMALL_H=90,SCALE=8;
    /** Soft spots of light added on black: middle, angle, half length, half width, red, green, blue. Pixels of the screen. */
    private static final int[][] LIGHTS={{666,227,114,134,75,21,28,34},{608,91,34,200,81,23,31,43},{844,302,57,126,55,36,48,59},{1008,383,35,458,156,14,19,27},{740,446,19,161,59,22,24,35},{1455,753,38,206,133,13,18,24}};
    /** light: in full size, for the first consent of this process, when everything starts at once. small: 86 KB, stays for the later ones. */
    private static volatile Bitmap light,small;private static volatile boolean gone;private static boolean asked;
    private static final List<WeakReference<View>> WAITING=new ArrayList<WeakReference<View>>();
    /** e^-(i/64), up to where it no longer adds anything to a colour. */
    private static float[] falling(){float[] f=new float[64*6];for(int i=0;i<f.length;i++)f[i]=(float)Math.exp(-i/64.0);return f;}
    static int[] lightPixels(int w,int h,int scale){
        float[] red=new float[w*h],green=new float[w*h],blue=new float[w*h],fall=falling();
        for(int[] l:LIGHTS){
            double a=Math.toRadians(l[2]);float cos=(float)(Math.cos(a)/l[3]),sin=(float)(Math.sin(a)/l[3]),cosN=(float)(Math.cos(a)/l[4]),sinN=(float)(Math.sin(a)/l[4]);
            for(int y=0,i=0;y<h;y++){
                float dy=(y+.5f)*scale-l[1],u=(.5f*scale-l[0])*cos+dy*sin,v=-(.5f*scale-l[0])*sinN+dy*cosN;
                for(int x=0;x<w;x++,i++,u+=scale*cos,v-=scale*sinN){
                    int k=(int)((u*u+v*v)*64);if(k>=fall.length)continue;
                    float e=fall[k];red[i]+=l[5]*e;green[i]+=l[6]*e;blue[i]+=l[7]*e;
                }
            }
        }
        int[] out=new int[w*h];
        for(int i=0;i<out.length;i++)out[i]=0xff000000|Math.min(255,(int)(red[i]+.5f))<<16|Math.min(255,(int)(green[i]+.5f))<<8|Math.min(255,(int)(blue[i]+.5f));
        return out;
    }
    /** Worked out once beside the main thread; what is drawn before that is plain black and is drawn again afterwards. */
    static synchronized void prepare(final Runnable more){
        if(asked)return;asked=true;
        Thread worker=new Thread("start-light"){@Override public void run(){
            try{
                long t=System.nanoTime();
                Bitmap s=Bitmap.createBitmap(lightPixels(SMALL_W,SMALL_H,SCALE),SMALL_W,SMALL_H,Bitmap.Config.ARGB_8888);s.setHasAlpha(false);small=s;
                // In full size drawing it is only copying.
                Bitmap l=Bitmap.createScaledBitmap(s,WIDTH,HEIGHT,true);l.setHasAlpha(false);light=gone?null:l;
                android.util.Log.i(StartScreens.TAG,"light ready in "+(System.nanoTime()-t)/1000000+" ms");
                new Handler(Looper.getMainLooper()).post(new Runnable(){@Override public void run(){again();}});
            }catch(Throwable failed){light=null;android.util.Log.w(StartScreens.TAG,"no light: "+failed);}
            more.run();
            try{views();}catch(Throwable failed){android.util.Log.w(StartScreens.TAG,"no pictures: "+failed);}
        }};
        worker.setPriority(Thread.NORM_PRIORITY);worker.start();
    }
    /** 5.5 MB that nobody needs once the start screens are over. A later consent draws the small one enlarged. */
    static synchronized void forget(){gone=true;light=null;}
    private static void again(){
        synchronized(WAITING){for(WeakReference<View> w:WAITING){View v=w.get();if(v!=null)v.invalidate();}WAITING.clear();}
    }
    /** The part of the light that lies behind a window whose top edge is at this height of the screen. */
    static final class Backdrop extends Piece{
        private final int top;private final WeakReference<View> view;
        Backdrop(View view,int top){this.top=top;this.view=new WeakReference<View>(view);}
        @Override void paint(Canvas c,Rect b){
            // The graphics chip enlarges the small one by itself; the large one would have to be handed to it first.
            Bitmap s=small,l=s!=null&&c.isHardwareAccelerated()?null:light;
            if(l==null){
                if(s==null)c.drawColor(0xff000000);
                else{c.clipRect(b);c.drawBitmap(s,null,new Rect(b.left,b.top-top,b.left+WIDTH,b.top-top+HEIGHT),new Paint(Paint.FILTER_BITMAP_FLAG));}
                synchronized(WAITING){if(light==null)WAITING.add(view);}
                return;
            }
            int save=c.save();c.clipRect(b);c.drawBitmap(l,b.left,b.top-top,null);c.restoreToCount(save);
        }
        @Override public int getOpacity(){return PixelFormat.OPAQUE;}
    }

    /** A drawing without a size of its own. */
    abstract static class Piece extends Drawable{
        int alpha=255;
        abstract void paint(Canvas c,Rect b);
        @Override public final void draw(Canvas c){int save=c.save();try{paint(c,getBounds());}catch(Throwable failed){StartScreens.say("not drawn: "+failed);}finally{c.restoreToCount(save);}}
        @Override public void setAlpha(int a){alpha=a;invalidateSelf();}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        /** Nothing of ours keeps the stock's inner margins. */
        @Override public boolean getPadding(Rect r){r.set(0,0,0,0);return false;}
    }
    /** The driver's own picture, cut round: the stock lays a square mask in the colour of its flat background over it. */
    static final class Photo extends Piece{
        final Bitmap picture;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        Photo(Bitmap picture){this.picture=picture;}
        @Override void paint(Canvas c,Rect b){
            if(picture.isRecycled())return;
            float d=Math.min(b.width(),b.height()),k=Math.max(d/picture.getWidth(),d/picture.getHeight());
            if(p.getShader()==null)p.setShader(new BitmapShader(picture,Shader.TileMode.CLAMP,Shader.TileMode.CLAMP));
            Matrix m=new Matrix();m.setScale(k,k);m.postTranslate(b.exactCenterX()-picture.getWidth()*k/2,b.exactCenterY()-picture.getHeight()*k/2);
            p.getShader().setLocalMatrix(m);p.setAlpha(alpha);c.drawCircle(b.exactCenterX(),b.exactCenterY(),d/2,p);
        }
        Photo other(){return new Photo(picture);}
    }
    /** Head and shoulders in a disc. */
    static final class Person extends Piece{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF r=new RectF();
        @Override void paint(Canvas c,Rect b){
            float d=Math.min(b.width(),b.height()),x=b.exactCenterX(),y=b.exactCenterY();
            if(alpha<255)c.saveLayerAlpha(new RectF(b),alpha,Canvas.ALL_SAVE_FLAG);
            p.setColor(DISC);c.drawCircle(x,y,d/2,p);
            // The shoulders end where the disc ends: one circle cut by the other, with soft edges on both.
            p.setColor(FIGURE);
            r.set(x-.143f*d,y-.303f*d,x+.143f*d,y+.057f*d);c.drawRoundRect(r,.143f*d,.143f*d,p);
            android.graphics.Path body=new android.graphics.Path();
            float top=y+.098f*d,half=.305f*d,foot=y+.345f*d;
            body.moveTo(x-half,foot);body.lineTo(x-half,top+.2f*d);body.cubicTo(x-half,top+.07f*d,x-.2f*d,top,x-.09f*d,top);body.lineTo(x+.09f*d,top);
            body.cubicTo(x+.2f*d,top,x+half,top+.07f*d,x+half,top+.2f*d);body.lineTo(x+half,foot);body.quadTo(x+.17f*d,y+.453f*d,x,y+.453f*d);body.quadTo(x-.17f*d,y+.453f*d,x-half,foot);body.close();
            c.drawPath(body,p);
        }
    }


    private static final int VIEW=220;private static final Bitmap[] views=new Bitmap[2];private static final List<WeakReference<Drawable>> LATER=new ArrayList<WeakReference<Drawable>>();
    private static float grain(int x,int y,int seed){int n=x*374761393+y*668265263+seed*1274126177;n=(n^(n>>>13))*1274126177;return ((n^(n>>>16))&0xffff)/65535f;}
    private static float soft(float x,float y,int seed){
        int i=(int)Math.floor(x),j=(int)Math.floor(y);float u=x-i,v=y-j;u=u*u*(3-2*u);v=v*v*(3-2*v);
        float a=grain(i,j,seed),b=grain(i+1,j,seed),c=grain(i,j+1,seed),d=grain(i+1,j+1,seed);
        return a+(b-a)*u+(c-a+(a-b-c+d)*u)*v;
    }
    private static float cloud(float x,float y,int seed){float s=0,k=.5f;for(int o=0;o<5;o++){s+=k*soft(x,y,seed+o);x*=2;y*=2;k/=2;}return s/.97f;}
    private static int mix(float r,float g,float b,float t,float r2,float g2,float b2){
        t=Math.max(0,Math.min(1,t));return 0xff000000|(int)(r+(r2-r)*t)<<16|(int)(g+(g2-g)*t)<<8|(int)(b+(b2-b)*t);
    }

    static int[] viewPixels(int which,int size){
        int[] out=new int[size*size];
        for(int y=0,i=0;y<size;y++)for(int x=0;x<size;x++,i++){
            float u=x/(float)size,v=y/(float)size;
            if(which==0){
                float n=cloud(u*3.2f+1,v*4.2f+2,7),thick=(n-.56f+(v-.45f)*.42f)*6,shade=.82f+.18f*cloud(u*6,v*7+3,21);
                out[i]=mix(74+58*v,128+48*v,186+28*v,thick,242*shade,244*shade,250*shade);
            }else{
                float edge=.44f+.05f*cloud(u*9,1,3),mid=.62f-.25f*(v-.42f)*(v-.42f)*4,half=.02f+(v-.42f)*.55f;
                if(v<edge&&v>.40f-.1f*cloud(u*14,2,5))out[i]=mix(24,28,34,cloud(u*30,v*30,9)*.4f,70,76,84);
                else if(v<edge)out[i]=mix(38,44,54,v*2,104,112,124);
                else if(Math.abs(u-mid)<half)out[i]=mix(58,63,72,cloud(u*8,v*22,11),92,98,108);
                else out[i]=mix(150,157,168,cloud(u*7,v*16,13)*1.2f,226,230,236);
            }
        }
        return out;
    }
    /** Beside the main thread, after everything the start needs; until then the disc is plain. */
    private static void views(){
        for(int i=0;i<2;i++){Bitmap made=Bitmap.createBitmap(viewPixels(i,VIEW),VIEW,VIEW,Bitmap.Config.ARGB_8888);synchronized(LATER){views[i]=made;}}
        new Handler(Looper.getMainLooper()).post(new Runnable(){@Override public void run(){synchronized(LATER){for(WeakReference<Drawable> w:LATER){Drawable d=w.get();if(d!=null)d.invalidateSelf();}LATER.clear();}}});
    }
    /** That picture in a disc; with the plus while it is the chosen one. */
    static final class Empty extends Piece{
        private final boolean plus;private final int which;private Photo photo;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Empty(int which,boolean plus){this.plus=plus;this.which=which&1;}
        @Override void paint(Canvas c,Rect b){
            if(photo==null)synchronized(LATER){if(views[which]!=null)photo=new Photo(views[which]);else LATER.add(new WeakReference<Drawable>(this));}
            if(photo!=null){photo.alpha=alpha;photo.paint(c,b);}
            else{p.setColor(BADGE);p.setAlpha(alpha);c.drawCircle(b.exactCenterX(),b.exactCenterY(),Math.min(b.width(),b.height())/2f,p);}
            if(!plus)return;
            float d=Math.min(b.width(),b.height()),q=.125f*d,bx=b.exactCenterX()+.36f*d,by=b.exactCenterY()+.36f*d,s=q*.5f,t=Math.max(3,d*.015f);
            p.setColor(BADGE);c.drawCircle(bx,by,q,p);p.setColor(INK);c.drawRect(bx-s,by-t/2,bx+s,by+t/2,p);c.drawRect(bx-t/2,by-s,bx+t/2,by+s,p);
        }
    }
    /** One line in the middle, in the place of the stock's own letters (which stay in their view and are not to be seen). */
    static class Word extends Piece{
        String word;final float size;final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        Word(String word,float size){this.word=word;this.size=size;}
        @Override void paint(Canvas c,Rect b){word(c,b,INK);}
        final void word(Canvas c,Rect b,int ink){
            text.setTypeface(kr.blackr.split.core.Fonts.regular(null));text.setTextSize(size);text.setTextAlign(Paint.Align.CENTER);text.setColor(ink);text.setAlpha(alpha);
            Paint.FontMetrics f=text.getFontMetrics();c.drawText(word,b.exactCenterX(),b.exactCenterY()-(f.ascent+f.descent)/2,text);
        }
    }
    /**
     * The ccNC's login button: its word in the middle, at the right the seconds until the stock goes on by itself, and from the
     * press on the little bars that go up and down. Only a look: what the button does and when is the stock's.
     */
    static final class Login extends Word{
        static final int WAIT_MS=10000;
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF r=new RectF();
        private boolean pressed,enabled,focused,busy;private long until,since;
        Login(String word){super(word,33);}
        void until(long at){until=at;invalidateSelf();}
        /** Agreed, by a finger or by the ten seconds: the bars stay until the stock has closed the screen. */
        void busy(){if(!busy&&!pressed)since=android.os.SystemClock.uptimeMillis();busy=true;until=0;invalidateSelf();}
        /** Painted once as it looks after the press, for the picture that fades. */
        boolean asAgreed;
        boolean counts(){return busy||until>0;}
        @Override public boolean isStateful(){return true;}
        @Override protected boolean onStateChange(int[] state){
            boolean down=false,on=false,key=false;
            for(int s:state){if(s==android.R.attr.state_pressed)down=true;if(s==android.R.attr.state_enabled)on=true;if(s==android.R.attr.state_focused)key=true;}
            if(down&&!pressed)since=android.os.SystemClock.uptimeMillis();
            boolean other=down!=pressed||on!=enabled||key!=focused;pressed=down;enabled=on;focused=key;
            if(other)invalidateSelf();return other;
        }
        @Override void paint(Canvas c,Rect b){
            r.set(b);p.setStyle(Paint.Style.FILL);p.setColor(PLATE);c.drawRoundRect(r,CORNER,CORNER,p);
            if(focused){r.inset(1,1);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(FOCUS);c.drawRoundRect(r,CORNER-1,CORNER-1,p);}
            word(c,b,pressed||busy||asAgreed||!enabled?OFF:INK);
            long now=android.os.SystemClock.uptimeMillis();float x=b.right-42,y=b.exactCenterY();
            if(pressed||busy||asAgreed){
                p.setStyle(Paint.Style.FILL);p.setColor(BARS);float t=(now-since)/1000f;
                for(int i=0;i<4;i++){
                    float turn=(float)(t*2*Math.PI/1.1-i*.9),up=(float)Math.sin(turn)*9,h=5+2.5f*(float)Math.abs(Math.cos(turn)),at=x-11+i*7.4f;
                    c.drawRect(at-2,y+up-h,at+2,y+up+h,p);
                }
            }else if(until>now&&enabled){
                float left=Math.min(1,(until-now)/(float)WAIT_MS);
                p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);p.setColor(OFF);c.drawCircle(x,y,18,p);
                p.setColor(BARS);r.set(x-18,y-18,x+18,y+18);c.drawArc(r,-90,-360*left,false,p);
                text.setTextSize(22);text.setColor(INK);text.setTextAlign(Paint.Align.CENTER);Paint.FontMetrics f=text.getFontMetrics();
                c.drawText(String.valueOf((until-now+999)/1000),x,y-(f.ascent+f.descent)/2,text);
            }
        }
    }
    /** The ccNC's sign for the languages. */
    static final class Globe extends Piece{
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private boolean pressed;
        @Override public boolean isStateful(){return true;}
        @Override protected boolean onStateChange(int[] state){
            boolean down=false;for(int s:state)if(s==android.R.attr.state_pressed||s==android.R.attr.state_focused)down=true;
            if(down==pressed)return false;pressed=down;invalidateSelf();return true;
        }
        @Override void paint(Canvas c,Rect b){
            float x=b.exactCenterX(),y=b.exactCenterY(),q=19;
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(pressed?INK:FAINT);
            c.drawCircle(x,y,q,p);c.drawOval(new RectF(x-q*.45f,y-q,x+q*.45f,y+q),p);c.drawLine(x,y-q,x,y+q,p);c.drawLine(x-q,y,x+q,y,p);
            float w=q*.86f,h=q*.5f;c.drawLine(x-w,y-h,x+w,y-h,p);c.drawLine(x-w,y+h,x+w,y+h,p);
        }
    }
    static final class Ring extends Piece{
        private final float thick;Ring(){this(2);}Ring(float thick){this.thick=thick;}
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        @Override void paint(Canvas c,Rect b){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(thick);p.setColor(INK);p.setAlpha(alpha);c.drawCircle(b.exactCenterX(),b.exactCenterY(),Math.min(b.width(),b.height())/2f-thick/2,p);}
    }
    /** A filled shape with round corners, an edge line on demand. */
    static final class Plate extends Piece{
        private final int fill,edge;private final float corner,width;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF r=new RectF();
        Plate(int fill,float corner,int edge,float width){this.fill=fill;this.corner=corner;this.edge=edge;this.width=width;}
        @Override void paint(Canvas c,Rect b){
            r.set(b);p.setStyle(Paint.Style.FILL);p.setColor(fill);c.drawRoundRect(r,corner,corner,p);
            if(edge!=0){r.inset(width/2,width/2);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setColor(edge);c.drawRoundRect(r,corner-width/2,corner-width/2,p);}
        }
    }
    /** The stock's own states: what is pressed, chosen by a key or not to be pressed yet looks different in the same way as before. */
    static Drawable button(int fill,int pressed){
        StateListDrawable s=new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed},new Plate(pressed,CORNER,0,0));
        s.addState(new int[]{android.R.attr.state_focused},new Plate(fill,CORNER,FOCUS,2));
        s.addState(new int[]{},new Plate(fill,CORNER,0,0));
        return s;
    }
    static android.content.res.ColorStateList buttonInk(){
        return new android.content.res.ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{OFF,INK});
    }
}
