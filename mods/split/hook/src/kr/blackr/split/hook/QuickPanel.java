/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.List;
import kr.blackr.split.core.QuickGate;

/**
 * The quick control's sheet as ccNC shows it: the screen behind it blurred and covered, which stays where it is while the sheet
 * comes down over it, and on it the cards. It follows the finger; let go, it goes the rest of the way in 100 ms.
 */
final class QuickPanel extends FrameLayout {
    interface Host{
        /** It has left the screen (0) or stands there whole (1). */
        void at(int end);
        void screenOff();
        void split();
        /** Something here did not work: the sheet has to go. Called from anywhere, also while drawing. */
        void failed(Throwable why);
    }
    private static final int INK=0xffd1d1d1,CARD=0xff65778d,EDGE=0xff8c9aaa,ON=0xff0f7799,BUTTON=0xff788ca1,PRESSED_ON=0xff007799,GRIP=0x49ffffff,CHOSEN=0xff247796;
    private static final String[] NAMES={"화면 끄기","분할 화면","화면 밝기","내비게이션 안내 음성","내비게이션 안내 효과음","후석 취침 모드"};
    private static final String CARDS="cards",FIRST="0,1,2,3,4,5";
    private static final int CLOSE_MS=300,SETTLE_MS=100;

    private final QuickCar car;private final Host host;private final SharedPreferences kept;
    private final Bitmap ground;private final Content content;
    private final Paint soft=new Paint(Paint.FILTER_BITMAP_FLAG);private final Rect all=new Rect(0,0,QuickGate.WIDTH,QuickGate.HEIGHT);
    private QuickCar.State state;private boolean splitThere,splitOpen,screenMay=true;
    /** Where the lower edge of the sheet is. */
    private float bottom;
    private ValueAnimator way;
    private boolean moving=true,edit,gone;
    private final List<Integer> cards=new ArrayList<Integer>();

    QuickPanel(Context context,QuickCar car,QuickCar.State state,Bitmap ground,SharedPreferences kept,Host host){
        super(context);this.car=car;this.state=state;this.ground=ground;this.kept=kept;this.host=host;
        read();setWillNotDraw(false);content=new Content(context);addView(content,new LayoutParams(QuickGate.WIDTH,QuickGate.HEIGHT));
        setFocusableInTouchMode(true);place(0);
    }
    private void read(){
        cards.clear();
        for(String one:kept.getString(CARDS,FIRST).split(","))
            try{int card=Integer.parseInt(one);if(card>=0 && card<QuickGate.CARDS && !cards.contains(card))cards.add(card);}catch(NumberFormatException none){}
    }
    void state(QuickCar.State s){
        // What the finger is just setting stays under the finger.
        if(grabbed>=0){QuickCar.State mine=state;state=s.copy();state.bright=mine.bright;state.voice=mine.voice;state.effect=mine.effect;}
        else if(s.rear!=state.rear && android.os.SystemClock.uptimeMillis()-rearAt<1500){QuickCar.State mine=state;state=s.copy();state.rear=mine.rear;}   // only asked for so far: the stock says it a little later
        else state=s;
        content.invalidate();
    }
    private long rearAt=-9999;
    void split(boolean there,boolean open){if(there!=splitThere || open!=splitOpen){splitThere=there;splitOpen=open;content.invalidate();}}
    /** No screen off while a call is there: the stock's key does not do it either. */
    void screenMay(boolean may){if(may!=screenMay){screenMay=may;content.invalidate();}}

    // --- the way down and up
    private void place(float to){
        bottom=Math.max(0,Math.min(QuickGate.HEIGHT,to));content.setTranslationY(bottom-QuickGate.HEIGHT);
        boolean now=bottom<QuickGate.HEIGHT;
        if(now!=moving){moving=now;content.invalidate();}
        invalidate();
    }
    float bottom(){return bottom;}
    void follow(float to){stop();place(to);}
    private void stop(){if(way!=null){ValueAnimator w=way;way=null;w.removeAllListeners();w.removeAllUpdateListeners();w.cancel();}}
    void settle(final boolean open,boolean whole){
        stop();
        final float to=open?QuickGate.HEIGHT:0;
        way=ValueAnimator.ofFloat(bottom,to);way.setInterpolator(new android.view.animation.LinearInterpolator());
        way.setDuration(whole?Math.max(1,(long)(CLOSE_MS*Math.abs(to-bottom)/QuickGate.HEIGHT)):SETTLE_MS);
        way.addUpdateListener(new ValueAnimator.AnimatorUpdateListener(){public void onAnimationUpdate(ValueAnimator a){try{place((Float)a.getAnimatedValue());}catch(RuntimeException | LinkageError failure){host.failed(failure);}}});
        way.addListener(new AnimatorListenerAdapter(){@Override public void onAnimationEnd(Animator a){try{way=null;place(to);end(open);}catch(RuntimeException | LinkageError failure){host.failed(failure);}}});
        way.start();
    }
    private void end(boolean open){if(!open){if(gone)return;gone=true;}host.at(open?1:0);}
    void close(){if(!gone)settle(false,true);}

    @Override protected void onDraw(Canvas c){
        if(bottom<=0)return;
        c.save();c.clipRect(0,0,QuickGate.WIDTH,bottom);
        if(ground!=null)c.drawBitmap(ground,null,all,soft);else c.drawColor(0xff232a32);
        c.restore();
    }
    @Override public boolean dispatchTouchEvent(MotionEvent e){
        try{return super.dispatchTouchEvent(e);}catch(RuntimeException | LinkageError failure){host.failed(failure);return true;}
    }
    @Override public boolean dispatchKeyEvent(KeyEvent e){
        if(e.getKeyCode()==KeyEvent.KEYCODE_BACK){if(e.getAction()==KeyEvent.ACTION_UP){if(edit)done();else close();}return true;}
        return super.dispatchKeyEvent(e);
    }

    // --- the finger on the sheet
    private static final int NOTHING=-1,UP=100,GEAR=101,RESET=102,DONE=103,LEFT=200,BAR=300;   // a card itself: its number
    private int pressed=NOTHING,under=-1,grabbed=-1,held=-1;
    private float x0,y0,heldX,heldY;private long at;private boolean dragged;
    private final Runnable lift=new Runnable(){public void run(){
        int card=pressed>=BAR?-1:under;   // a finger that rests on a bar means the bar
        if(card<0 || !cards.contains(card))return;
        try{performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);}catch(RuntimeException none){}
        press(NOTHING);held=card;heldX=x0;heldY=y0;content.invalidate();
    }};
    private void press(int part){if(part!=pressed){pressed=part;content.invalidate();}}
    @Override public boolean onInterceptTouchEvent(MotionEvent e){return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                x0=x;y0=y;at=e.getEventTime();dragged=false;grabbed=-1;
                if(way!=null || moving){dragged=true;x0=-1;return true;}   // on its way: this finger does nothing
                press(part(x,y));postDelayed(lift,800);return true;
            case MotionEvent.ACTION_MOVE:{
                if(x0<0)return true;
                if(held>=0){heldX=x;heldY=y;reorder();content.invalidate();return true;}
                float dx=x-x0,dy=y-y0;
                if(grabbed>=0){slide(x,false);return true;}
                if(!dragged){
                    int slop=ViewConfiguration.get(getContext()).getScaledTouchSlop();
                    if(Math.abs(dx)<slop && Math.abs(dy)<slop)return true;
                    removeCallbacks(lift);
                    if(pressed>=BAR && Math.abs(dx)>=Math.abs(dy)){grabbed=pressed-BAR;press(NOTHING);slide(x,false);return true;}
                    dragged=true;press(NOTHING);
                }
                if(!edit)follow(QuickGate.HEIGHT+Math.min(0,dy));   // up only
                return true;
            }
            case MotionEvent.ACTION_UP:{
                removeCallbacks(lift);
                if(x0<0)return true;
                if(held>=0){held=-1;store();content.invalidate();return true;}
                if(grabbed>=0){slide(x,true);grabbed=-1;return true;}
                if(dragged){if(!edit)settle(!QuickGate.closes(e.getEventTime()-at,y0-y),false);return true;}
                int part=pressed;press(NOTHING);
                if(part==part(x,y))act(part,x);
                return true;
            }
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(lift);press(NOTHING);
                if(held>=0){held=-1;store();content.invalidate();}
                if(grabbed>=0){grabbed=-1;return true;}
                if(dragged && x0>=0 && !edit)settle(true,false);
                return true;
        }
        return true;
    }
    private int part(float x,float y){
        under=-1;
        if(y<94){
            if(edit && x>=1585)return x<1750?RESET:DONE;
            return x<270?UP:x>=1790 && !edit?GEAR:NOTHING;
        }
        List<Integer> shown=shown();int[][] at=QuickGate.places(array(shown));
        for(int i=0;i<at.length;i++){
            if(at[i]==null)continue;
            int card=shown.get(i);float px=x-at[i][0],py=y-at[i][1];
            if(px<0 || px>=QuickGate.CARD_WIDTH || py<0 || py>=(QuickGate.big(card)?QuickGate.BIG:QuickGate.SMALL))continue;
            under=card;
            if(edit || !QuickGate.big(card))return card;
            if(py>=112 && px<182)return LEFT+card;
            if(py>=112)return BAR+card;
            return CARDLESS;
        }
        return NOTHING;
    }
    /** On a big card beside its button and its bar: nothing happens there, and nothing closes. */
    private static final int CARDLESS=99;
    private static int[] array(List<Integer> l){int[] a=new int[l.size()];for(int i=0;i<a.length;i++)a[i]=l.get(i);return a;}
    private List<Integer> shown(){
        if(!edit)return cards;
        List<Integer> l=new ArrayList<Integer>(cards);for(int i=0;i<QuickGate.CARDS;i++)if(!l.contains(i))l.add(i);
        return l;
    }
    private boolean may(int card){
        switch(card){
            case QuickGate.OFF:return state.screen && screenMay;
            case QuickGate.SPLIT:return splitThere;
            case QuickGate.LIGHT:return state.light;
            case QuickGate.VOICE:return state.voiceThere;
            case QuickGate.SOUND:return state.effectThere;
            default:return state.rearThere;
        }
    }
    private void act(int part,float x){
        if(part==UP || part==NOTHING && !edit){close();return;}
        if(part==GEAR){edit=true;content.invalidate();return;}
        if(part==DONE){done();return;}
        if(part==RESET){kept.edit().remove(CARDS).apply();read();content.invalidate();return;}
        if(part==NOTHING || part==CARDLESS)return;
        if(edit){if(!cards.remove((Integer)part))cards.add(part);store();content.invalidate();return;}
        int card=part>=BAR?part-BAR:part>=LEFT?part-LEFT:part;
        if(!may(card))return;
        if(part>=BAR){grabbed=card;slide(x,true);grabbed=-1;return;}
        state=state.copy();
        switch(card){
            case QuickGate.OFF:host.screenOff();return;
            case QuickGate.SPLIT:host.split();return;
            case QuickGate.REAR:state.rear=!state.rear;rearAt=android.os.SystemClock.uptimeMillis();car.rear(state.rear);break;
            case QuickGate.LIGHT:state.auto=!state.auto;car.auto(state.auto,state.bright);break;
            case QuickGate.VOICE:state.voice=Math.min(state.cap(),car.silence(QuickCar.VOICE,state.voice));car.volume(QuickCar.VOICE,state.voice,true);break;
            case QuickGate.SOUND:state.effect=Math.min(state.cap(),car.silence(QuickCar.EFFECT,state.effect));car.volume(QuickCar.EFFECT,state.effect,true);break;
        }
        content.invalidate();
    }
    private void slide(float x,boolean last){
        int card=grabbed;if(!may(card) || card==QuickGate.LIGHT && state.auto)return;
        List<Integer> shown=shown();int[] at=QuickGate.places(array(shown))[shown.indexOf(card)];
        float left=at[0]+190,width=364;
        state=state.copy();
        if(card==QuickGate.LIGHT){int v=QuickGate.value(x,left,width,state.least,100);if(v!=state.bright || last){state.bright=v;car.bright(v,last);}}
        else if(card==QuickGate.VOICE){int v=Math.min(state.cap(),QuickGate.value(x,left,width,0,state.most()));if(v!=state.voice || last){state.voice=v;car.volume(QuickCar.VOICE,v,last);}}
        else{int v=Math.min(state.cap(),QuickGate.value(x,left,width,0,state.most()));if(v!=state.effect || last){state.effect=v;car.volume(QuickCar.EFFECT,v,last);}}
        content.invalidate();
    }

    // --- choosing and moving the cards
    private void done(){edit=false;content.invalidate();}
    private void store(){
        StringBuilder all=new StringBuilder();for(int card:cards){if(all.length()>0)all.append(',');all.append(card);}
        kept.edit().putString(CARDS,all.toString()).apply();
    }
    /** The card under the finger changes places with the one it is over. */
    private void reorder(){
        int[][] at=QuickGate.places(array(cards));int from=cards.indexOf(held);
        for(int i=0;i<at.length;i++){
            if(i==from || at[i]==null)continue;
            int h=QuickGate.big(cards.get(i))?QuickGate.BIG:QuickGate.SMALL;
            if(heldX<at[i][0] || heldX>=at[i][0]+QuickGate.CARD_WIDTH || heldY<at[i][1] || heldY>=at[i][1]+h)continue;
            List<Integer> next=new ArrayList<Integer>(cards);next.remove(from);next.add(i,held);
            int[][] would=QuickGate.places(array(next));
            for(int[] p:would)if(p==null)return;          // no room in that order
            int[] mine=would[i];int own=QuickGate.big(held)?QuickGate.BIG:QuickGate.SMALL;
            // Only when the finger is then on the card's own new place: two cards of different height would else change to and fro.
            if(heldX<mine[0] || heldX>=mine[0]+QuickGate.CARD_WIDTH || heldY<mine[1]-40 || heldY>=mine[1]+own+40)return;
            cards.clear();cards.addAll(next);return;
        }
    }

    // --- drawing
    private static int alpha(int color,float part){return color&0xffffff|Math.round(255*part)<<24;}
    private final class Content extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG),text=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
        private final RectF box=new RectF();
        Content(Context context){super(context);text.setTypeface(CcncCard.face());}
        private void write(Canvas c,String s,float x,float middle,float size,boolean strong,int color){
            text.setTypeface(strong?kr.blackr.split.core.Fonts.medium(CcncCard.face()):CcncCard.face());   // Asta Sans: its real Medium under the line
            text.setTextSize(size);text.setColor(color);
            // A little stronger than the font: its own bold is not in the car. The system's false bold is too much.
            text.setStyle(strong?Paint.Style.FILL_AND_STROKE:Paint.Style.FILL);text.setStrokeWidth(strong?size/60:0);
            Paint.FontMetrics m=text.getFontMetrics();c.drawText(s,x,middle-(m.ascent+m.descent)/2,text);
        }
        private float width(String s,float size){text.setTypeface(CcncCard.face());text.setTextSize(size);return text.measureText(s);}
        private void face(Canvas c,float l,float t,float r,float b,float corner,int color){paint.setStyle(Paint.Style.FILL);paint.setColor(color);box.set(l,t,r,b);c.drawRoundRect(box,corner,corner,paint);}
        private void edge(Canvas c,float l,float t,float r,float b,float corner,float width,int color){
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(width);paint.setColor(color);box.set(l+width/2,t+width/2,r-width/2,b-width/2);c.drawRoundRect(box,corner-width/2,corner-width/2,paint);
        }
        @Override protected void onDraw(Canvas c){
            int save=c.save();
            try{paint(c);}catch(RuntimeException | LinkageError failure){host.failed(failure);}
            finally{c.restoreToCount(save);}
        }
        private void paint(Canvas c){
            float whole=moving?.3f:1f;
            QuickArt.up(c,64,46,alpha(INK,pressed==UP?.6f:whole));write(c,"퀵 컨트롤",108,47,38,false,alpha(INK,whole));
            if(edit){
                boolean first=FIRST.equals(kept.getString(CARDS,FIRST));
                pill(c,1595,1740,"초기화",first?.3f:1f,pressed==RESET);pill(c,1760,1876,"완료",1f,pressed==DONE);
            }else QuickArt.gear(c,1844,47,alpha(INK,pressed==GEAR?.6f:whole));
            List<Integer> shown=shown();int[][] at=QuickGate.places(array(shown));
            for(int i=0;i<at.length;i++)if(at[i]!=null){
                int card=shown.get(i);
                if(card==held){face(c,at[i][0],at[i][1],at[i][0]+QuickGate.CARD_WIDTH,at[i][1]+(QuickGate.big(card)?QuickGate.BIG:QuickGate.SMALL),16,0x0dffffff);continue;}
                card(c,card,at[i][0],at[i][1],edit?.3f:whole*(may(card)?1f:.3f));
            }
            if(cards.isEmpty() && !edit){
                String a="퀵 컨트롤이 비어 있습니다.",b="설정 버튼을 눌러 카드를 추가해 주십시오.";
                write(c,a,960-width(a,32)/2,336,32,false,INK);write(c,b,960-width(b,32)/2,384,32,false,INK);
            }
            if(held>=0){
                int h=QuickGate.big(held)?QuickGate.BIG:QuickGate.SMALL;
                c.save();c.translate(heldX-QuickGate.CARD_WIDTH/2f,heldY-h/2f);c.scale(1.1f,1.1f,QuickGate.CARD_WIDTH/2f,h/2f);
                c.saveLayerAlpha(-4,-4,QuickGate.CARD_WIDTH+4,h+4,128,Canvas.ALL_SAVE_FLAG);
                card(c,held,0,0,1f);edge(c,0,0,QuickGate.CARD_WIDTH,h,16,2,0xffffffff);
                c.restore();c.restore();
            }
            if(!edit)face(c,870,674,1050,680,3,GRIP);
        }
        private void pill(Canvas c,float l,float r,String s,float part,boolean down){
            face(c,l,15,r,79,32,alpha(CARD,down?.3f:.45f));
            write(c,s,(l+r-width(s,32))/2,47,32,false,alpha(INK,down?.6f:part));
        }
        private void card(Canvas c,int card,float x,float y,float part){
            boolean big=QuickGate.big(card),down=pressed==card && !big,on=!edit && !moving && may(card) && (card==QuickGate.REAR && state.rear || card==QuickGate.SPLIT && splitOpen);
            float r=x+QuickGate.CARD_WIDTH,b=y+(big?QuickGate.BIG:QuickGate.SMALL);
            if(on)face(c,x,y,r,b,16,down?alpha(ON,.8f):ON);
            else{face(c,x+2,y+2,r-2,b-2,14,alpha(CARD,down?.15f:.25f));edge(c,x,y,r,b,16,2,alpha(EDGE,down?.18f:.31f));}
            int ink=alpha(INK,down?Math.min(part,.6f):part);
            write(c,NAMES[card],x+30,y+52,32,true,ink);
            float ix=x+532,iy=y+52;
            if(edit){
                boolean chosen=cards.contains(card);
                if(chosen){face(c,ix-21,iy-21,ix+21,iy+21,0,CHOSEN);QuickArt.tick(c,ix,iy,INK);}else edge(c,ix-21,iy-21,ix+21,iy+21,2,2,0xff8c9aaa);
            }else if(card==QuickGate.OFF)QuickArt.screenOff(c,ix,iy,ink);
            else if(card==QuickGate.SPLIT)QuickArt.split(c,ix,iy,ink);
            // The moon is faint until the mode is on.
            else if(card==QuickGate.REAR)QuickArt.sleep(c,ix,iy,on?ink:alpha(INK,Math.min(part,.4f)));
            if(!big)return;
            paint.setStyle(Paint.Style.FILL);paint.setColor(0x1fffffff);c.drawRect(x+30,y+103,x+554,y+104,paint);
            boolean lit=card==QuickGate.LIGHT?state.auto:(card==QuickGate.VOICE?state.voice:state.effect)==0;
            boolean live=!edit && !moving && may(card),shut=card==QuickGate.LIGHT && state.auto || !live;
            int button=lit && live?PRESSED_ON:alpha(BUTTON,pressed==LEFT+card?.12f:.2f);
            face(c,x+30,y+131,x+170,y+221,10,button);
            int mark=alpha(INK,pressed==LEFT+card?.6f:part);
            if(card==QuickGate.LIGHT){float w=width("Auto",34);write(c,"Auto",x+100-w/2,y+176,34,false,mark);}
            else{
                if(card==QuickGate.VOICE)QuickArt.words(c,x+100,y+176,mark);else QuickArt.bell(c,x+100,y+176,mark);
                if(lit)QuickArt.no(c,x+100,y+176,mark,live?PRESSED_ON:0xff424d5a);
            }
            float l=x+190,w=364,full=card==QuickGate.LIGHT?QuickGate.part(state.bright,0,100):QuickGate.part(card==QuickGate.VOICE?state.voice:state.effect,0,state.most());
            face(c,l,y+131,l+w,y+221,10,alpha(BUTTON,.2f));
            if(full>0){c.save();c.clipRect(l,y+131,l+w*full,y+221);face(c,l,y+131,l+w,y+221,10,alpha(INK,shut?.15f:.5f));c.restore();}
            int icon=alpha(INK,shut?.3f:1f);
            if(card==QuickGate.LIGHT)QuickArt.sun(c,l+52,y+176,icon,state.auto);else QuickArt.speaker(c,l+50,y+176,icon,(card==QuickGate.VOICE?state.voice:state.effect)==0);
        }
    }
}
