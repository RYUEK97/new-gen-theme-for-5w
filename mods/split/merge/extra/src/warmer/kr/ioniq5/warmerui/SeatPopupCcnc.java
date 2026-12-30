/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import kr.blackr.split.climate.ClimateGlyphs;
import kr.blackr.split.core.SeatCycle;






final class SeatPopupCcnc extends FrameLayout {
    static final int LEFT=512,TOP=82,WIDTH=896,HEIGHT=555;
    private static final int KEY_W=120,KEY_H=85,CORNER=16;
    static final int SHADOW=7;
    /** The window is larger than the picture: its shadow, and the first step of coming, 1.07 times as large. Touches there go to what is behind. */
    private static final int ROOM_X=40,ROOM_Y=28;
    static final long COME_MS=400,GO_MS=167;
    /** A button that cannot be pressed for a moment, while the car's state is unknown, keeps its look for so long; what lasts longer is shown as not usable. */
    static final long WAIT_MS=600;
    private static final int GROUND=0xff1c242f,EDGE=0xff2e353f,REAR=0x0fa1d1ff;
    /** The places in plan(): the four of ResearchOverlay's front seats, the wheel, its four rear ones. */
    static final int WHEEL=4,REAR_KEYS=5,KEYS=9;

    /** failed: the picture could not be drawn. */
    interface Actions { void seat(int index); void rearSeat(int index); void close(); void failed(); }

    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final Actions actions;private final Typeface face;private final boolean hasRear,part;private final float scale,round;private final int roomX,roomY;
    final Key[] keys=new Key[KEYS];
    private int[][] places;
    private long came=-1,leaves=-1;private float shareAtLeaving=1;

    SeatPopupCcnc(Context c,ResearchOverlay.Look look,Typeface face,ResearchOverlay.Snapshot state,boolean hasRear,View.OnTouchListener wheel,final Actions actions){
        super(c);
        this.actions=actions;this.face=kr.blackr.split.core.Fonts.regular(face);this.hasRear=hasRear;round=look.rounded?1:0;
        android.util.DisplayMetrics screen=c.getResources().getDisplayMetrics();
        scale=Math.min(screen.widthPixels/1920f,screen.heightPixels/720f);
        // Where touches cannot be told to go past the window it is only as large as its shadow, and does not grow.
        part=touchesOnly(this,at(ROOM_X),at(ROOM_Y),at(ROOM_X)+at(WIDTH),at(ROOM_Y)+at(HEIGHT));
        roomX=at(part?ROOM_X:SHADOW);roomY=at(part?ROOM_Y:SHADOW);
        // Without this Android draws the children past draw(), and nothing would come or go.
        setWillNotDraw(false);
        String[] names={"운전석 열선","운전석 통풍","동승석 열선","동승석 통풍","핸들 열선","뒷좌석 왼쪽 열선","뒷좌석 왼쪽 통풍","뒷좌석 오른쪽 열선","뒷좌석 오른쪽 통풍"};
        for(int i=0;i<KEYS;i++){
            final int index=i;boolean rear=i>=REAR_KEYS;int seat=rear?i-REAR_KEYS:i;
            Key key=keys[i]=new Key(c,i==WHEEL?Key.WHEEL:seat%2==0?ClimateGlyphs.SEAT_HEAT:ClimateGlyphs.SEAT_VENT,i!=WHEEL&&seat>=2,scale,10*round);
            key.setContentDescription(names[i]);
            if(i==WHEEL)key.setOnTouchListener(wheel);
            else key.setOnClickListener(new View.OnClickListener(){public void onClick(View v){if(index>=REAR_KEYS)actions.rearSeat(index-REAR_KEYS);else actions.seat(index);}});
            if(rear&&!hasRear)continue;
            addView(key,new LayoutParams(at(KEY_W),at(KEY_H),Gravity.LEFT|Gravity.TOP));
        }
        View ok=new Ok(c);ok.setContentDescription("OK");
        ok.setOnClickListener(new View.OnClickListener(){public void onClick(View v){actions.close();}});
        // Pressed also 28 beside, 9 above and 28 below what is drawn: the whole foot of the popup.
        LayoutParams foot=new LayoutParams(at(WIDTH),at(HEIGHT)-at(444),Gravity.LEFT|Gravity.TOP);foot.leftMargin=roomX;foot.topMargin=roomY+at(444);
        addView(ok,foot);
        arrange(state);
    }
    private int at(int reference){return Math.round(reference*scale);}

    static boolean has(int option,boolean heat){return heat?option==1||option==2||option==5||option==6:option>=3&&option<=6;}
    /** Where each button's upper left corner is on the screen; null for one the car does not have (the wheel's comes and goes with the car's word). */
    static int[][] plan(ResearchOverlay.Snapshot s,boolean hasRear){
        int[][] all=new int[KEYS][];
        int[] x=hasRear?new int[]{567,859,713}:new int[]{714,1086,900},options={s.driverOption,s.passengerOption};
        boolean two=rows(options);
        for(int i=0;i<4;i++)if(has(options[i/2],i%2==0))all[i]=new int[]{x[i/2],two?i%2==0?286:401:344};
        all[WHEEL]=new int[]{x[2],two?401:344};
        if(hasRear&&s.rear!=null&&s.rear.length==4){
            two=rows(s.rear[0],s.rear[1]);
            for(int i=0;i<4;i++)if(has(s.rear[i/2],i%2==0))all[REAR_KEYS+i]=new int[]{i<2?1061:1208,two?i%2==0?286:401:344};
        }
        return all;
    }
    /** Two rows where both heat and ventilation are to be found, one in the middle otherwise. */
    private static boolean rows(int... options){boolean heat=false,vent=false;for(int o:options){heat|=has(o,true);vent|=has(o,false);}return heat&&vent;}
    /** The car may name other seats than before: then the buttons take their other places. */
    void arrange(ResearchOverlay.Snapshot s){
        int[][] next=plan(s,hasRear);
        if(java.util.Arrays.deepEquals(next,places))return;
        places=next;
        for(int i=0;i<KEYS;i++){
            if(next[i]==null||keys[i].getParent()!=this)continue;
            LayoutParams p=(LayoutParams)keys[i].getLayoutParams();
            p.leftMargin=roomX+at(next[i][0]-LEFT);p.topMargin=roomY+at(next[i][1]-TOP);keys[i].setLayoutParams(p);
        }
    }
    /** Its place on the screen; the screen behind is not darkened. */
    WindowManager.LayoutParams window(){
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(at(WIDTH)+2*roomX,at(HEIGHT)+2*roomY,WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.x=at(LEFT-(card()?ASIDE:0))-roomX;p.y=at(TOP)-roomY;
        return p;
    }
    /** The split card stands in a layer above this one: beside an open card the popup stands in the middle of what is left (76..1372). */
    static final int ASIDE=240;
    private boolean card(){
        try{return android.provider.Settings.System.getInt(getContext().getContentResolver(),"split_screen_status",-1)==1;}
        catch(RuntimeException | LinkageError unknown){return false;}
    }

    // ---- coming and going
    static float cubic(float t){return t<=0?0:t>=1?1:t<.5f?4*t*t*t:1-4*(1-t)*(1-t)*(1-t);}
    static float expo(float t){return t<=0?0:t>=1?1:(float)(t<.5f?Math.pow(2,20*t-10)/2:1-Math.pow(2,10-20*t)/2);}
    private float share(long now){
        if(leaves>=0)return shareAtLeaving*(1-cubic((now-leaves)/(float)GO_MS));
        return came<0?0:cubic((now-came)/(float)COME_MS);
    }
    private float size(long now){return !part||leaves>=0||came<0?1:1.07f-.07f*expo((now-came)/(float)COME_MS);}
    /** Fades out from here on; false when nothing of it was seen yet. The window is the caller's. */
    boolean leave(){
        if(came<0||leaves>=0)return false;
        long now=SystemClock.uptimeMillis();shareAtLeaving=share(now);leaves=now;invalidate();return shareAtLeaving>0;
    }
    @Override public void draw(Canvas c){
        int before=c.save();
        try{come(c);}catch(Throwable unavailable){actions.failed();}finally{c.restoreToCount(before);}
    }
    private void come(Canvas c){
        long now=SystemClock.uptimeMillis();if(came<0)came=now;
        float share=share(now),size=size(now);
        if(share>=1&&size==1){super.draw(c);return;}
        postInvalidateOnAnimation();
        if(share<=0)return;
        int save=c.saveLayerAlpha(new RectF(0,0,getWidth(),getHeight()),Math.round(share*255),Canvas.ALL_SAVE_FLAG);
        c.scale(size,size,getWidth()/2f,getHeight()/2f);super.draw(c);c.restoreToCount(save);
    }

    // ---- the picture
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        int save=c.save();c.translate(roomX,roomY);
        float w=at(WIDTH),h=at(HEIGHT),corner=CORNER*scale*round;
        shadow(c,paint,w,h,corner,scale,round);
        float edge=2*scale;
        ClimateGlyphs.plate(c,paint,0,0,w,h,corner,EDGE);
        ClimateGlyphs.plate(c,paint,edge,edge,w-2*edge,h-2*edge,Math.max(0,corner-edge),GROUND);
        paint.setTypeface(face);
        // The car's Korean letters have no bold of their own: a thin line around them makes it.
        text(c,"열선/통풍",960,124.5f,40);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(.6f*scale);outline(c,"열선/통풍",960,124.5f);
        if(hasRear){
            ClimateGlyphs.plate(c,paint,(1019-LEFT)*scale,(178-TOP)*scale,360*scale,333*scale,12*scale*round,REAR);
            text(c,"전석",773,211,32);text(c,"후석",1199,211,32);
        }else{text(c,"운전석",774,211,32);text(c,"동승석",1146,211,32);}
        c.restoreToCount(save);
    }
    /** Around a plate of w by h, a point of the screen at a time. round: 0 for square corners. */
    static void shadow(Canvas c,Paint paint,float w,float h,float corner,float scale,float round){
        paint.setShader(null);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1);
        for(int i=0;i<Math.round(SHADOW*scale);i++){
            float out=i+.5f;paint.setColor(Math.round(255*.19f*(1-i/(SHADOW*scale)))<<24);
            c.drawRoundRect(new RectF(-out,-out,w+out,h+out),corner+i*round,corner+i*round,paint);
        }
    }
    private void text(Canvas c,String text,float x,float y,float size){ClimateGlyphs.text(c,paint,text,(x-LEFT)*scale,(y-TOP)*scale,size*scale,ClimateGlyphs.INK,Paint.Align.CENTER);}
    private void outline(Canvas c,String text,float x,float y){Rect h=new Rect();paint.getTextBounds("H",0,1,h);c.drawText(text,(x-LEFT)*scale,(y-TOP)*scale-(h.top+h.bottom)/2f,paint);paint.setStyle(Paint.Style.FILL);}

    /** One seat or wheel button: marks for the level, the picture always grey. */
    static final class Key extends ResearchOverlay.Tile {
        static final int WHEEL=3;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        final int what;private final boolean right;private final float scale,corner;
        private ClimateGlyphs.Glyph picture;
        int steps=3,level;private long offAt=-1;
        Key(Context c,int what,boolean right,float scale,float corner){super(c);this.what=what;this.right=right;this.scale=scale;this.corner=corner*scale;steps=what==WHEEL?1:3;setClickable(true);}
        @Override void render(int state,int option){
            int n=option==1||option==3||option==5?2:3,on=SeatCycle.displayedLevel(option,what==ClimateGlyphs.SEAT_HEAT?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,state);
            if(n!=steps||on!=level){steps=n;level=on;invalidate();}
        }
        @Override void renderWheel(boolean on){if(level!=(on?1:0)){level=on?1:0;invalidate();}}
        @Override public void setPressed(boolean pressed){if(isPressed()==pressed)return;super.setPressed(pressed);invalidate();}
        @Override public void setEnabled(boolean enabled){
            if(isEnabled()==enabled)return;
            super.setEnabled(enabled);
            if(enabled){if(faint())invalidate();offAt=-1;}
            else{offAt=SystemClock.uptimeMillis();postInvalidateDelayed(WAIT_MS);}
        }
        boolean faint(){return offAt>=0&&SystemClock.uptimeMillis()-offAt>=WAIT_MS;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            boolean pressed=isPressed();float share=faint()?ClimateGlyphs.OFF:1;
            ClimateGlyphs.plate(c,paint,0,0,getWidth(),getHeight(),corner,pressed?ClimateGlyphs.PLATE_PRESSED:ClimateGlyphs.PLATE);
            ClimateGlyphs.marks(c,paint,getWidth()/2f,10*scale,steps,level,ClimateGlyphs.faint(what==ClimateGlyphs.SEAT_VENT?ClimateGlyphs.COOL:ClimateGlyphs.HEAT,share),
                    ClimateGlyphs.faint(ClimateGlyphs.UNLIT,share),24*scale,5*scale,8*scale,56*scale);
            if(picture==null)picture=what==WHEEL?ClimateGlyphs.wheel(0,0,scale):ClimateGlyphs.seat(what,0,0,scale,right,2.9f);
            picture.draw(c,paint,ClimateGlyphs.faint(ClimateGlyphs.ICON,pressed?share*ClimateGlyphs.PRESSED:share));
        }
    }
    /** The wheel's button sounds like the others when the finger goes up on it; the car hears press and release as before. */
    static View.OnTouchListener sounding(final View.OnTouchListener inner){
        return new View.OnTouchListener(){public boolean onTouch(View v,MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_UP&&v.isPressed())v.playSoundEffect(SoundEffectConstants.CLICK);
            return inner.onTouch(v,e);
        }};
    }
    private final class Ok extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Ok(Context c){super(c);}
        @Override public void setPressed(boolean pressed){if(isPressed()==pressed)return;super.setPressed(pressed);invalidate();}
        @Override protected void onDraw(Canvas c){
            ClimateGlyphs.plate(c,paint,28*scale,9*scale,840*scale,74*scale,10*scale*round,isPressed()?ClimateGlyphs.PLATE_PRESSED:ClimateGlyphs.PLATE);
            paint.setTypeface(face);ClimateGlyphs.text(c,paint,"OK",getWidth()/2f,46*scale,32*scale,ClimateGlyphs.INK,Paint.Align.CENTER);
        }
    }

    /**
     * Lets only this part of a view's window take touches; the rest goes to what lies below. As the split does for its cards
     * (hook TouchPart), the way of the system bars: no app may name it. False: this system has no such thing.
     */
    static boolean touchesOnly(View view,final int left,final int top,final int right,final int bottom){
        try{
            Object observer=view.getViewTreeObserver();
            Class<?> listener=Class.forName("android.view.ViewTreeObserver$OnComputeInternalInsetsListener");
            Object says=Proxy.newProxyInstance(SeatPopupCcnc.class.getClassLoader(),new Class<?>[]{listener},new InvocationHandler(){
                public Object invoke(Object self,Method method,Object[] args){
                    String name=method.getName();
                    if("equals".equals(name))return self==args[0];
                    if("hashCode".equals(name))return System.identityHashCode(self);
                    if("toString".equals(name))return "SeatPopupCcnc";
                    if(args!=null&&args.length==1&&args[0]!=null)try{
                        Class<?> info=args[0].getClass();
                        info.getMethod("setTouchableInsets",int.class).invoke(args[0],3);   // TOUCHABLE_INSETS_REGION
                        Object region=info.getField("touchableRegion").get(args[0]);
                        region.getClass().getMethod("set",Rect.class).invoke(region,new Rect(left,top,right,bottom));
                    }catch(Exception unavailable){}catch(LinkageError unavailable){}
                    return null;
                }
            });
            observer.getClass().getMethod("addOnComputeInternalInsetsListener",listener).invoke(observer,says);
            return true;
        }catch(Exception unavailable){return false;}catch(LinkageError unavailable){return false;}
    }
}
