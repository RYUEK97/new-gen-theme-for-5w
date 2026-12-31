/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import java.util.Locale;
import kr.blackr.split.climate.ClimateGlyphs;









public final class ClimateOsd {
    public interface Rules {
        boolean wanted();
        boolean rounded();
        /** The climate screen or the popup is there and shows the same. */
        boolean covered();
        /** Asked on a worker: no camera, no call, the screen lit. */
        boolean free();
        /** The status as the climate program holds it now, temperatures included (com.hkmc.datc.DatcStatus), or null. */
        Object latest();
    }
    /** Runs one job after the other away from the main thread. */
    public interface Worker { void run(Runnable job); }
    static final int LEFT=512,TOP=630,WIDTH=896,HEIGHT=90,ROOM=SeatPopupCcnc.SHADOW;
    static final long STAY_MS=5000,LOOK_MS=250,USED_MS=1000,USED_STEP_MS=100;
    private static final int GROUND=0xff263140,EDGE=0xff37414f;

    /** What the band says; read from the car's own status (com.hkmc.datc.DatcStatus). */
    static final class Values {
        final String driver,passenger,fan;final int outlet;
        Values(String driver,String passenger,String fan,int outlet){this.driver=driver;this.passenger=passenger;this.fan=fan;this.outlet=outlet;}
        static int number(Object status,String name)throws Exception{return ((Number)status.getClass().getMethod(name).invoke(status)).intValue();}
        private static String temperature(Object status,String seat,boolean celsius)throws Exception{
            String unit=celsius?"C":"F";
            // 65535 is a number; 0, 1 and 255 are none.
            int state=number(status,"get"+seat+"TempState"+unit);if(state>=0&&state!=65535)return "OFF";
            float t=((Number)status.getClass().getMethod("get"+seat+"Temp"+unit).invoke(status)).floatValue();
            if(Float.isNaN(t)||Float.isInfinite(t))return "OFF";
            if(celsius)return t<15?"LO":t>32.5f?"HI":String.format(Locale.US,"%.1f",t);
            return t<58?"LO":t>95?"HI":Integer.toString(Math.round(t));
        }
        static Values of(Object status)throws Exception{
            int unit=number(status,"getTempUnit"),fan=number(status,"getMainBlowerLevel"),outlet=number(status,"getModeDrive");
            return new Values(temperature(status,"Dr",unit!=2),temperature(status,"Ps",unit!=2),fan>=2&&fan<=9?Integer.toString(fan-1):fan==10?"AUTO":"OFF",outlet>=1&&outlet<=4||outlet==10?outlet:0);
        }
        @Override public String toString(){return driver+" "+outlet+" "+fan+" "+passenger;}
    }

    private final Context context;private final Rules rules;private final Worker worker;private final Handler main=new Handler(Looper.getMainLooper());
    private Band band;private Values values;private long until;private boolean asking;
    /** What the four values were when last looked at, when they were last seen to be others, until when a used key waits for that. */
    private String known;private long otherAt,usedUntil;
    public ClimateOsd(Context context,Rules rules,Worker worker){this.context=context;this.rules=rules;this.worker=worker;}

    /** Every status the car sends, after the stock program had it. */
    public void status(Object status)throws Exception{
        if(!rules.wanted()){hide();return;}
        try{note(status);}catch(Exception unreadable){}
        // The car says for a moment that somebody turned something; a value that changes by itself opens nothing.
        boolean turned=Values.number(status,"getChangeRequest")==1&&Values.number(status,"getClimateScreen")!=1;
        if(!turned&&band==null&&!asking)return;
        if(Values.number(status,"getOperationStatus")==0){hide();return;}
        Values next=Values.of(status);boolean other=values==null||!next.toString().equals(values.toString());values=next;
        if(turned||other)until=SystemClock.elapsedRealtime()+STAY_MS;
        if(band!=null){if(other)band.invalidate();if(turned||other)stay();}
        else if(turned)look();
    }
    /** True when the four values (or the car being on) are others than at the last look. The first look only remembers. */
    private boolean note(Object status)throws Exception{
        String text=Values.number(status,"getOperationStatus")==0?"off":Values.of(status).toString();if(text.equals(known))return false;
        boolean first=known==null;known=text;if(!first)otherAt=SystemClock.elapsedRealtime();
        return !first;
    }
    /** Before the first key: what the values are now. */
    public void prime(){try{Object status=rules.latest();if(status!=null)note(status);}catch(Throwable unreadable){}}
    /** The car said that somebody used the climate keys. The values of that key may come a moment before or after this word. */
    public void used(){
        if(!rules.wanted()){hide();return;}
        usedUntil=SystemClock.elapsedRealtime()+USED_MS;main.removeCallbacks(used);used.run();
    }
    private final Runnable used=new Runnable(){public void run(){
        long time=SystemClock.elapsedRealtime();
        try{
            Object status=rules.latest();
            if(status!=null){
                note(status);
                // Not for a car that is off, and not for the CLIMATE button: its screen comes.
                if(otherAt!=0&&time>=otherAt&&time-otherAt<=USED_MS&&Values.number(status,"getOperationStatus")!=0&&Values.number(status,"getClimateScreen")!=1){
                    otherAt=0;usedUntil=0;values=Values.of(status);until=time+STAY_MS;
                    if(band!=null){band.invalidate();stay();}else look();
                    return;
                }
            }
        }catch(Throwable unreadable){}
        if(time<usedUntil)main.postDelayed(this,USED_STEP_MS);
    }};
    private final Runnable end=new Runnable(){public void run(){hide();}};
    private void stay(){main.removeCallbacks(end);main.postDelayed(end,Math.max(0,until-SystemClock.elapsedRealtime()));}
    private final Runnable again=new Runnable(){public void run(){look();}};
    /** Before it comes and as long as it stands. */
    private void look(){
        if(asking)return;
        if(rules.covered()){hide();return;}
        asking=true;
        worker.run(new Runnable(){public void run(){
            boolean ok=false;try{ok=rules.free();}catch(Throwable unknown){}
            final boolean free=ok;main.post(new Runnable(){public void run(){seen(free);}});
        }});
    }
    private void seen(boolean free){
        if(!asking)return;asking=false;
        if(!free||!rules.wanted()||rules.covered()||SystemClock.elapsedRealtime()>=until){hide();return;}
        // A temperature turned further while the band stands comes in no status.
        if(band!=null)try{
            Object status=rules.latest();
            if(status!=null&&note(status)&&Values.number(status,"getOperationStatus")!=0){otherAt=0;values=Values.of(status);until=SystemClock.elapsedRealtime()+STAY_MS;band.invalidate();stay();}
        }catch(Throwable unreadable){}
        if(band==null&&!show())return;
        main.removeCallbacks(again);main.postDelayed(again,LOOK_MS);
    }
    private boolean show(){
        Band next=null;
        try{
            next=new Band(context);
            WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);add(wm,next);
            band=next;stay();return true;
        }catch(Throwable unavailable){if(next!=null)next.remove();return false;}
    }
    /** The K7's climate program may not lay a window over the others (no SYSTEM_ALERT_WINDOW): there it is the kind that Android 4.4 allows everybody. */
    private static void add(WindowManager wm,Band band){
        WindowManager.LayoutParams p=band.window();
        if(StockNames.now().plainWindow)p.type=WindowManager.LayoutParams.TYPE_TOAST;
        wm.addView(band,p);
    }
    /** At once and without a movement; also when it is not there. */
    public void hide(){
        asking=false;until=0;usedUntil=0;main.removeCallbacks(end);main.removeCallbacks(again);main.removeCallbacks(used);
        Band old=band;band=null;if(old!=null)old.remove();
    }
    boolean shown(){return band!=null;}

    private final class Band extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final float scale,round;private final int room;
        private final ClimateGlyphs.Glyph[] vents=new ClimateGlyphs.Glyph[11];
        Band(Context c){
            super(c);
            android.util.DisplayMetrics screen=c.getResources().getDisplayMetrics();scale=Math.min(screen.widthPixels/1920f,screen.heightPixels/720f);
            round=rules.rounded()?1:0;room=at(ROOM);
            try{paint.setTypeface(kr.blackr.split.core.Fonts.regular(Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}catch(RuntimeException ignored){}
            setContentDescription("온도와 바람");
            setOnClickListener(new OnClickListener(){public void onClick(View v){hide();}});
            SeatPopupCcnc.touchesOnly(this,room,room,room+at(WIDTH),room+at(HEIGHT));
        }
        private int at(int reference){return Math.round(reference*scale);}
        WindowManager.LayoutParams window(){
            WindowManager.LayoutParams p=new WindowManager.LayoutParams(at(WIDTH)+2*room,at(HEIGHT)+room,WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
            p.gravity=Gravity.TOP|Gravity.LEFT;p.x=at(LEFT)-room;p.y=at(TOP)-room;return p;
        }
        void remove(){try{((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(this);}catch(Throwable ignored){}}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            // It goes on below the screen: only the upper corners are seen.
            int save=c.save();c.translate(room,room);float w=at(WIDTH),h=at(HEIGHT+40),corner=16*scale*round,edge=2*scale;
            SeatPopupCcnc.shadow(c,paint,w,h,corner,scale,round);
            ClimateGlyphs.plate(c,paint,0,0,w,h,corner,EDGE);ClimateGlyphs.plate(c,paint,edge,edge,w-2*edge,h,Math.max(0,corner-edge),GROUND);
            c.restoreToCount(save);save=c.save();c.translate(room-LEFT*scale,room-TOP*scale);
            Values v=values;float y=671.5f;
            text(c,v.driver,628.5f,y,Paint.Align.CENTER);text(c,v.passenger,1291.5f,y,Paint.Align.CENTER);
            if(v.outlet>0){
                if(vents[v.outlet]==null)vents[v.outlet]=ClimateGlyphs.vent(v.outlet,(849.5f-93*.86f)*scale,(y-46*.86f)*scale,.86f*scale);
                vents[v.outlet].draw(c,paint,ClimateGlyphs.INK);
            }
            paint.setTextSize(42*scale);float left=1070.5f-(48+paint.measureText(v.fan)/scale)/2;
            ClimateGlyphs.fan((left+20)*scale,y*scale,18.4f*scale).draw(c,paint,ClimateGlyphs.INK);text(c,v.fan,left+48,y,Paint.Align.LEFT);
            c.restoreToCount(save);
        }
        private void text(Canvas c,String text,float x,float y,Paint.Align align){ClimateGlyphs.text(c,paint,text,x*scale,y*scale,42*scale,ClimateGlyphs.INK,align);}
    }
}
