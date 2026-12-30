/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;



















public final class MapCardRule {
    private MapCardRule(){}
    /** The engine draws this size whatever it is told. */
    public static final int BUFFER_W=640,BUFFER_H=720;

    public static final int CARD_W=456,CARD_H=520,ROW=64,BUTTON=50,BUTTON_RIGHT=8;

    public static final int[] NAME={170,642,528,712},CHARGER={587,678};
    /** The engine's letters are drawn for 640 x 720; on the card they are this much of their size. */
    /** Letters further apart than this are not one name. */
    public static final int GAP=34;
    public static final float NAME_ZOOM=0.66f;
    /** The name of the car's place written by the card itself: the engine's letters are 36 in its picture. */
    public static final int PLACE_SIZE=24;

    public static final int WAIT=0,AGAIN=1,GIVE_UP=2;
    public static final long FIRST_MS=2500,STILL_MS=20000,SIGN_MS=700;
    public static final int TRIES=2;
    /** given: the surface is with the engine. frames: pictures since. sinceGiven, sinceFrame: ms. again: how often it was asked anew. */
    public static int watch(boolean given,int frames,long sinceGiven,long sinceFrame,int again){
        if(!given)return again<TRIES && sinceGiven>=FIRST_MS?AGAIN:sinceGiven>=FIRST_MS?GIVE_UP:WAIT;
        if(frames==0)return sinceGiven<FIRST_MS?WAIT:again<TRIES?AGAIN:GIVE_UP;
        return sinceFrame<STILL_MS?WAIT:again<TRIES?AGAIN:GIVE_UP;
    }
    /**
     * Where a tap goes. Null: the navigation is opened. Else the point in the engine's picture that is pressed, as the stock
     * split passes its touches on: its charger search under our button; and, with the navigation's map in front, the map
     * itself (the engine changes the small map's view then, as its own hint says). The row beside the button opens the navigation.
     */
    public static int[] tap(float x,float y,int w,int h,boolean live,boolean mapInFront){
        if(!live || w<=0 || h<=0)return null;
        float k=h/(float)CARD_H,top=h-ROW*k;
        if(y<top)return mapInFront?new int[]{Math.round(x*BUFFER_W/w),Math.round(y*BUFFER_H/h)}:null;
        float right=w-BUTTON_RIGHT*k,left=right-BUTTON*k;
        if(x>=left-6*k && x<=w)return new int[]{CHARGER[0],CHARGER[1]};
        return null;
    }

    /** Letters taken out of a tile: how strong each point is written, cut to the letters' own box. */
    public static final class Writing {
        public final byte[] alpha;public final int width,height;public final boolean day;
        Writing(byte[] alpha,int width,int height,boolean day){this.alpha=alpha;this.width=width;this.height=height;this.day=day;}
    }
    private static int lum(int p){return (((p>>16)&255)*299+((p>>8)&255)*587+(p&255)*114)/1000;}
    /**
     * A tile of the engine is one flat tone with letters much darker (day) or much lighter (night). Null: this is no tile (the
     * map shows through there: many tones), or nothing is written on it.
     */
    public static Writing writing(int[] px,int w,int h){
        if(px==null || w<=0 || h<=0 || px.length<w*h)return null;
        int[] hist=new int[256];
        for(int i=0;i<w*h;i++)hist[lum(px[i])]++;
        int ground=0;for(int i=1;i<256;i++)if(hist[i]>hist[ground])ground=i;
        // the tile's own tone: most points lie within a narrow band around the commonest one
        int near=0;for(int i=Math.max(0,ground-14);i<=Math.min(255,ground+14);i++)near+=hist[i];
        if(near*100<w*h*62)return null;
        boolean day=ground>=128;
        byte[] a=new byte[w*h];int x0=w,y0=h,x1=-1,y1=-1,strong=0;
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){
            int l=lum(px[y*w+x]),d=day?ground-l:l-ground;
            int v=d<=36?0:d>=110?255:(d-36)*255/74;
            a[y*w+x]=(byte)v;
            if(v>=128){strong++;if(x<x0)x0=x;if(x>x1)x1=x;if(y<y0)y0=y;if(y>y1)y1=y;}
        }
        if(strong*1000<w*h*8 || strong*100>w*h*38 || x1-x0<6 || y1-y0<8)return null;
        // One run of letters: columns with writing, joined over gaps of a letter's width; the run with the most writing stays
        // (a tile's own edge or a sign at its end is no part of the name).
        int[] col=new int[w];
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((a[y*w+x]&255)>=128)col[x]++;
        int best0=x0,best1=x1,bestSum=-1,run0=-1,sum=0,last=-1;
        for(int x=0;x<=w;x++){
            boolean on=x<w && col[x]>0;
            if(on){if(run0<0){run0=x;sum=0;}sum+=col[x];last=x;}
            else if(run0>=0 && (x==w || x-last>GAP)){if(sum>bestSum){bestSum=sum;best0=run0;best1=last;}run0=-1;}
        }
        x0=best0;x1=best1;y0=h;y1=-1;
        for(int y=0;y<h;y++)for(int x=x0;x<=x1;x++)if((a[y*w+x]&255)>=128){if(y<y0)y0=y;if(y>y1)y1=y;}
        if(x1-x0<6 || y1-y0<8)return null;
        x0=Math.max(0,x0-2);y0=Math.max(0,y0-2);x1=Math.min(w-1,x1+2);y1=Math.min(h-1,y1+2);
        int cw=x1-x0+1,ch=y1-y0+1;byte[] cut=new byte[cw*ch];
        for(int y=0;y<ch;y++)System.arraycopy(a,(y0+y)*w+x0,cut,y*cw,cw);
        return new Writing(cut,cw,ch,day);
    }






    public static final int NONE=0,WINDOW=1,OVER_PAGE=2,PAGE=3;
    public static int aside(boolean look,boolean mapInFront,boolean moved,boolean busy,boolean widgetOpen,boolean ourCard,boolean mapPage){
        if(!look || !mapInFront || !moved || busy)return NONE;
        if(!widgetOpen)return WINDOW;
        if(!ourCard)return NONE;   // the stock's own page fills the panel: rule 5
        return mapPage?PAGE:OVER_PAGE;
    }
    /** Between two presses of the widget's handle by us. */
    public static final long TOGGLE_MS=2000;
    /** The closed widget is opened once for each time the map is moved. tried: already in this time. since: ms since our last press. */
    public static boolean opens(int want,boolean tried,long since){return want==WINDOW && !tried && since>=TOGGLE_MS;}
    /** Back at the car: only a widget we opened ourselves is folded, with the map still in front and nothing else in the card. */
    public static boolean folds(boolean opened,boolean open,boolean busy,boolean mapInFront,long since){return opened && open && !busy && mapInFront && since>=TOGGLE_MS;}
    /** What the navigation says about its screen: only the plain moved map counts (not the map of an indoor car park). */
    public static final class Moved {
        private boolean moved;private long heard,time;
        public void said(String kind,long time,long now){
            if(time!=0 && time<this.time && now>=heard && now-heard<MapStrip.TRUST_MS)return;
            moved="moved".equals(kind);this.time=time;heard=now;
        }
        public boolean now(long now){return moved && now>=heard && now-heard<MapStrip.TRUST_MS;}
    }
}
