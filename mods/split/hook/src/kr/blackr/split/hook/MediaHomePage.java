/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import java.util.ArrayList;
import java.util.List;

/**
 * The media home: one view over the whole window of the stock's media window. Black ground, "미디어", the clock, the tiles in pages,
 * the page marks and the bar at the bottom. It draws what the stock's cells say and gives every press on (Host); nothing is started
 * here. Nothing runs by itself except the 250 ms of a page that slides.
 */
final class MediaHomePage extends View {
    interface Host {
        void open(MediaHomeGrid.Entry entry);
        /** Long on a tile, or the menu button: the stock's page for moving the icons. */
        void arrange(MediaHomeGrid.Entry entry);
        void back();
        void home();
        void failed(Throwable why);
    }
    /** What plays, as the bar shows it. title null: nothing is known yet. part: how much is over, below 0 when it is not known. */
    static final class Playing {
        boolean off;String title,second;Bitmap art;float part=-1;int mode=-1;
        /** As the stock said them: the station or the piece, and who plays it. For the small lines under the tile of what plays. */
        String first,then;
    }

    private final Host host;private final Handler ui;private final MediaHomePictures pictures;
    private final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG),pen=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Typeface regular,strong;private final Rect ink=new Rect();private final RectF box=new RectF();
    private List<MediaHomeGrid.Entry> entries=new ArrayList<MediaHomeGrid.Entry>();private String[][] names=new String[0][];
    private int width=MediaHomePlaces.FULL,strip,margin,page;
    private String clock="",half="";
    private Playing playing=new Playing();private int[] recent=new int[0];
    /** While a finger pulls, and while the page slides to its place: how far right of its place everything stands. */
    private float shift,from;private long since;private boolean sliding;
    private int down=MediaHomePlaces.NONE;private float downX,downY;private boolean pulls,longDone;private long pressedAt=-1000;
    private boolean broken;

    MediaHomePage(Context context,Handler ui,MediaHomePictures pictures,Typeface regular,Typeface strong,Host host){
        super(context);this.ui=ui;this.pictures=pictures;this.regular=regular;this.strong=strong;this.host=host;
        setClickable(true);setWillNotDraw(false);
    }

    // ---- what there is to show ----
    void entries(List<MediaHomeGrid.Entry> all){
        boolean same=all.size()==entries.size();
        for(int i=0;same&&i<all.size();i++)same=all.get(i).looks(entries.get(i));
        // The cells are always new ones; the finger stays on its tile only when it is still the same one.
        entries=all;
        if(same)return;
        names=new String[all.size()][];
        if(down>=MediaHomePlaces.TILE)drop();
        pictures.want(all);
        page=Math.min(page,pages()-1);if(!pulls){shift=0;sliding=false;}
        invalidate();
    }
    /** width: what is free at the left; strip: 76 while the climate bar is open, else 0. The first tile on the screen stays on the screen. */
    void room(int width,int strip){room(width,strip,0);}
    /** margin: 76 while a climate bar stands at the left end: the tiles, the title and the three keys begin after it; width is what is free after it. */
    void room(int width,int strip,int margin){
        if(width==this.width&&strip==this.strip&&margin==this.margin)return;
        this.margin=margin;
        int first=page*MediaHomePlaces.each(this.width);
        this.width=width;this.strip=strip;page=Math.min(first/MediaHomePlaces.each(width),pages()-1);
        drop();shift=0;sliding=false;invalidate();
    }
    void clock(String time,String half){if(!time.equals(clock)||!half.equals(this.half)){clock=time;this.half=half;invalidate();}}
    void playing(Playing now){playing=now;invalidate();}
    void recent(int[] modes){if(!java.util.Arrays.equals(modes,recent)){if(down>=MediaHomePlaces.RECENT)drop();recent=modes;invalidate();}}
    List<MediaHomeGrid.Entry> entries(){return entries;}
    int pageNow(){return page;}
    private int pages(){return MediaHomePlaces.pages(entries.size(),width);}
    private MediaHomeGrid.Entry entry(int mode){for(MediaHomeGrid.Entry e:entries)if(e.mode==mode)return e;return null;}

    // ---- drawing ----
    @Override protected void onDraw(Canvas c){
        if(broken)return;
        int save=c.save();
        try{draws(c);}catch(final Throwable t){
            broken=true;
            ui.post(new Runnable(){@Override public void run(){host.failed(t);}});
        }finally{c.restoreToCount(save);}
    }
    private void draws(Canvas c){
        fill(c,0,0,MediaHomePlaces.FULL,720,0xff000000);
        if(sliding){
            float f=(SystemClock.uptimeMillis()-since)/(float)MediaHomePlaces.SLIDE_MS;
            if(f>=1||f<0){sliding=false;shift=0;}else{shift=from*(1-f)*(1-f);postInvalidateOnAnimation();}
        }
        int each=MediaHomePlaces.each(width),pages=pages(),aside=c.save();
        c.translate(margin,0);
        for(int p=page-1;p<=page+1;p++){
            float x=(p-page)*width+shift;if(p<0||p>=pages||x>=width||x<=-width)continue;
            for(int i=0;i<each&&p*each+i<entries.size();i++)tile(c,p*each+i,x+MediaHomePlaces.left(i,width));
        }
        if(entries.size()>0)MediaArt.pages(c,MediaHomePlaces.middle(width),pages,page);
        write(c,"미디어",MediaHomePlaces.LEFT,47,38,MediaHomeArt.INK,strong,700,0);
        c.restoreToCount(aside);
        text.setTypeface(regular);text.setColor(MediaHomeArt.INK);
        if(!clock.isEmpty())kr.blackr.split.core.TopClock.draw(c,text,clock,half,strip);   // the real one's place; aside for the climate bar only
        bar(c);
    }
    private void tile(Canvas c,int n,float x){
        if(x>=MediaHomePlaces.FULL||x+MediaHomePlaces.SIDE<=0)return;
        MediaHomeGrid.Entry e=entries.get(n);int side=MediaHomePlaces.SIDE,top=MediaHomePlaces.TOP;
        Bitmap b=pictures.of(e);box.set(x,top,x+side,top+side);
        if(b!=null){pen.setColor(0xff000000);c.drawBitmap(b,x,top,pen);}
        else{pen.setColor(MediaHomeArt.PLAIN);c.drawRoundRect(box,12,12,pen);}
        if(down==MediaHomePlaces.TILE+n&&e.on){pen.setColor(0x1affffff);c.drawRoundRect(box,12,12,pen);}
        if(names[n]==null)names[n]=lines(e.name);
        for(int i=0;i<names[n].length;i++)write(c,names[n][i],x+12,MediaHomePlaces.NAME+i*MediaHomePlaces.LINE,30,e.on?MediaHomeArt.INK:MediaHomeArt.OFF,strong,MediaHomePlaces.ROOM,0);
        // The small lines: the station, or the piece and who plays it. Only under the one that plays, the stock says no more.
        int small=playing.off||e.mode!=playing.mode||names[n].length>1?0:MediaHomeArt.lines(e.mode);
        if(small>0)write(c,playing.first,x+12,MediaHomePlaces.SMALL,28,MediaHomeArt.SMALL,regular,MediaHomePlaces.ROOM,0);
        if(small>1)write(c,playing.then,x+12,MediaHomePlaces.SMALL+MediaHomePlaces.SMALL_STEP,28,MediaHomeArt.SMALL,regular,MediaHomePlaces.ROOM,0);
    }
    private void bar(Canvas c){
        MediaArt.bar(c,MediaHomePlaces.FULL,MediaHomePlaces.field(strip));
        // pressed, as the real one: the sign alone at 60 %, no ground behind it
        MediaArt.back(c,margin+80,down==MediaHomePlaces.BACK?MediaArt.INK_PRESSED:MediaArt.INK);
        MediaArt.home(c,margin+235,down==MediaHomePlaces.HOME?MediaArt.INK_PRESSED:MediaArt.INK);
        MediaArt.menu(c,margin+387,down==MediaHomePlaces.MENU?MediaArt.INK_PRESSED:MediaArt.INK);
        MediaArt.mediaButton(c,MediaHomePlaces.pill(recent.length),642);
        if(recent.length>0){
            MediaArt.separator(c);
            for(int i=0;i<recent.length;i++){
                float l=MediaHomePlaces.tab(i,recent.length);
                if(!MediaHomeArt.tab(c,recent[i],l,642,false)){
                    MediaHomeGrid.Entry e=entry(recent[i]);Bitmap icon=e==null?null:pictures.icon(e);
                    if(icon!=null){pen.setColor(0xff000000);pen.setAlpha(128);box.set(l+38,653,l+82,697);c.drawBitmap(icon,null,box,pen);pen.setAlpha(255);}
                }
                if(!playing.off&&recent[i]==playing.mode)MediaArt.playingDot(c,l+60);
            }
        }
        float l=MediaHomePlaces.PLAYING_LEFT-strip;
        // pressed: no lighter ground; the letters at 60 %, as the real one's letters of a pressed button
        boolean held=down==MediaHomePlaces.PLAYING;int ink=held?MediaArt.INK_PRESSED:MediaHomeArt.INK;
        if(playing.off){MediaArt.offBox(c,l,630);write(c,"Media Off",l+109,675,28,ink,regular,340,0);return;}
        if(playing.title==null)return;
        if(playing.art!=null){pen.setColor(0xff000000);box.set(l,630,l+90,720);c.drawBitmap(playing.art,null,box,pen);}else MediaHomeArt.record(c,l,630);
        boolean two=playing.second!=null&&!playing.second.isEmpty();
        write(c,playing.title,l+109,two?661:675,28,ink,strong,340,0);
        if(two)write(c,playing.second,l+109,694,22,held?0x4dd1d1d1:0x80d1d1d1,regular,340,0);
        if(playing.part>=0){fill(c,l+90,630,l+472,634,0xff201f1e);fill(c,l+90,630,l+90+382*Math.min(1,playing.part),634,0xd9ffd99c);}
    }
    private void fill(Canvas c,float l,float t,float r,float b,int color){pen.setColor(color);c.drawRect(l,t,r,b,pen);}
    private void round(Canvas c,float l,float t,float r,float b,float bow,int color){pen.setColor(color);box.set(l,t,r,b);c.drawRoundRect(box,bow,bow,pen);}
    /** y: the middle of the letters. align 0 left, 2 right. Gives the width back. */
    private float write(Canvas c,String s,float x,float y,float size,int color,Typeface face,float room,int align){
        if(s==null||s.isEmpty())return 0;
        text.setTypeface(face);text.setTextSize(size);text.setColor(color);
        if(text.measureText(s)>room)s=cut(s,room);
        float w=text.measureText(s);char k=s.charAt(0);
        text.getTextBounds(k<128?k>='0'&&k<='9'?"0":"H":"가",0,1,ink);
        c.drawText(s,align==0?x:x-w,y-(ink.top+ink.bottom)/2f,text);
        return w;
    }
    private String cut(String s,float room){int n=s.length();while(n>1&&text.measureText(s.substring(0,n).trim()+"…")>room)n--;return s.substring(0,n).trim()+"…";}
    /** A name in at most two lines of 250, broken between words. */
    private String[] lines(String name){
        text.setTypeface(strong);text.setTextSize(30);
        if(text.measureText(name)<=MediaHomePlaces.ROOM)return new String[]{name};
        int at=-1;
        for(int i=name.indexOf(' ');i>0;i=name.indexOf(' ',i+1))if(text.measureText(name.substring(0,i))<=MediaHomePlaces.ROOM)at=i;
        return at<0?new String[]{name}:new String[]{name.substring(0,at),name.substring(at+1)};
    }

    // ---- fingers ----
    private final Runnable holds=new Runnable(){@Override public void run(){
        if(down<MediaHomePlaces.TILE||down>=MediaHomePlaces.RECENT||pulls)return;
        MediaHomeGrid.Entry e=at(down);longDone=true;drop();if(e!=null)give(e,true);
    }};
    private MediaHomeGrid.Entry at(int what){
        if(what>=MediaHomePlaces.RECENT)return what-MediaHomePlaces.RECENT<recent.length?entry(recent[what-MediaHomePlaces.RECENT]):null;
        int n=what-MediaHomePlaces.TILE;return n>=0&&n<entries.size()?entries.get(n):null;
    }
    private int under(float x,float y){
        if(y>=MediaHomePlaces.BAR)return x<462+margin?MediaHomePlaces.bar(x-margin,y,0,strip):MediaHomePlaces.bar(x,y,recent.length,strip);
        int n=MediaHomePlaces.tile(x-margin,y,width,page,entries.size());return n<0?MediaHomePlaces.NONE:MediaHomePlaces.TILE+n;
    }
    private void drop(){ui.removeCallbacks(holds);if(down!=MediaHomePlaces.NONE){down=MediaHomePlaces.NONE;invalidate();}}
    @Override public boolean onTouchEvent(MotionEvent e){
        if(broken)return true;
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=x;downY=y;pulls=longDone=false;
                if(sliding){sliding=false;from=shift;pulls=true;return true;}   // caught while it slides: it goes on from there
                from=0;down=under(x,y);invalidate();
                if(down>=MediaHomePlaces.TILE&&down<MediaHomePlaces.RECENT)ui.postDelayed(holds,500);
                return true;
            case MotionEvent.ACTION_MOVE:
                if(longDone)return true;
                if(!pulls&&(Math.abs(x-downX)>MediaHomePlaces.STILL||Math.abs(y-downY)>MediaHomePlaces.STILL)){drop();pulls=downY<MediaHomePlaces.BAR&&downX-margin<width;if(!pulls)longDone=true;}
                if(pulls){float to=MediaHomePlaces.pull(page,pages(),from+x-downX);if(to!=shift){shift=to;invalidate();}}
                return true;
            case MotionEvent.ACTION_UP:
                if(pulls){pulls=false;settle();return true;}
                int was=down;drop();
                if(!longDone&&was!=MediaHomePlaces.NONE&&was==under(x,y))press(was);
                return true;
            case MotionEvent.ACTION_CANCEL:
                drop();if(pulls){pulls=false;settle();}
                return true;
            default:   // a second finger
                return true;
        }
    }
    private void settle(){
        int to=MediaHomePlaces.settle(page,pages(),shift-from);   // what this finger has pulled
        shift+=(to-page)*width;page=to;from=shift;since=SystemClock.uptimeMillis();sliding=shift!=0;invalidate();
    }
    private void press(int what){
        if(what==MediaHomePlaces.BACK){playSoundEffect(SoundEffectConstants.CLICK);host.back();return;}
        if(what==MediaHomePlaces.HOME){playSoundEffect(SoundEffectConstants.CLICK);host.home();return;}
        if(what==MediaHomePlaces.MENU){if(entries.size()>0)give(entries.get(0),true);return;}
        MediaHomeGrid.Entry e=what==MediaHomePlaces.PLAYING?entry(playing.mode):at(what);
        // The stock's cell gives no sound and no answer when it cannot be started, and neither does ours.
        if(e!=null&&e.on)give(e,false);
    }
    /** A second tap comes too soon for the stock to have gone. */
    private void give(MediaHomeGrid.Entry e,boolean arrange){
        long now=SystemClock.uptimeMillis();if(now-pressedAt<700)return;
        pressedAt=now;
        try{if(arrange)host.arrange(e);else host.open(e);}catch(RuntimeException f){Log.w(MediaHome.TAG,"press",f);}
    }
}
