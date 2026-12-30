/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;







public final class MediaArt {
    public static final String FM="fm",AM="am",DMB="dmb",BLUETOOTH="bt",USB_MUSIC="usbmusic",USB_VIDEO="usbvideo",
        GENIE="genie",MELON="melon",NATURE="nature",ANDROID_AUTO="aa",CARPLAY="cp",STREAMING="streaming",DANPUNG="danpung";
    public static final int INK=0xffd1d1d1,OFF_TEXT=0xff3f3f3f,BLUE=0xff0f7799,BAR=0xff10171f,BAR_LINE=0xff232931,BAR_MIDDLE=0xff0d1219,
        BOX=0xff1c242f,BOX_LINE=0xff2e353f,MARK_ON=0xffb1b1b1,MARK_OFF=0xff343434,HANDLE=0xff4d4d4d,DOT=0xff1ab7ed,
        GENIE_BLUE=0xff0096ff,MELON_GREEN=0xff03b027,SEPARATOR=0xff2a2f35,SMALL_TEXT=0xff8a8a8a;
    /** A sign in the bar that is not pressed: #DFEDFE at half strength on the bar's middle. */
    public static final int TAB=0xff767f8b;
    public static final int GROUNDS=6;
    /** How much of a sign is left when its source cannot be played: 77 of 255. The picture behind stays as it is. */
    public static final float DIM=77/255f;
    private static final float T=272,G=492,BOX_AT=62;

    private MediaArt(){}

    /** The entry of a mode number of the stock window, or null. */
    public static String entry(int mode){
        switch(mode){
            case 2:return FM;case 4:return AM;case 22:return DMB;case 49:return USB_MUSIC;case 50:return USB_VIDEO;case 54:return BLUETOOTH;
            case 115:return CARPLAY;case 116:return ANDROID_AUTO;case 129:return NATURE;case 130:return STREAMING;case 131:return GENIE;case 132:return MELON;default:return null;
        }
    }
    /** False only for an entry we do not know: put the icon of the stock window there with icon(). */
    public static boolean signed(String entry){return entry!=null&&known(entry)>0;}

    /** A tile from 0,0 to size,size, corners black like the page around it. */
    public static void draw(Canvas c,String entry,float size,boolean dimmed){ground(c,background(entry),size);over(c,entry,size,dimmed);}
    /** The part that is kept as a picture: ground 1..6 with its veil, the whole square. */
    public static void ground(Canvas c,int which,float size){
        int save=c.save();c.scale(size/G,size/G);
        switch(which){
            case 1:aurora(c);break;case 2:ridge(c);break;case 3:loops(c);break;case 4:rings(c);break;case 5:swoosh(c);break;default:ribbon(c);
        }
        c.drawRect(0,0,G,G,fill(0xb303060a));
        c.restoreToCount(save);
    }

    public static void cover(Canvas c,float size){int save=c.save();c.scale(size/G,size/G);aurora(c);c.restoreToCount(save);}
    /** What the car draws on a ground: the black corners, the hair line and the sign. */
    public static void over(Canvas c,String entry,float size,boolean dimmed){
        int save=c.save();c.scale(size/T,size/T);
        Path corner=new Path();corner.setFillType(Path.FillType.EVEN_ODD);corner.addRect(-1,-1,T+1,T+1,Path.Direction.CW);
        corner.addRoundRect(new RectF(0,0,T,T),12,12,Path.Direction.CW);c.drawPath(corner,fill(0xff000000));
        c.drawRoundRect(new RectF(.5f,.5f,T-.5f,T-.5f),11.5f,11.5f,line(0x18ffffff,1));
        if(signed(entry)){c.translate(BOX_AT,BOX_AT);sign(c,entry,dimmed?alpha(INK,DIM):INK);}
        c.restoreToCount(save);
    }
    public static Bitmap bitmap(String entry,int size,boolean dimmed){
        Bitmap b=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);draw(new Canvas(b),entry,size,dimmed);return b;
    }
    /** A mark of another maker, from the icon the car itself has, on a tile that is already drawn. */
    public static void icon(Canvas c,Bitmap icon,float size,boolean dimmed){
        if(icon==null||icon.isRecycled())return;
        float side=size*124/T,k=Math.min(side/icon.getWidth(),side/icon.getHeight()),w=icon.getWidth()*k,h=icon.getHeight()*k;
        Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);p.setAlpha(dimmed?77:255);
        c.drawBitmap(icon,null,new RectF((size-w)/2,(size-h)/2,(size+w)/2,(size+h)/2),p);
    }

    /** The real page has six pictures and goes round; the first six entries are its first page. An entry we do not know gets the last. */
    public static int background(String e){int k=e==null?0:known(e);return k>0?k:GROUNDS;}
    private static int known(String e){
        if(FM.equals(e)||GENIE.equals(e))return 1;
        if(AM.equals(e)||MELON.equals(e))return 2;
        if(DMB.equals(e)||NATURE.equals(e))return 3;
        if(BLUETOOTH.equals(e)||ANDROID_AUTO.equals(e))return 4;
        if(USB_MUSIC.equals(e)||CARPLAY.equals(e))return 5;
        return USB_VIDEO.equals(e)||STREAMING.equals(e)||DANPUNG.equals(e)?6:0;
    }

    // ---- tools
    private static Paint fill(int color){Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setColor(color);return p;}
    private static Paint line(int color,float width){
        Paint p=fill(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(width);p.setStrokeJoin(Paint.Join.ROUND);return p;
    }
    private static Paint round(int color,float width){Paint p=line(color,width);p.setStrokeCap(Paint.Cap.ROUND);return p;}
    private static int alpha(int color,float a){return color&0xffffff|Math.round((color>>>24)*a)<<24;}
    /** m x,y | l x,y | q 4 | c 6 | z, all numbers in a row. */
    private static Path path(String how,float... v){
        Path p=new Path();int i=0;
        for(int n=0;n<how.length();n++)switch(how.charAt(n)){
            case 'm':p.moveTo(v[i],v[i+1]);i+=2;break;
            case 'l':p.lineTo(v[i],v[i+1]);i+=2;break;
            case 'q':p.quadTo(v[i],v[i+1],v[i+2],v[i+3]);i+=4;break;
            case 'c':p.cubicTo(v[i],v[i+1],v[i+2],v[i+3],v[i+4],v[i+5]);i+=6;break;
            default:p.close();
        }
        if(i!=v.length)throw new IllegalArgumentException(how);
        return p;
    }
    /** A smooth line through points. */
    private static Path through(float... v){
        Path p=new Path();int n=v.length/2;p.moveTo(v[0],v[1]);
        for(int i=0;i+1<n;i++){
            int a=Math.max(0,i-1)*2,b=i*2,d=(i+1)*2,e=Math.min(n-1,i+2)*2;
            p.cubicTo(v[b]+(v[d]-v[a])/6,v[b+1]+(v[d+1]-v[a+1])/6,v[d]-(v[e]-v[b])/6,v[d+1]-(v[e+1]-v[b+1])/6,v[d],v[d+1]);
        }
        return p;
    }
    /** A soft spot: rx,ry are where it ends, turned by degrees. */
    private static void spot(Canvas c,float x,float y,float rx,float ry,float turn,int color){
        int save=c.save();c.translate(x,y);c.rotate(turn);c.scale(rx/100,ry/100);
        Paint p=fill(0xffffffff);p.setShader(new RadialGradient(0,0,100,new int[]{color,alpha(color,.78f),alpha(color,.28f),alpha(color,0)},new float[]{0,.35f,.7f,1},Shader.TileMode.CLAMP));
        c.drawCircle(0,0,100,p);c.restoreToCount(save);
    }
    private static void wash(Canvas c,float x0,float y0,float x1,float y1,int[] colors,float[] at){
        Paint p=fill(0xffffffff);p.setShader(new LinearGradient(x0,y0,x1,y1,colors,at,Shader.TileMode.CLAMP));c.drawRect(0,0,G,G,p);
    }
    /** Always the same scatter. */
    private static final class Dice{int s;Dice(int s){this.s=s;}float next(){s=s*1103515245+12345;return (s>>>8&0xffff)/65536f;}float in(float a,float b){return a+(b-a)*next();}}

    // ---- backgrounds
    private static void aurora(Canvas c){
        wash(c,40,0,0,G,new int[]{0xff317bc1,0xff2c6ca5,0xff1b4058,0xff131f30,0xff0d1626,0xff0b1524},new float[]{0,.25f,.5f,.66f,.85f,1});
        spot(c,150,60,130,260,-14,0xe028a4cc);
        spot(c,262,20,110,230,-20,0xd84c6cc6);
        spot(c,330,70,80,230,-20,0x902c62a8);
        spot(c,178,205,70,90,-20,0xd01a50a8);
        spot(c,160,270,120,150,-14,0x80136068);
        spot(c,255,225,44,130,-20,0xe066ccd0);
        spot(c,302,285,48,90,-8,0xf890d8aa);
        spot(c,358,150,34,140,-21,0xd0069080);
        spot(c,275,345,70,95,-16,0x9030747a);
        spot(c,240,390,90,90,-16,0x50164a4c);
        spot(c,392,20,60,120,-20,0xe0142668);
        // the night at the right and below
        spot(c,470,60,120,330,-12,0xf80a1034);
        spot(c,505,250,150,260,0,0xf00a1330);
        spot(c,30,420,210,150,10,0xa00c1526);
        Dice d=new Dice(7);
        // the two beams that carry the picture, then rays, leaning more to the right
        spot(c,128,60,10,110,-13,0x9040e0e8);spot(c,206,110,9,190,-20,0xb04ce8e0);spot(c,232,150,6,170,-21,0x9080f0e8);
        spot(c,188,150,22,120,-20,0x701c48b0);spot(c,286,110,18,170,-21,0x809098f4);
        for(int i=0;i<44;i++){
            float t=i/43f,x=70+t*265,top=d.in(-60,60),long_=d.in(100,210)*(t>.7f?1.5f-t*.72f:1),lean=-(10+t*13);
            int[] k={0x4c50e0dc,0x3060d8e8,0x34a0a8ff,0x4448e8b8,0x50204cb8};
            spot(c,x+(top+long_)*(.17f+t*.24f),top+long_*.9f,d.in(2.5f,6.5f),long_,lean,k[i%5]);
        }
        for(int i=0;i<9;i++)spot(c,338+i*7+d.in(-3,3),92+i*11,3.5f,d.in(46,86),-21,i%2==0?0x8020d0a0:0x6030e8a8);
        for(int i=0;i<10;i++)spot(c,165+i*12,300+d.in(0,60),5,d.in(70,120),-17,0x3030a878);
        spot(c,283,322,7,52,-10,0x90b8f0a8);spot(c,322,296,13,54,-6,0x80d0fcc8);spot(c,300,335,7,36,-8,0x80102838);
        float[] stars={382,47,452,55,424,30,475,88,420,121,438,125,438,153,472,182,408,92,176,197,211,258,146,289,156,277,114,332,53,340,23,431,63,385,88,402,153,420,34,421,180,354};
        for(int i=0;i<stars.length;i+=2)c.drawCircle(stars[i],stars[i+1],i%6==0?2.2f:1.5f,fill(i%6==0?0x90dce8f4:0x50b8c8dc));
    }
    private static void ridge(Canvas c){
        wash(c,0,0,G,60,new int[]{0xff203a7c,0xff2b407f,0xff48639a,0xff607aa4,0xff566a96},new float[]{0,.3f,.6f,.85f,1});
        spot(c,60,95,190,60,-4,0xd01c3670);spot(c,235,105,130,50,-14,0xd05e7cae);spot(c,335,50,60,60,0,0xc02c4c78);spot(c,390,22,60,26,20,0x808fa2bc);
        Dice d=new Dice(11);
        // the water: broad folds first, then long strokes that rise to the right
        for(int i=0;i<14;i++){
            float y=d.in(-10,135),x=d.in(-60,240);
            c.drawPath(path("mccc",x,y,x+50,y+12,x+90,y+6,x+130,y-6,x+160,y-15,x+200,y-12,x+230,y-22,x+250,y-29,x+262,y-46,x+268,y-60),round(i%3==0?0x34a8c0e4:i%3==1?0x44102058:0x2c587cb8,d.in(5,13)));
        }
        for(int i=0;i<70;i++){
            float x=d.in(-40,340),y=d.in(0,150),w=d.in(30,120);
            c.drawPath(path("mq",x,y,x+w*.5f,y+d.in(-10,8),x+w,y-w*.16f),round(i%3==0?0x28b0c4e8:i%3==1?0x40101c50:0x2888a0cc,d.in(1.2f,4)));
        }
        c.drawPath(through(250,108,300,96,350,92,384,70,392,40,372,18,340,10,316,22),round(0x30c0d0e0,7));c.drawPath(through(262,120,316,108,360,100,388,78),round(0x48b8c8dc,3));
        spot(c,490,20,60,40,0,0xc02a2a5c);
        // pale light on the left and the bright line above the hill
        spot(c,34,178,100,30,-4,0xf088b4d0);spot(c,170,140,130,20,-3,0xb08c98c0);
        for(int i=0;i<10;i++)c.drawPath(through(-5,150+i*4,80,140+i*3,170,130+i*2.4f,250,134+i*2,300,146+i*2),round(i%2==0?0x78b8c8e8:0x60485c94,1.8f));
        // the far hill, dark violet, its folds running down to the left
        float[] top={210,300,200,240,240,150,268,146,300,152,335,120,372,92,400,62,440,48,500,54};
        Path far=through(top);far.lineTo(500,300);far.close();
        Paint p=fill(0xffffffff);p.setShader(new LinearGradient(330,60,380,300,new int[]{0xff3a364e,0xff262242,0xff201e44,0xff222858},new float[]{0,.35f,.7f,1},Shader.TileMode.CLAMP));c.drawPath(far,p);
        c.drawPath(through(top),round(0x383c4470,12));
        for(int i=0;i<26;i++){
            float x=262+i*9.2f+d.in(-5,5),y=i<9?160-i*2:150-(i-9)*5.4f,h=d.in(50,130);y=Math.max(y,70)+d.in(0,26);
            c.drawPath(path("mc",x,y,x-4,y+h*.3f,x+16,y+h*.6f,x+d.in(-14,10),y+h),round(i%3==0?0x24705c6c:i%3==1?0x580c0a22:0x24505898,d.in(5,13)));
        }
        for(int i=0;i<44;i++){float x=d.in(246,480),y=d.in(120,275);c.drawPath(path("mq",x,y,x+14,y-d.in(2,8),x+d.in(18,40),y+d.in(-4,10)),round(i%3==0?0x305058a0:i%3==1?0x480c0a20:0x20806a78,d.in(1.6f,5)));}
        spot(c,262,170,34,46,0,0x70404a84);
        // the lit crest on the right
        c.drawPath(path("mccqz",396,4,412,20,440,26,470,46,440,52,420,48,398,62,404,34,396,4),fill(0x90a4a878));
        for(int i=0;i<18;i++){float o=d.in(-5,5);c.drawPath(through(398+i*2.6f,2+i*2.6f,412+i+o,28+i*2,390-i*2+o,56+i*2,372-i*3-o,86+i*3+o),round(i%3==0?0x80dcd890:i%3==1?0x607888a0:0x80463e4c,d.in(1.2f,3)));}
        c.drawPath(through(366,90,392,58,430,44,472,47,496,40),round(0x80c8c8a0,2.4f));c.drawPath(through(372,110,404,72,440,60,492,62),round(0x40807888,5));
        // the near hill: olive, brushed down to the right
        Path hill=through(-5,196,60,194,110,176,160,154,215,146,246,152,240,176,214,206,212,236,180,268,140,276,118,296,70,306,30,262,-5,232);hill.close();
        p=fill(0xffffffff);p.setShader(new LinearGradient(20,190,190,290,new int[]{0xff606658,0xff525436,0xff363636,0xff282434},new float[]{0,.34f,.66f,1},Shader.TileMode.CLAMP));c.drawPath(hill,p);
        for(int i=0;i<190;i++){
            float n=d.next(),x=d.in(-6,215),y=196-x*.22f+2+n*n*84,l=d.in(12,34);if(y>300-Math.max(0,x-130)*.6f)continue;
            c.drawPath(path("mq",x,y,x+l*.6f,y+l*.25f,x+l,y+l*.95f),round(i%4==0?0x88c4c45c:i%4==1?0x60808434:i%4==2?0xa01c1c2e:0x5098a070,d.in(1.1f,2.2f)));
        }
        spot(c,206,220,40,50,20,0x90201c34);
        // the pale slope at the left edge
        Path slope=through(-5,236,30,268,66,302,104,326,84,344,50,372,22,404,-5,424);slope.close();
        p=fill(0xffffffff);p.setShader(new LinearGradient(0,250,70,390,new int[]{0xff606c70,0xff607684,0xff6a88a8},null,Shader.TileMode.CLAMP));c.drawPath(slope,p);
        for(int i=0;i<70;i++){float x=d.in(-8,74),y=246+x*.8f+d.in(0,96);if(y>424-x*1.2f)continue;c.drawPath(path("mq",x,y,x+16,y+3,x+32,y+16),round(i%3==0?0x70c0ccb0:i%3==1?0x70303c4c:0x50a0b8cc,1.6f));}
        // the sea of sand: navy, lighter to the right and below
        Path sea=through(500,250,420,268,330,280,250,286,200,302,150,308,104,324,84,346,40,386,-5,426);sea.lineTo(-5,500);sea.lineTo(500,500);sea.close();
        p=fill(0xffffffff);p.setShader(new LinearGradient(130,310,400,500,new int[]{0xff1c1e4c,0xff1a2a64,0xff1a4292,0xff3878b8,0xff52a0cc},new float[]{0,.3f,.58f,.84f,1},Shader.TileMode.CLAMP));c.drawPath(sea,p);
        spot(c,470,296,130,50,-14,0xe01c3c84);spot(c,480,356,90,34,-18,0x901c58b0);spot(c,150,322,90,22,-4,0xc0201c40);spot(c,20,480,130,60,0,0xd0121536);spot(c,300,400,150,40,-12,0x60183c90);spot(c,480,450,110,100,-30,0xb056a6d2);
        c.drawPath(through(500,250,420,268,330,280,250,286,200,302),round(0x40222450,14));
        Path fold=through(64,308,110,290,140,276,190,280,214,282,190,300,164,312,110,316);fold.close();c.drawPath(fold,fill(0xd02a2c4c));c.drawPath(through(66,306,112,289,142,275,192,279,214,281),round(0x60707c90,2));
        Path[] grain={new Path(),new Path(),new Path(),new Path()};
        for(int i=0;i<1700;i++){ // grain, slanting; four colours, each drawn at once
            float n=d.next(),y=290+200*(float)Math.sqrt(n),x=d.in(0,490);if(y<430-x*.95f||y<304-(x-250)*.2f)continue;
            float l=d.in(2,7);Path g=grain[(y+x*.6f>650?0:2)+i%2];g.moveTo(x,y);g.lineTo(x+l,y-l*.5f);
        }
        int[] tone={0x5890d0f0,0x502060b0,0x685c84d8,0x880a0e34};for(int i=0;i<4;i++)c.drawPath(grain[i],line(tone[i],2.2f));
        for(int i=0;i<44;i++){float t=i/43f,x=492-t*160,y=318+t*176;c.drawLine(x+22,y+10,x-d.in(4,24),y-d.in(4,18),round(i%3==0?0x702058a8:0x585aa8d8,2.2f));}
    }
    private static void loops(Canvas c){
        wash(c,492,0,312,360,new int[]{0xffe5d9a3,0xffc3d5b0,0xff97cab3,0xff66c1be,0xff48bcc2},new float[]{0,.27f,.546f,.8f,1});
        // the big arc: thick and white at the left, a hair at its end
        float[] big={-3,109,30,82,70,54,120,28,180,12,240,8,300,16,360,42,405,80,440,130,460,185,467,240,465,300,455,370,438,430,414,492};
        taper(c,big,5.4f,1.6f,0xf5ffffff,0x90ffffff);
        taper(c,new float[]{494,124,440,144,376,162,300,178,230,188,170,191,130,188,108,176,108,164,124,158,150,163,190,184,230,220,270,266,300,318,320,380,327,440,328,494},1.6f,4.2f,0x80ffffff,0xf0ffffff);
        c.drawPath(through(-3,334,40,364,90,384,144,391,200,382,250,352,300,312,350,275,390,256,424,253,460,258,496,274),line(0x80ffffff,3.2f));
    }
    /** A line whose width and colour change along the way. */
    private static void taper(Canvas c,float[] v,float w0,float w1,int from,int to){
        int n=v.length/2-1;
        for(int i=0;i<n;i++){
            int a=Math.max(0,i-1)*2,b=i*2,d=(i+1)*2,e=Math.min(n,i+2)*2;Path p=new Path();p.moveTo(v[b],v[b+1]);
            p.cubicTo(v[b]+(v[d]-v[a])/6,v[b+1]+(v[d+1]-v[a+1])/6,v[d]-(v[e]-v[b])/6,v[d+1]-(v[e+1]-v[b+1])/6,v[d],v[d+1]);
            float t=(i+.5f)/n;c.drawPath(p,line(alpha(0xffffffff,((from>>>24)*(1-t)+(to>>>24)*t)/255),w0*(1-t)+w1*t));
        }
    }
    private static void rings(Canvas c){
        wash(c,492,0,328,411,new int[]{0xffedbae8,0xffceb8e7,0xffb0b6e6,0xff86b4e5,0xff72b1e4},new float[]{0,.2f,.41f,.7f,1});
        Paint faint=line(0x68ffffff,2.8f),white=line(0xe8ffffff,3.4f);
        c.drawCircle(120,405,173,fill(0x0cffffff));
        c.drawCircle(111,103,49,faint);c.drawCircle(301,231,122,faint);c.drawCircle(120,405,173,line(0x58ffffff,2.8f));
        c.drawPath(through(362,494,405,455,444,404,471,353),faint);
        c.drawPath(through(437,97,430,82,416,78,402,84,396,98,402,116,420,127,445,130,472,122,494,100),faint);
        c.drawLine(-2,214,159,53,line(0xd0ffffff,3));c.drawLine(70,493,294,267,line(0xd8ffffff,3));c.drawLine(329,288,494,127,line(0xf4ffffff,4));
        Path hook=new Path();hook.addArc(new RectF(101,326,217,442),-90,-270);hook.moveTo(217,384);hook.lineTo(217,40);
        hook.cubicTo(217,4,246,-24,281,-24);hook.cubicTo(316,-24,345,6,345,40);hook.cubicTo(345,60,337,74,325,86);hook.lineTo(193,216);c.drawPath(hook,white);
        c.drawPath(through(394,123,384,108,383,90,392,73,408,65,428,66,446,80,460,110,470,160,472,220,464,280,444,345,410,400,370,440,320,466,268,473,220,466,170,435,135,390,115,340,109,295,120,250,146,216),white);
    }
    private static void swoosh(Canvas c){
        int teal=0xff1693c9,sky=0xff38a2e6,sand=0xffd1c0a7;
        c.drawRect(0,0,G,G,fill(teal));Paint s=fill(sand);
        c.drawPath(path("mccccz",2,-2,60,120,110,195,170,262,214,310,262,344,313,353,282,300,214,205,190,130,170,64,176,20,204,-2),s);
        c.drawPath(path("mccllz",-2,232,18,330,110,448,226,450,274,450,308,430,340,390,413,494,-2,494),s);
        c.drawPath(path("mlclz",494,222,494,370,476,340,460,322,445,302,460,284),s);
        Path light=path("mllcccccz",264,-2,494,-2,494,224,470,272,452,300,424,322,396,342,366,366,340,390,366,340,430,240,430,150,430,86,396,36,346,36,320,36,304,42,296,54);
        c.drawPath(light,fill(sky));
        c.drawPath(path("mcclccz",296,54,306,38,324,36,346,36,392,36,416,70,424,98,312,199,302,206,298,197,294,182,284,134,270,98,296,54),fill(0xff247cb0));
        c.drawPath(path("mccllz",424,98,430,112,430,134,429,150,428,190,420,220,408,245,362,152,364,150),s);
    }
    private static void ribbon(Canvas c){
        c.drawRect(0,0,G,G,fill(0xffdabab3));int blue=0xff2161d1;
        c.drawPath(path("mlclllz",-2,192,110,28,115,20,121,18,128,20,128,150,160,246,-2,474),fill(0xff0555b7));
        c.drawPath(path("mlcclllllz",385,128,474,284,480,296,480,308,472,322,470,328,466,334,460,342,440,370,420,400,400,428,356,494,156,494),fill(blue));
        c.drawPath(path("mlccllllcz",262,136,350,114,368,110,384,114,387,136,390,156,382,176,370,194,340,240,310,282,279,320,230,329,206,334,188,320,192,288),fill(0xff144a9d));
        c.drawPath(path("mlcclcllclz",128,20,254,66,268,72,272,82,271,100,270,120,268,124,262,137,194,290,190,298,190,306,192,316,176,280,130,180,110,140,96,110,118,60,128,20),fill(blue));
    }

    // ---- signs, in a box of 148
    /** Only the lines, at the place of the canvas, 148 units wide. For another size scale the canvas. */
    public static void sign(Canvas c,String entry,int color){
        // One layer, so that lines that cross do not get darker when dimmed.
        int a=color>>>24,save=c.save();if(a<255){c.saveLayerAlpha(new RectF(0,0,148,148),a,Canvas.ALL_SAVE_FLAG);color|=0xff000000;}
        Paint l=line(color,5),r=round(color,5),f=fill(color);
        if(FM.equals(entry)||AM.equals(entry)){
            c.drawRoundRect(new RectF(21.5f,48.5f,127.5f,120.2f),5.5f,5.5f,l);
            c.drawPath(path("mlql",21.5f,54,21.5f,43.6f,21.5f,37.6f,28,36.8f,115.3f,26.4f),r);
            letters(c,FM.equals(entry),f);
        }else if(DMB.equals(entry)){
            c.drawRoundRect(new RectF(20.3f,49.6f,126.7f,120.3f),5.5f,5.5f,l);
            c.drawPath(path("mlml",43.8f,26.8f,61.4f,48,102.2f,26.8f,84.6f,48),r);
        }else if(BLUETOOTH.equals(entry)){
            Path p=new Path();p.moveTo(112.4f,74);p.lineTo(112.4f,55.3f);p.arcTo(new RectF(28.6f,13.4f,112.4f,97.2f),0,-180,false);p.lineTo(28.6f,92.6f);
            p.arcTo(new RectF(28.6f,50.7f,112.4f,134.5f),180,-106,false);c.drawPath(p,l);
            c.drawPath(path("mlllll",53.4f,60.4f,87.8f,89,69.6f,104.6f,69.6f,43.3f,87.8f,58.6f,53.4f,88),l);
            note(c,0,0,l,f);
        }else if(USB_MUSIC.equals(entry)||USB_VIDEO.equals(entry)){
            c.drawPath(path("mlqlqlz",37.4f,44.4f,37.4f,132,37.4f,137.6f,43,137.6f,105,137.6f,110.6f,137.6f,110.6f,132,110.6f,44.4f),miter(color));
            c.drawPath(path("mlll",46.5f,44.4f,46.5f,12.4f,101.5f,12.4f,101.5f,44.4f),miter(color));
            c.drawRect(59,22.8f,69,32.8f,f);c.drawRect(79,22.8f,89,32.8f,f);
            if(USB_MUSIC.equals(entry))note(c,-33,-17.2f,l,f);else c.drawPath(path("mllz",64.3f,75.2f,64.3f,102.3f,86.6f,88.8f),l);
        }else if(NATURE.equals(entry)){
            c.drawPath(path("mqcc",107.4f,76.4f,119.5f,56,121,21.4f,60,30,30,64,38,107.4f,53,109.6f,68,107,82.6f,100.6f),miter(color));
            c.drawPath(path("mc",26.8f,120.8f,40,99,72,70,93.8f,51.4f),r);
            note(c,-14,0,l,f);
        }else if(ANDROID_AUTO.equals(entry)){
            Paint j=line(color,7);j.setStyle(Paint.Style.FILL_AND_STROKE);
            c.drawPath(path("mllllllz",74,30.5f,114.4f,100.6f,102,100.6f,74,51.6f,46,100.6f,33.6f,100.6f,74,30.5f),j);
            j.setStrokeWidth(5);c.drawPath(path("mlllz",74,66,99.2f,116,74,103.6f,48.8f,116),j);
        }else if(CARPLAY.equals(entry)){
            c.drawArc(new RectF(28.6f,23.6f,129.4f,124.4f),36,288,false,round(color,7.8f));
            Paint j=line(color,3);j.setStyle(Paint.Style.FILL_AND_STROKE);c.drawPath(path("mllz",64.6f,53.6f,64.6f,94.4f,99.4f,74),j);
        }else if(STREAMING.equals(entry)){
            c.drawCircle(74,74,33,line(color,5.2f));
            c.drawPath(path("mllz",68.3f,63,68.3f,85,88,74),line(color,4.8f));
            Paint b=line(color,5);b.setStrokeCap(Paint.Cap.BUTT);
            RectF near=new RectF(74-51.3f,74-51.3f,74+51.3f,74+51.3f),far=new RectF(5,5,143,143);
            c.drawArc(near,141,78,false,b);c.drawArc(near,-39,78,false,b);c.drawArc(far,138.5f,83,false,b);c.drawArc(far,-41.5f,83,false,b);
        }else if(GENIE.equals(entry)){
            // the word of the bar, 1.91 times as large
            c.translate(10-27*1.91f,43-17*1.92f);c.scale(1.91f,1.92f);genie(c,color&0xff000000|GENIE_BLUE&0xffffff);
        }else if(MELON.equals(entry)){
            int green=color&0xff000000|MELON_GREEN&0xffffff;
            c.drawCircle(65.5f,90,33.5f,line(green,26));c.drawCircle(112,29,17.25f,fill(green));
        }else if(DANPUNG.equals(entry)){
            c.drawPath(path("mlllllllllllllllllllllz",74,17,84,37,98,31,94,60,107,47,112,58,127,55,121,73,129,79,98,103,101,113,74,109,47,113,50,103,19,79,27,73,21,55,36,58,41,47,54,60,50,31,64,37),l);
            c.drawLine(74,84,74,131,r);
        }
        c.restoreToCount(save);
    }
    /** "FM" or "AM" as they stand in the sign of 148. */
    private static void letters(Canvas c,boolean fm,Paint f){
        float m;
        if(fm){m=68.4f;c.drawPath(path("mlllllllllz",45.9f,99.2f,45.9f,69,64.2f,69,64.2f,73.6f,51.3f,73.6f,51.3f,81.9f,63.2f,81.9f,63.2f,86.4f,51.3f,86.4f,51.3f,99.2f),f);}
        else{m=75.4f;Path A=path("mlllllllzmllz",42.1f,99.2f,54,69,60,69,71.6f,99.2f,65.9f,99.2f,63.4f,92.2f,50.4f,92.2f,47.8f,99.2f,56.9f,73.8f,61.8f,87.7f,52,87.7f);A.setFillType(Path.FillType.EVEN_ODD);c.drawPath(A,f);}
        c.drawPath(path("mllllllllllllz",m,99.2f,m,69,m+8.2f,69,m+15.9f,90.6f,m+23.6f,69,m+31.8f,69,m+31.8f,99.2f,m+26.6f,99.2f,m+26.6f,77,m+18.3f,99.2f,m+13.5f,99.2f,m+5.2f,77,m+5.2f,99.2f),f);
    }
    /** The word "genie" in round lines, where it stands in a bar sign of 120x66. */
    private static void genie(Canvas c,int color){
        Paint r=round(color,4.2f);
        c.drawRoundRect(new RectF(29.2f,25.6f,37.9f,39.4f),4.35f,4.35f,r);
        c.drawPath(path("mlqq",37.9f,26,37.9f,42.2f,37.9f,46.4f,33.6f,46.4f,31.3f,46.4f,30,45.1f),r);
        for(int i=0;i<2;i++){
            float l=i==0?45.1f:84.1f,e=l+7.8f;
            c.drawPath(path("mllclc",l,32.3f,e,32.3f,e,29.8f,e,24.2f,l,24.2f,l,29.8f,l,35.2f,l,40.8f,e,40.8f,e-.2f,36.9f),r);
        }
        c.drawPath(path("mlcl",60.1f,39.5f,60.1f,29.9f,60.1f,24.2f,68.4f,24.2f,68.4f,29.9f,68.4f,39.5f),r);
        c.drawLine(76,25.8f,76,39.5f,r);c.drawCircle(76,19.5f,2.6f,fill(color));
    }

    // ---- signs of the bar, in a box of 120x66
    /** A source in the bar. behind: the colour under it, for what is cut out of the sign. */
    public static void tab(Canvas c,String entry,int color,int behind){
        Paint f=fill(color),b=fill(behind);
        if(FM.equals(entry)||AM.equals(entry)){
            c.drawRoundRect(new RectF(38,24,82,54),1.6f,1.6f,f);
            c.drawPath(path("mlql",42.5f,22,42.5f,19.6f,42.5f,17.9f,44.2f,17.7f,80.4f,13.4f),round(color,3.1f));
            int save=c.save();boolean fm=FM.equals(entry);
            c.translate(60-(fm?73.05f:74.65f)*.364f,33.6f-69*.364f);c.scale(.364f,.364f);letters(c,fm,b);c.restoreToCount(save);
        }else if(DMB.equals(entry)){
            c.drawRoundRect(new RectF(39.5f,23.5f,80.5f,50.5f),1.2f,1.2f,miter(color,3));c.drawRect(43,27,77,47,f);
            c.drawLine(50,16.2f,52.9f,22,line(color,3));c.drawLine(72.4f,16.2f,69.6f,22,line(color,3));
        }else if(BLUETOOTH.equals(entry)){
            c.drawRoundRect(new RectF(38.8f,10,72.8f,56),17,17,f);
            c.drawPath(path("mlllll",49.6f,26.4f,62.8f,39.4f,56,46.4f,56,18.6f,62.8f,25.6f,49.6f,39.6f),miter(behind,2.1f));
            tabNote(c,0,0,color,behind);
        }else if(USB_MUSIC.equals(entry)||USB_VIDEO.equals(entry)){
            c.drawRoundRect(new RectF(49.8f,9,71.2f,17.8f),1.4f,1.4f,f);c.drawRect(55,11,57,15,b);c.drawRect(65,11,67,15,b);
            c.drawPath(path("mlqlqlz",45,20.6f,45,53.6f,45,56.6f,48,56.6f,72,56.6f,75,56.6f,75,53.6f,75,20.6f),f);
            if(USB_MUSIC.equals(entry)){
                c.drawPath(path("mlllz",55.6f,32,67,30.1f,67,33.8f,55.6f,35.8f),b);c.drawRect(55.6f,32,57,44,b);c.drawRect(65.6f,30.2f,67,42,b);
                c.drawOval(new RectF(51.4f,41.6f,57,46.2f),b);c.drawOval(new RectF(61.6f,39.6f,67,43.8f),b);
            }else c.drawPath(path("mllz",55,31.6f,55,45.8f,67.2f,38.5f),b);
        }else if(NATURE.equals(entry)){
            c.drawPath(path("mlcccccz",82.2f,10.6f,68,10.2f,57,11,49.5f,15.5f,44.6f,22.5f,40.4f,28.6f,38.4f,35.6f,38.4f,43.4f,40,45.4f,46,45.8f,52,45.6f,
                    61,45.2f,67,41.5f,72,36.5f,79.5f,29,83,21.5f,82.2f,10.6f),f);
            c.drawPath(path("mllllz",41,44.6f,45.4f,46.2f,41.6f,49.6f,39.6f,52.2f,38.6f,51.2f),f);
            c.drawPath(path("mcc",71,16.6f,62,21.5f,56,25.5f,51.5f,30,46,35.6f,41.6f,41,37.6f,45.4f),line(behind,2.3f));c.drawRect(54,18.6f,56,26.5f,b);
            tabNote(c,-.4f,-1.6f,color,behind);
        }else if(ANDROID_AUTO.equals(entry)){
            Paint j=line(color,1.6f);j.setStyle(Paint.Style.FILL_AND_STROKE);
            c.drawPath(path("mlllllz",60,12.8f,79.2f,44.6f,72.9f,46.1f,60,25.3f,47.1f,46.1f,40.8f,44.6f),j);
            c.drawPath(path("mlllz",60,29.3f,71.9f,52.1f,60,47.6f,48.1f,52.1f),j);
        }else if(CARPLAY.equals(entry)){
            c.drawArc(new RectF(41.15f,12.65f,82.35f,53.85f),32,296,false,round(color,3));
            Paint j=line(color,1);j.setStyle(Paint.Style.FILL_AND_STROKE);c.drawPath(path("mllz",56,25,56,41,72,33),j);
        }else if(STREAMING.equals(entry)){
            int save=c.save();c.translate(60-74*.36f,33-74*.36f);c.scale(.36f,.36f);
            c.drawCircle(74,74,33,line(color,7));c.drawPath(path("mllz",66,60,66,88,90,74),f);
            Paint a=line(color,7);a.setStrokeCap(Paint.Cap.BUTT);RectF near=new RectF(74-51.3f,74-51.3f,74+51.3f,74+51.3f);
            c.drawArc(near,141,78,false,a);c.drawArc(near,-39,78,false,a);c.restoreToCount(save);
        }else if(GENIE.equals(entry))genie(c,color==TAB?GENIE_BLUE:color);   // their own colours, but for the pressed one
        else if(MELON.equals(entry)){int k=color==TAB?MELON_GREEN:color;c.drawCircle(56.5f,39,13.4f,line(k,10.2f));c.drawCircle(75,15,7,fill(k));}
        else if(DANPUNG.equals(entry)){int save=c.save();c.translate(60-74*.36f,33-74*.36f);c.scale(.36f,.36f);sign(c,entry,color);c.restoreToCount(save);}
    }
    /** The note at the right of the bluetooth and the nature sign, with room cut around it. */
    private static void tabNote(Canvas c,float x,float y,int color,int behind){
        int save=c.save();c.translate(x,y);Paint f=fill(color),b=fill(behind);
        c.drawRect(70.4f,28.2f,76,48,b);c.drawPath(path("mlcl",72,30.4f,75.6f,32.6f,79.6f,36,82.2f,40,82.4f,45.4f,82.4f,48),line(behind,5.4f));
        c.drawOval(new RectF(61.4f,43.8f,77,58.6f),b);
        c.drawRect(71.9f,32,74.2f,50,f);
        c.drawPath(path("mlcllclz",71.9f,31.8f,74.6f,32.8f,77.6f,35,79.8f,39,80.9f,45,79.5f,45.2f,78.6f,41.4f,76.6f,39,74.2f,37.6f,74.2f,38,71.9f,38),f);
        c.drawOval(new RectF(63.6f,46,75.1f,56.5f),f);
        c.restoreToCount(save);
    }
    private static Paint miter(int color,float width){Paint p=line(color,width);p.setStrokeJoin(Paint.Join.MITER);return p;}
    private static Paint miter(int color){Paint p=line(color,5);p.setStrokeJoin(Paint.Join.MITER);return p;}
    private static void note(Canvas c,float x,float y,Paint l,Paint f){
        c.drawOval(new RectF(91.4f+x,117.4f+y,111.6f+x,136.2f+y),l);
        c.drawPath(path("mlllllz",109.1f+x,126.8f+y,109.1f+x,82.6f+y,114.8f+x,80.6f+y,127.6f+x,99.4f+y,123.2f+x,102.6f+y,114.1f+x,89.6f+y),f);
        c.drawRect(109.1f+x,88+y,114.1f+x,126.8f+y,f);
    }

    // ---- the page around the tiles, in pixels of 1920x720
    /** The blue button, 120x66 from x,y; its sign is a box of records with a note cut out. */
    public static void mediaButton(Canvas c,float x,float y){
        int save=c.save();c.translate(x,y);c.drawRoundRect(new RectF(0,0,120,66),33,33,fill(BLUE));mediaSign(c,INK,BLUE);c.restoreToCount(save);
    }
    public static void mediaSign(Canvas c,int color,int behind){
        Paint f=fill(color),b=fill(behind);
        c.drawPath(path("mlqlqlllqlqlz",38,26,44.2f,12.4f,44.8f,11,46.2f,11,73.8f,11,75.2f,11,75.8f,12.4f,82,26,78,26,78,21,75.4f,13,74,13,46,13,44.6f,13,42,21,42,26),f);
        c.drawPath(path("mlllz",46,18,46.2f,15,73.8f,15,74,18),f);c.drawPath(path("mllllz",44,26,44,21,45,20,75,20,76,26),f);c.drawRect(75,20.6f,76,26,f);
        c.drawRoundRect(new RectF(38,28,82,55),1.2f,1.2f,f);c.drawRect(38,28,82,31,f);
        c.drawPath(path("mlllllz",54,48.5f,54,34.6f,67,32,67,45.8f,65,45.8f,65,36.6f),b);c.drawPath(path("mlllllz",54,48.5f,54,34.6f,67,32,67,36.2f,56,38.8f,56,48.5f),b);
        // the hole between the stems
        c.drawPath(path("mlllz",56,39,65,36.4f,65,43,56,46),f);
        c.drawOval(new RectF(48,45.8f,56,51.2f),b);c.drawOval(new RectF(60,43,67,49),b);
    }
    /** What the bar shows when nothing plays: a box of 90 with a play sign, from x,y. */
    public static void offBox(Canvas c,float x,float y){
        int save=c.save();c.translate(x,y);c.drawRect(0,0,90,90,fill(BOX));Paint e=fill(BOX_LINE);c.drawRect(0,0,90,1,e);c.drawRect(0,0,1,90,e);c.drawRect(89,0,90,90,e);
        c.drawRoundRect(new RectF(19.5f,18.5f,71.5f,70.5f),2.8f,2.8f,line(INK,3));c.drawPath(path("mllz",36.4f,31.6f,36.4f,57.5f,57.3f,44.5f),line(INK,3));c.restoreToCount(save);
    }
    /** Back, home and menu with their middles at x; the bar is 630..720. */
    public static void back(Canvas c,float x){back(c,x,INK);}
    public static void home(Canvas c,float x){home(c,x,INK);}
    public static void menu(Canvas c,float x){menu(c,x,INK);}
    /** A pressed key of the real ccNC: the same sign at 60 %, nothing behind it (co_btn_back_p and its like). */
    public static final int INK_PRESSED=0x99d1d1d1;
    public static void back(Canvas c,float x,int ink){c.drawPath(path("mll",x+8,662.8f,x-7.5f,675,x+8,687.2f),round(ink,3.2f));}
    public static void home(Canvas c,float x,int ink){c.drawPath(path("mllllz",x-13.5f,687.4f,x-13.5f,673.6f,x,662.8f,x+13.5f,673.6f,x+13.5f,687.4f),line(ink,3));}
    public static void menu(Canvas c,float x,int ink){Paint f=fill(ink);for(int i=0;i<3;i++)c.drawRect(x-15,662+i*11,x+15,665+i*11,f);}

    public static void search(Canvas c){c.drawCircle(63,43.4f,11.2f,line(INK,4));c.drawLine(71.4f,52,81.8f,62.6f,round(INK,3.8f));}
    /** The grip of the shade at the top, 870..1050. */
    public static void handle(Canvas c,float middle){c.drawRoundRect(new RectF(middle-90,10,middle+90,16),3,3,fill(HANDLE));}
    /** No phone connected, 1674..1713 x 28..65; x is its left end. */
    public static void noPhone(Canvas c,float x){
        int save=c.save();c.translate(x-1674,0);Paint l=line(INK,2.1f);
        c.drawArc(new RectF(1674.9f,29,1705.9f,60.6f),94,260,false,l);c.drawLine(1681.4f,56,1701.4f,34.6f,l);
        c.drawPath(path("mlqqlz",1693.2f,51.9f,1698.6f,51.9f,1702,51.9f,1702,54.7f,1702,57.6f,1698.6f,57.6f,1693.2f,57.6f),line(INK,2.2f));
        c.drawPath(path("mlqqlz",1693.2f,57.6f,1699.4f,57.6f,1702.6f,57.6f,1702.6f,60.8f,1702.6f,63.9f,1699.4f,63.9f,1693.2f,63.9f),line(INK,2.2f));
        c.drawLine(1693.2f,51,1693.2f,64.8f,line(INK,2.4f));
        c.drawArc(new RectF(1701,45.8f,1712,57.8f),-140,230,false,l);c.drawArc(new RectF(1702.4f,49.4f,1709,54.6f),-90,200,false,line(INK,1.7f));
        c.restoreToCount(save);
    }
    public static void pages(Canvas c,float middle,int count,int at){
        float x=middle-(count*46-10)/2f;for(int i=0;i<count;i++)c.drawRoundRect(new RectF(x+i*46,578,x+i*46+36,584),3,3,fill(i==at?MARK_ON:MARK_OFF));
    }
    /** The line between the blue button and what was heard last, 706..709 x 650..701: white at 12 of 100 on the bar's middle. */
    public static void separator(Canvas c){c.drawRect(706,650,709,701,fill(SEPARATOR));}
    /** The dot under the source that plays; x is the middle of its sign. */
    public static void playingDot(Canvas c,float x){c.drawCircle(x,709,3,fill(DOT));}
    /** The bar's ground up to right, with the darker middle from 512 to end (1383, or less when the climate bar is open). */
    public static void bar(Canvas c,float right,float end){
        c.drawRect(0,630,right,720,fill(BAR));c.drawRoundRect(new RectF(512,631,end,720),45,45,fill(BAR_MIDDLE));c.drawRect(0,630,right,631,fill(BAR_LINE));
    }
}
