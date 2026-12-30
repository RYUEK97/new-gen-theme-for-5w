/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

/**
 * Where things stand on the media home (1920 x 720), by the width that is free at the left: 1920, 1844 beside the climate bar,
 * and less where the card is open. The first tile begins at 44, the last ends 44 before the end of that width.
 */
final class MediaHomePlaces {
    static final int SIDE=272,LEFT=44,TOP=94,NAME=418,LINE=38,ROOM=250,DOTS=578,BAR=630,SIX=1844,FULL=1920;
    /** The small lines under a name: the middle of the first, and how far below the second stands. */
    static final int SMALL=494,SMALL_STEP=42;
    /** What a finger can press; tiles are TILE + number, the tabs of what was heard last RECENT + number. */
    static final int NONE=0,BACK=1,HOME=2,MENU=3,PLAYING=4,TILE=100,RECENT=1000;
    /** How far a finger has to pull for the next page, and what it may move without that. */
    static final int PULL=100,STILL=24;
    static final long SLIDE_MS=250;
    static final int TABS=5;
    private MediaHomePlaces(){}

    static int each(int width){return width>=SIX?6:4;}
    static int step(int width){return (width-360)/(each(width)-1);}
    static int pages(int count,int width){return Math.max(1,(count+each(width)-1)/each(width));}
    /** Left end of a tile on its own page. */
    static int left(int slot,int width){return LEFT+slot*step(width);}
    static float middle(int width){return width/2;}
    static float dot(int i,int pages,int width){return middle(width)-(pages*46-10)/2f+i*46;}
    /** The page after a finger has pulled by dx. */
    static int settle(int page,int pages,float dx){return Math.max(0,Math.min(pages-1,dx<=-PULL?page+1:dx>=PULL?page-1:page));}
    /** Beyond the first and the last page nothing follows the finger. */
    static float pull(int page,int pages,float dx){return page==0&&dx>0||page>=pages-1&&dx<0?0:dx;}
    /** The tile under a finger on a page that stands still, picture and name, or -1. */
    static int tile(float x,float y,int width,int page,int count){
        if(y<TOP||y>=NAME+LINE+20)return -1;
        for(int i=0;i<each(width);i++){int n=page*each(width)+i,l=left(i,width);if(n<count&&x>=l&&x<l+SIDE)return n;}
        return -1;
    }
    /** The dark field of the bar with the blue button, and the tabs beside it. */
    static final int FIELD=512,PILL=120,TAB=120,TAB_GAP=40,PLAYING_LEFT=1448;
    static int field(int strip){return 1383-(strip>0?23:0);}
    static int pill(int tabs){return tabs>0?550:926;}
    static float tab(int i,int tabs){return 1045-(tabs*TAB+(tabs-1)*TAB_GAP)/2f+i*(TAB+TAB_GAP);}
    static int bar(float x,float y,int tabs,int strip){
        if(y<BAR)return NONE;
        if(x>=5&&x<155)return BACK;
        if(x>=160&&x<310)return HOME;
        if(x>=312&&x<462)return MENU;
        if(x>=PLAYING_LEFT-strip&&x<FULL-strip)return PLAYING;
        for(int i=0;i<tabs;i++){float l=tab(i,tabs);if(x>=l-TAB_GAP/2f&&x<l+TAB+TAB_GAP/2f)return RECENT+i;}
        return NONE;
    }







    static final int[] FIRST={2,4,22,54,49,50};
    static final int[][] STOCK_FIRST={{2,22,54,49,50,4},{2,4,22,54,49,50}};
    static int[] order(int[] modes){
        int n=modes.length;int[] out=new int[n];for(int i=0;i<n;i++)out[i]=i;
        int six=0;while(six<n&&six<FIRST.length&&in(FIRST,modes[six])>=0)six++;
        for(int i=six;i<n;i++)if(in(FIRST,modes[i])>=0)return out;
        if(six<2)return out;
        boolean stock=false;
        for(int[] known:STOCK_FIRST){
            int k=0;boolean yes=true;
            for(int m:known)if(in(modes,m)>=0)yes&=k<six&&modes[k++]==m;
            stock|=yes&&k==six;
        }
        if(!stock)return out;
        int k=0;for(int m:FIRST){int at=in(modes,m);if(at>=0)out[k++]=at;}
        return out;
    }
    private static int in(int[] all,int one){for(int i=0;i<all.length;i++)if(all[i]==one)return i;return -1;}
    /** What was heard last, the newest first: each once, only what has a tile that can be started, at most five. */
    static int[] recent(int[] stack,int[] usable){
        int[] out=new int[TABS];int n=0;
        for(int i=stack==null?-1:stack.length-1;i>=0&&n<TABS;i--){
            boolean can=false,had=false;
            for(int u:usable)can|=u==stack[i];
            for(int k=0;k<n;k++)had|=out[k]==stack[i];
            if(can&&!had)out[n++]=stack[i];
        }
        return java.util.Arrays.copyOf(out,n);
    }
}
