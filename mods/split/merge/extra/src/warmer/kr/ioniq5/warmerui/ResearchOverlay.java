/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import android.content.Context;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.Paint;
import android.graphics.Canvas;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.RelativeLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import kr.blackr.split.core.ClimateWishes;
import kr.blackr.split.core.SeatCycle;

/**
 * Experimental OEM-resource overlay. Not wired into an HMG module or installed.
 * The caller must supply independently verified live session, camera, call,
 * climate capability and sensor freshness checks via Controller. This class
 * does not verify firmware signatures, observe the OEM service, or obtain such
 * proofs and cannot safely run against a real car without those components.
 */
public final class ResearchOverlay {
    private static final int OEM_LAYOUT=0x7f0300b7, OEM_REAR_LAYOUT=0x7f0300b6;
    // Original content is normally hosted inside an AlertDialog. When attached
    // directly as a system overlay it has no dialog chrome or background.
    // Climate's co_bg_popup is a day/night-qualified nine-patch; resolve it
    // from this pinned Climate context rather than shipping its asset.
    private static final int OEM_BUTTON_LAYOUT=0x7f03000d;
    private static final int HEAT_LED=0x7f0201b5, VENT_LED=0x7f0201c2;
    private static final long REFRESH_MS=200;
    public interface Controller {
        /** Only true for the current authenticated CarPlay session and a safe display. */
        boolean safeNow();
        /** Must return null unless the current state is independently proven authoritative. */
        Snapshot snapshot();
        /** Validate the exact snapshot again immediately before it is used. */
        boolean snapshotValidated(Snapshot snapshot);
        /** Independently prove that the attached panel is visible above the live CarPlay surface. */
        boolean overlayVerified(View root);
        boolean setSeat(boolean driver, int state);
        default boolean setRearSeat(boolean left, boolean heat,int state){return false;}
        default boolean refusalDefinitelyNotSent(){return false;}
        default boolean controlsAvailable(){return true;}
        boolean wheelPress();
        /** True when the release request was accepted by the transport. This
         * is not a physical switch/actuator acknowledgement. */
        boolean wheelRelease();
        /** Notify the hook to consider safe, one-shot OEM recovery; never run it blindly. */
        void onPanelFailure();
        default void onClosed(){}
        /** changed: run on any thread when the car says something new. */
        default void listen(Runnable changed){}
    }

    public static final class Look { public final boolean rounded; public Look(boolean rounded){this.rounded=rounded;} }
    /** A button as it is seen. */
    static abstract class Tile extends View {
        Tile(Context c){super(c);}
        abstract void render(int state,int option);
        abstract void renderWheel(boolean enabled);
    }

    public interface AsyncListener { void ready(); void failed(); void closedByUser(); }
    public static final class Snapshot {
        public final long atElapsed; public final int driverOption, passengerOption, driverState, passengerState;
        public final boolean wheelSupported, wheelOn, ascending; public final int[] rear;
        public Snapshot(long at, int dOpt, int pOpt, int dState, int pState,
                        boolean wheelSupported, boolean wheelOn, boolean ascending) {
            this(at,dOpt,pOpt,dState,pState,wheelSupported,wheelOn,ascending,null);
        }
        public Snapshot(long at,int dOpt,int pOpt,int dState,int pState,boolean supported,boolean on,boolean asc,int[] rear){
            atElapsed=at;driverOption=dOpt;passengerOption=pOpt;driverState=dState;passengerState=pState;wheelSupported=supported;wheelOn=on;ascending=asc;
            this.rear=rear==null?null:rear.clone();
        }
        /** The twelve numbers of ClimateBridgeState. */
        public int[] packed(){
            boolean r=rear!=null;
            return new int[]{driverOption,passengerOption,driverState,passengerState,wheelSupported?1:0,wheelOn?1:0,ascending?1:0,r?1:0,r?rear[0]:0,r?rear[1]:0,r?rear[2]:0,r?rear[3]:0};
        }
    }
    private final Controller controller; private final WindowManager wm; private final Handler main;
    private final View root, wheel; private final View[] seats=new View[4], rearSeats=new View[4]; private final boolean hasRear; private final Method paint, paintWheel;
    private final Tile[] seatTiles=new Tile[4], rearTiles=new Tile[4];
    private Tile wheelTile;
    /** Null in every other look. */
    private SeatPopupCcnc ccnc; private WindowManager.LayoutParams window;
    private static final long WHEEL_RELEASE_WATCHDOG_MS=500;
    private final Runnable wheelReleaseWatchdog=new Runnable(){public void run(){
        if(wheelDown&&!releaseAttempted){
            try{android.util.Log.i("WARMER_DIAG","wheel_watchdog=release_requested");}catch(Throwable ignored){}
            releaseWheel();
        }
    }};
    private boolean live, wheelDown, releaseAttempted, committed, failureReported;
    /** What was pressed is shown at once and counted on from; the car's own state comes back when it does not take it. */
    private final ClimateWishes wishes=new ClimateWishes(false);
    /** The finger is on the wheel's button, but its press waits for the answer to the one before. */
    private boolean wheelLater;
    private static final long WHEEL_TAP_MS=100;
    private final ClimateWishes.Car sender=new ClimateWishes.Car(){
        public boolean seat(int seat,boolean heat,int target){
            if(!controller.safeNow())return false;
            return (seat<2?controller.setSeat(seat==0,target):controller.setRearSeat(seat==2,heat,target))||!controller.refusalDefinitelyNotSent();
        }
        public boolean wheel(){return !wheelDown&&controller.safeNow()&&wheelGo(WHEEL_TAP_MS);}
    };
    private AsyncListener asyncListener; private Runnable attachPoll; private long attachDeadline;
    private long snapshotMissingSince=-1; private boolean paintedOnce; private final Runnable refresh = new Runnable() {
        public void run() { if (!live) return; try { update(); if (live) main.postDelayed(this, (wishes.pending(SystemClock.elapsedRealtime()) || snapshotMissingSince>=0) ? 50 : REFRESH_MS); }
        catch(Throwable failure) { fail("refresh_exception"); } }
    };
    private ResearchOverlay(Context context, Controller controller, boolean hasRear, Snapshot initial, Look look) throws Exception {
        this.hasRear=hasRear;
        this.controller=controller; this.main=new Handler(Looper.getMainLooper());
        Object service=context.getSystemService(Context.WINDOW_SERVICE);
        if (!(service instanceof WindowManager)) throw new IllegalStateException("window service");
        wm=(WindowManager)service;
        final StockNames names=StockNames.now();
        View content=LayoutInflater.from(context).inflate(hasRear?OEM_REAR_LAYOUT:OEM_LAYOUT, null);
        View frontLabel=content.findViewById(names.frontLabel);
        Typeface stockFace=frontLabel instanceof TextView ? ((TextView)frontLabel).getTypeface() : null;
        // The stock dialog provides a title and full-width confirmation control
        // outside the OEM seat layout. Keep the OEM layout itself untouched.
        RelativeLayout chrome=new RelativeLayout(context);
        int cLeft=chrome.getPaddingLeft(), cTop=chrome.getPaddingTop(), cRight=chrome.getPaddingRight(), cBottom=chrome.getPaddingBottom();
        chrome.setBackgroundResource(names.popupBg);
        chrome.setPadding(cLeft,cTop,cRight,cBottom);
        int header=px(context,76), footer=px(context,94);
        RelativeLayout.LayoutParams contentLp=new RelativeLayout.LayoutParams(-1,-1);
        contentLp.topMargin=header; contentLp.bottomMargin=footer;
        chrome.addView(content,contentLp);
        TextView title=new TextView(context);
        title.setTypeface(stockFace,Typeface.BOLD);
        title.getPaint().setFakeBoldText(true);
        // The vehicle's Korean fallback font does not visibly thicken enough
        // with Typeface.BOLD alone; add a small stroke to match the OEM title.
        title.getPaint().setStyle(Paint.Style.FILL_AND_STROKE);
        title.getPaint().setStrokeWidth(context.getResources().getDisplayMetrics().density * 0.65f);
        title.setText("열선/통풍"); title.setTextSize(26); title.setGravity(Gravity.CENTER);
        title.setTextColor(context.getResources().getColor(0x7f07001f));
        RelativeLayout.LayoutParams titleLp=new RelativeLayout.LayoutParams(-1,header);
        titleLp.addRule(RelativeLayout.ALIGN_PARENT_TOP); chrome.addView(title,titleLp);
        root=chrome;
        View mainBg=content.findViewById(names.mainBg);
        if (!(mainBg instanceof RelativeLayout)) throw new IllegalStateException("OEM layout");
        wheel=root.findViewById(names.wheelButton);
        if (wheel==null) throw new IllegalStateException("OEM wheel button");
        ClassLoader cl=context.getClassLoader();
        Class<?> cfgClass=Class.forName("com.hkmc.telematics.service.apps.climate.widget.h", false, cl);
        Class<?> buttonClass=Class.forName("com.hkmc.telematics.service.apps.climate.widget.FuncButton", false, cl);
        if(!buttonClass.isInstance(wheel)) throw new IllegalStateException("OEM wheel class");
        paintWheel=buttonClass.getMethod("setChecked",boolean.class);
        Constructor<?> cfgCtor=cfgClass.getConstructor(int.class);
        Constructor<?> btnCtor=buttonClass.getConstructor(Context.class,cfgClass);
        Method layout=cfgClass.getMethod("av",int.class), icon=cfgClass.getMethod("ax",int.class), led=cfgClass.getMethod("az",int.class);
        paint=buttonClass.getMethod("a",boolean.class,int.class,boolean.class);
        int[] ids={0x7f06001c,0x7f06001d,0x7f06001e,0x7f06001f};
        int[] icons={0x7f0202fb,0x7f0202fa,0x7f0202fd,0x7f0202fc};
        RelativeLayout container=(RelativeLayout)mainBg;
        for (int i=0;i<4;i++) {
            Object cfg=cfgCtor.newInstance(ids[i]); layout.invoke(cfg,OEM_BUTTON_LAYOUT);
            icon.invoke(cfg,icons[i]); led.invoke(cfg,(i%2==0)?HEAT_LED:VENT_LED);
            Object obj=btnCtor.newInstance(context,cfg);
            if (!(obj instanceof View)) throw new IllegalStateException("OEM button");
            final int which=i; View view=(View)obj; seats[i]=view;
            RelativeLayout.LayoutParams lp=new RelativeLayout.LayoutParams(-2,-2);
            lp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);
            lp.leftMargin=hasRear?(i<2?21:327):(i<2?100:406);
            int option=i<2?initial.driverOption:initial.passengerOption;
            boolean both=option==5||option==6;lp.topMargin=both?(i%2==0?84:297):183;
            container.addView(view,lp);
            view.setOnClickListener(new View.OnClickListener(){public void onClick(View ignored){seat(which);}});
        }
        if(hasRear) {
            int[] rearIds={0x7f060020,0x7f060021,0x7f060022,0x7f060023};
            for(int i=0;i<4;i++) {
                Object cfg=cfgCtor.newInstance(rearIds[i]);layout.invoke(cfg,OEM_BUTTON_LAYOUT);
                icon.invoke(cfg,icons[i]);led.invoke(cfg,(i%2==0)?HEAT_LED:VENT_LED);
                View view=(View)btnCtor.newInstance(context,cfg);rearSeats[i]=view;
                RelativeLayout.LayoutParams lp=new RelativeLayout.LayoutParams(-2,-2);
                lp.addRule(RelativeLayout.ALIGN_PARENT_LEFT);lp.leftMargin=i<2?546:771;
                int option=initial.rear[i/2];
                // Two-step option: call the stock FuncButton visibility helper.
                if(option==1 || option==5)buttonClass.getMethod("ay").invoke(view);
                boolean both=option==5||option==6;lp.topMargin=both?(i%2==0?84:297):183;
                container.addView(view,lp);final int index=i;
                view.setOnClickListener(new View.OnClickListener(){public void onClick(View v){rearSeat(index);}});
            }
        }
        wheel.setOnTouchListener(wheelTouch);
        controller.listen(new Runnable(){public void run(){main.post(new Runnable(){public void run(){
            // Not before the window is known to be there: the look at it (attachPoll) starts the refreshing.
            if(live&&attachPoll==null)refreshIn(0);
        }});}});
        if(look!=null){
            // Only the picture is another one: the stock widgets stay beside it and are told every state as below.
            content.setVisibility(View.INVISIBLE);chrome.removeView(title);chrome.setBackground(null);
            ccnc=new SeatPopupCcnc(context,look,stockFace,initial,hasRear,SeatPopupCcnc.sounding(wheelTouch),new SeatPopupCcnc.Actions(){
                public void seat(int index){ResearchOverlay.this.seat(index);}
                public void rearSeat(int index){ResearchOverlay.this.rearSeat(index);}
                public void close(){closeByUser();}
                public void failed(){main.post(new Runnable(){public void run(){if(live)fail("picture");}});}
            });
            System.arraycopy(ccnc.keys,0,seatTiles,0,4);wheelTile=ccnc.keys[SeatPopupCcnc.WHEEL];
            if(hasRear)System.arraycopy(ccnc.keys,SeatPopupCcnc.REAR_KEYS,rearTiles,0,4);
            chrome.addView(ccnc,new RelativeLayout.LayoutParams(-1,-1));
            return;
        }
        Button close=new Button(context); close.setText("확인");
        close.setTypeface(stockFace,Typeface.BOLD);
        close.getPaint().setFakeBoldText(true);
        close.setTextSize(24);
        close.setTextColor(context.getResources().getColor(0x7f07001f));
        close.setBackgroundResource(names.bottomButton); // OEM day/night bottom-button selector
        RelativeLayout.LayoutParams closeLp=new RelativeLayout.LayoutParams(px(context,hasRear?428:224),px(context,62));
        closeLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);
        closeLp.addRule(RelativeLayout.CENTER_HORIZONTAL);closeLp.bottomMargin=px(context,16);
        chrome.addView(close,closeLp);close.setOnClickListener(new View.OnClickListener(){public void onClick(View v){closeByUser();}});
        // Keep the stock widgets available for their firmware-specific state
        // renderer while presenting our own controls and using the same commands.
        content.setVisibility(View.INVISIBLE);
        boolean light=(context.getResources().getConfiguration().uiMode & 48)==16;
        int surface=light?0xff45545f:0xff26343e;
        int tile=light?0xff50616d:0xff354651;
        android.graphics.drawable.GradientDrawable panelBackground=new android.graphics.drawable.GradientDrawable();
        panelBackground.setColor(surface);panelBackground.setCornerRadius(px(context,26));
        chrome.setBackground(panelBackground);
        title.setText("열선 / 통풍");title.setTypeface(stockFace,Typeface.NORMAL);
        title.getPaint().setFakeBoldText(false);title.getPaint().setStyle(Paint.Style.FILL);
        title.setTextColor(0xfff3f5f4);
        View divider=new View(context);divider.setBackgroundColor(0x668899aa);
        RelativeLayout.LayoutParams dividerLp=new RelativeLayout.LayoutParams(-1,dp(context,1));
        dividerLp.topMargin=header-1;dividerLp.leftMargin=px(context,31);dividerLp.rightMargin=px(context,31);
        chrome.addView(divider,dividerLp);
        close.setTypeface(stockFace,Typeface.NORMAL);close.getPaint().setFakeBoldText(false);
        close.setTextColor(0xfff3f5f4);
        android.graphics.drawable.GradientDrawable closeBackground=new android.graphics.drawable.GradientDrawable();
        closeBackground.setColor(tile);closeBackground.setCornerRadius(dp(context,8));close.setBackground(closeBackground);
        LinearLayout body=new LinearLayout(context);body.setOrientation(LinearLayout.HORIZONTAL);
        RelativeLayout.LayoutParams bodyLp=new RelativeLayout.LayoutParams(-1,-1);
        bodyLp.topMargin=header;bodyLp.bottomMargin=footer;bodyLp.leftMargin=dp(context,12);bodyLp.rightMargin=dp(context,12);
        chrome.addView(body,bodyLp);
        body.addView(makeFront(context,tile),new LinearLayout.LayoutParams(0,-1,1));
        if(hasRear){
            View separator=new View(context);separator.setBackgroundColor(0x668899aa);
            body.addView(separator,new LinearLayout.LayoutParams(px(context,1),-1));
            body.addView(makeRear(context,tile),new LinearLayout.LayoutParams(0,-1,1));
        }
        View bottomLine=new View(context);bottomLine.setBackgroundColor(0x668899aa);
        RelativeLayout.LayoutParams bottomLp=new RelativeLayout.LayoutParams(-1,px(context,1));
        bottomLp.addRule(RelativeLayout.ALIGN_PARENT_BOTTOM);bottomLp.bottomMargin=footer;
        bottomLp.leftMargin=bottomLp.rightMargin=px(context,31);chrome.addView(bottomLine,bottomLp);
        if (root.findViewById(names.frontLabel) instanceof TextView)
            ((TextView)root.findViewById(names.frontLabel)).setText("열선 및 통풍");
    }
    private final View.OnTouchListener wheelTouch=new View.OnTouchListener(){public boolean onTouch(View v,MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:pressWheel();v.setPressed(wheelHeld());return true;
            case MotionEvent.ACTION_MOVE:v.setPressed(wheelHeld()&&e.getX()>=0&&e.getY()>=0&&e.getX()<v.getWidth()&&e.getY()<v.getHeight());return true;
            case MotionEvent.ACTION_UP:case MotionEvent.ACTION_CANCEL:v.setPressed(false);if(wheelLater)wheelLater=false;else releaseWheel();return true;
            default:return true;
        }
    }};
    /** Consuming the touch bypasses the normal pressed drawable state. */
    private boolean wheelHeld(){return live&&(wheelLater||wheelDown&&!releaseAttempted);}
    private void closeByUser(){AsyncListener l=asyncListener;if(l!=null)try{l.closedByUser();}catch(Throwable ignored){}leave();}
    private LinearLayout section(Context c,String heading) {
        LinearLayout column=new LinearLayout(c);column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);TextView label=new TextView(c);
        label.setText(heading);label.setTextSize(18);label.setTextColor(0xffd5dce0);label.setGravity(Gravity.CENTER);
        column.addView(label,new LinearLayout.LayoutParams(-1,dp(c,32)));return column;
    }
    private LinearLayout row(Context c) {
        LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER);row.setOrientation(LinearLayout.HORIZONTAL);
        return row;
    }
    private void addTile(LinearLayout row,Tile view) {
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(px(row.getContext(),182),px(row.getContext(),86));
        lp.setMargins(dp(row.getContext(),8),dp(row.getContext(),4),dp(row.getContext(),8),dp(row.getContext(),4));
        row.addView(view,lp);
    }
    private void addSeatNames(LinearLayout area,String left,String right) {
        Context c=area.getContext();LinearLayout names=row(c);
        for(String name:new String[]{left,right}) {
            TextView label=new TextView(c);label.setText(name);label.setTextColor(0xffd5dce0);
            label.setTextSize(13);label.setGravity(Gravity.CENTER);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(px(c,182),px(c,28));
            lp.setMargins(dp(c,8),0,dp(c,8),0);names.addView(label,lp);
        }
        area.addView(names);
    }
    private View makeFront(final Context c,int color) {
        LinearLayout area=section(c,"앞좌석");LinearLayout heat=row(c),vent=row(c);
        addSeatNames(area,"운전석","동승석");
        for(int side=0;side<2;side++) {
            final int h=side*2,v=h+1;
            seatTiles[h]=new ClimateTile(c,color,true,false);seatTiles[v]=new ClimateTile(c,color,false,false);
            seatTiles[h].setContentDescription(side==0?"운전석 열선":"동승석 열선");
            seatTiles[v].setContentDescription(side==0?"운전석 통풍":"동승석 통풍");
            seatTiles[h].setOnClickListener(new View.OnClickListener(){public void onClick(View ignored){seat(h);}});
            seatTiles[v].setOnClickListener(new View.OnClickListener(){public void onClick(View ignored){seat(v);}});
            addTile(heat,seatTiles[h]);addTile(vent,seatTiles[v]);
        }
        area.addView(heat);wheelTile=new ClimateTile(c,color,true,true);wheelTile.setContentDescription("핸들 열선");
        LinearLayout wheelRow=row(c);addTile(wheelRow,wheelTile);area.addView(wheelRow);area.addView(vent);
        wheelTile.setOnTouchListener(wheelTouch);
        return area;
    }
    private View makeRear(Context c,int color) {
        LinearLayout area=section(c,"뒷좌석");LinearLayout heat=row(c),vent=row(c);
        addSeatNames(area,"왼쪽","오른쪽");
        for(int side=0;side<2;side++) {
            final int h=side*2,v=h+1;
            rearTiles[h]=new ClimateTile(c,color,true,false);rearTiles[v]=new ClimateTile(c,color,false,false);
            rearTiles[h].setContentDescription(side==0?"뒷좌석 왼쪽 열선":"뒷좌석 오른쪽 열선");
            rearTiles[v].setContentDescription(side==0?"뒷좌석 왼쪽 통풍":"뒷좌석 오른쪽 통풍");
            rearTiles[h].setOnClickListener(new View.OnClickListener(){public void onClick(View ignored){rearSeat(h);}});
            rearTiles[v].setOnClickListener(new View.OnClickListener(){public void onClick(View ignored){rearSeat(v);}});
            addTile(heat,rearTiles[h]);addTile(vent,rearTiles[v]);
        }
        area.addView(heat);area.addView(vent);return area;
    }
    private static final class ClimateTile extends Tile {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final int background;
        private final boolean heat,wheel;private int level,steps=3;private boolean on;
        ClimateTile(Context c,int color,boolean heat,boolean wheel){super(c);background=color;this.heat=heat;this.wheel=wheel;setClickable(true);}
        @Override public void setPressed(boolean pressed) {
            if (isPressed() == pressed) return;
            super.setPressed(pressed);
            invalidate();
        }
        @Override void render(int state,int option){
            steps=(option==1||option==3||option==5)?2:3;
            level=SeatCycle.displayedLevel(option,heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,state);
            invalidate();
        }
        @Override void renderWheel(boolean enabled){on=enabled;invalidate();}
        private RectF iconBounds;
        private void drawClimateSymbol(Canvas canvas, Paint paint, float x, float y, float size, boolean heat, boolean wheel) {
            if (iconBounds == null) iconBounds = new RectF();
            iconBounds.set(x-size/2, y-size/2, x+size/2, y+size/2);
            paint.setStyle(Paint.Style.FILL);
            paint.setFilterBitmap(true);
            canvas.drawBitmap(wheel ? ClimateArtwork.WHEEL : heat ? ClimateArtwork.HEAT : ClimateArtwork.COOL, null, iconBounds, paint);
        }
        @Override protected void onDraw(Canvas canvas){
            super.onDraw(canvas);float w=getWidth(),h=getHeight();
            paint.setStyle(Paint.Style.FILL);paint.setColor(isPressed()?0xff283840:background);
            canvas.drawRoundRect(new RectF(0,0,w,h),h*.12f,h*.12f,paint);
            float alpha=isEnabled()?1f:.4f;int color=(wheel?on:level>0)?(heat?0xffffbc88:0xff8ee2fa):0xfff3f5f4;
            paint.setColor(color);paint.setAlpha((int)(255*alpha));paint.setStrokeWidth(Math.max(2,h*.045f));paint.setStrokeCap(Paint.Cap.ROUND);paint.setStyle(Paint.Style.STROKE);
            float cx=w*(wheel?.38f:.42f),cy=h*.5f,r=h*.22f;
            drawClimateSymbol(canvas,paint,cx,cy,r*2,heat,wheel);
            paint.setStyle(Paint.Style.FILL);
            if(wheel){paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(h*.22f);canvas.drawText(on?"ON":"OFF",w*.75f,cy+h*.08f,paint);}
            else for(int i=0;i<steps;i++){
                paint.setColor(i<level?color:0xff82919a);paint.setAlpha((int)(255*alpha));
                float y=cy+(steps-1)*h*.10f-i*h*.20f;
                canvas.drawRoundRect(new RectF(w*.74f,y-h*.035f,w*.90f,y+h*.035f),h*.035f,h*.035f,paint);
            }
        }
    }
    private static int px(Context c,int reference){
        float scale=Math.min(c.getResources().getDisplayMetrics().widthPixels/1920f,
                c.getResources().getDisplayMetrics().heightPixels/720f);
        return Math.max(1,Math.round(reference*scale));
    }
    private static int dp(Context c,int v){return (int)(v*c.getResources().getDisplayMetrics().density+0.5f);}
    private boolean valid(Snapshot s) {
        long now=SystemClock.elapsedRealtime();
        return s!=null && s.atElapsed>=0 && now>=s.atElapsed && controller.snapshotValidated(s)
            && s.driverOption>=1 && s.driverOption<=6 && s.passengerOption>=1 && s.passengerOption<=6
            && s.driverState>=2 && s.driverState<=8 && s.passengerState>=2 && s.passengerState<=8
            && (!hasRear || s.rear!=null && s.rear.length==4);
    }
    private Snapshot safeSnapshot() {
        try {if (!live || !controller.safeNow()) return null; Snapshot s=controller.snapshot();if(valid(s))return s;
            // The worker had news just between the two questions.
            s=controller.snapshot();return valid(s)?s:null;}
        catch(Throwable unavailable){return null;}
    }
    private void refreshIn(long ms){main.removeCallbacks(refresh);main.postDelayed(refresh,ms);}
    private void update() throws Exception {
        Snapshot s=safeSnapshot();
        long now=SystemClock.elapsedRealtime();
        if(s==null){
            // Keep only already-painted pixels briefly while a state callback
            // invalidates the cache. Never accept control input while blind.
            if(paintedOnce && now>=0 && (snapshotMissingSince<0 || now>=snapshotMissingSince)) {
                if(snapshotMissingSince<0) snapshotMissingSince=now;
                if(now-snapshotMissingSince<=800) {
                    for(View v:seats) if(v!=null)v.setEnabled(false);
                    for(View v:rearSeats) if(v!=null)v.setEnabled(false);
                    for(View v:seatTiles) if(v!=null)v.setEnabled(false);
                    for(View v:rearTiles) if(v!=null)v.setEnabled(false);
                    setWheelEnabled(false);
                    return;
                }
            }
            fail("refresh_snapshot");return;
        }
        snapshotMissingSince=-1;paintedOnce=true;
        wishes.car(s.packed(),now);wishes.send(now,sender);
        // From here on the car's state with the wishes over it.
        final int[] shown=wishes.shown(now);
        if(ccnc!=null)ccnc.arrange(s);
        boolean controls=controller.controlsAvailable();
        for(int i=0;i<4;i++) {
            boolean driver=i<2, heat=(i%2)==0; int opt=driver?s.driverOption:s.passengerOption;
            int current=shown[driver?2:3];
            int next=SeatCycle.next(opt,heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,current,true,s.ascending);
            seats[i].setVisibility(next<0?View.INVISIBLE:View.VISIBLE);
            seats[i].setEnabled(controls && next>=0);
            seatTiles[i].setVisibility(next<0?View.INVISIBLE:View.VISIBLE);
            seatTiles[i].setEnabled(controls && next>=0);
            seatTiles[i].render(current,opt);
            if(next>=0) paint.invoke(seats[i],heat,current, heat?(opt==1||opt==5):(opt==3||opt==5));
        }
        if(hasRear) {
            for(int i=0;i<4;i++) {
                int side=i/2,opt=s.rear[side],current=shown[10+side];boolean heat=i%2==0;
                int next=SeatCycle.next(opt,heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,current,true,s.ascending);
                rearSeats[i].setVisibility(next<0?View.INVISIBLE:View.VISIBLE);
                rearSeats[i].setEnabled(controls&&next>=0);
                rearTiles[i].setVisibility(next<0?View.INVISIBLE:View.VISIBLE);
                rearTiles[i].setEnabled(controls&&next>=0);
                rearTiles[i].render(current,opt);
                if(next>=0)paint.invoke(rearSeats[i],heat,current,heat?(opt==1||opt==5):(opt==3||opt==5));
            }
        }
        setWheelEnabled(controls&&s.wheelSupported);wheel.setVisibility(s.wheelSupported?View.VISIBLE:View.INVISIBLE);
        wheelTile.setVisibility(s.wheelSupported?View.VISIBLE:View.INVISIBLE);
        if(s.wheelSupported) {paintWheel.invoke(wheel,shown[5]==1);wheelTile.renderWheel(shown[5]==1);}
    }
    /** The places of the front seats, then of the rear ones, are the actions 1..8. */
    private void seat(int i){press(i+1);}
    private void rearSeat(int i){press(i+5);}
    /** Shown and sent before this returns. */
    private void press(int action){
        if(!live||wishes.press(action,SystemClock.elapsedRealtime())==0)return;
        try{update();if(live)refreshIn(50);}catch(Throwable e){fail();}
    }
    private void setWheelEnabled(boolean enabled){
        if(!enabled){wheel.setPressed(false);wheelLater=false;}
        // Disabled Android views may stop delivering ACTION_UP. Preserve the
        // OEM down/up pair before disabling any active touch target.
        if(!enabled&&wheelDown&&!releaseAttempted){
            try{android.util.Log.i("WARMER_DIAG","wheel_release=before_disable");}catch(Throwable ignored){}
            releaseWheel();
        }
        wheel.setEnabled(enabled);
        wheelTile.setEnabled(enabled);
    }
    private void pressWheel() {
        Snapshot s=safeSnapshot();if(s!=null&&!s.wheelSupported)return;
        // The button only turns the heating over: the next press goes out when the car has answered this one.
        if(wheelDown||s==null||wishes.wheelPending(SystemClock.elapsedRealtime())){wheelLater=true;press(9);return;}
        try {
            if (!controller.safeNow()) return;
            wishes.car(s.packed(),SystemClock.elapsedRealtime());
            if(wheelGo(WHEEL_RELEASE_WATCHDOG_MS)){wishes.wheelPressed(SystemClock.elapsedRealtime());update();if(live)refreshIn(50);}
        } catch(Throwable e){releaseWheel();fail("wheel_exception");}
    }
    /** Presses, and lets go after so long unless the finger does before. False: certainly nothing was sent. */
    private boolean wheelGo(long letGoAfter){
        // Arm release *before* the call: the controller might send DOWN
        // and then throw or report failure before returning.
        wheelDown=true;releaseAttempted=false;
        boolean held=false;
        try{
            if(controller.wheelPress()){held=main.postDelayed(wheelReleaseWatchdog,letGoAfter);return true;}
        }finally{if(!held)releaseWheel();}
        if(!controller.refusalDefinitelyNotSent())return true;
        wheelDown=false;return false;
    }
    private void releaseWheel(){
        wheel.setPressed(false);
        if(wheelTile!=null)wheelTile.setPressed(false);
        if(!wheelDown||releaseAttempted)return;
        main.removeCallbacks(wheelReleaseWatchdog);
        // The OEM setter has no actuator ACK. Attempt only once; a failed IPC
        // can still have been delivered and repeating may have unknown effects.
        releaseAttempted=true;
        boolean releaseTransportCompleted=false;
        try{releaseTransportCompleted=controller.wheelRelease();}catch(Throwable ignored){}
        if(releaseTransportCompleted)wheelDown=false;
    }
    public boolean wheelReleaseTransportPending(){return wheelDown;}
    public boolean attachedAndUsable(){
        try{return live && root.getWindowToken()!=null && safeSnapshot()!=null && controller.overlayVerified(root);}
        catch(Throwable noProof){return false;}
    }
    /** Hook calls this only after it has successfully suppressed OEM mD(). */
    public void markSuppressionCommitted(){committed=true;if(asyncListener==null&&!attachedAndUsable())fail();}
    private void fail(){fail("other");}
    private void fail(String reason){
        try { android.util.Log.i("WARMER_DIAG", "panel_failure="+reason); } catch(Throwable ignored) {}
        dispose();
        if(!failureReported){failureReported=true;
            if(asyncListener!=null)try{asyncListener.failed();}catch(Throwable ignored){}
            else if(committed)try{controller.onPanelFailure();}catch(Throwable ignored){}
        }
    }
    public void dispose(){if(stop())remove();}

    public void leave(){
        // What a seat still waits for goes out before the car is let go.
        if(live)try{wishes.sendLast(SystemClock.elapsedRealtime(),sender);}catch(Throwable ignored){}
        if(!stop())return;
        try{
            if(ccnc!=null&&ccnc.leave()){
                window.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;wm.updateViewLayout(root,window);
                if(main.postDelayed(new Runnable(){public void run(){remove();}},SeatPopupCcnc.GO_MS))return;
            }
        }catch(Throwable unavailable){}
        remove();
    }
    private boolean stop(){if(!live)return false;live=false;main.removeCallbacks(refresh);main.removeCallbacks(wheelReleaseWatchdog);if(attachPoll!=null)main.removeCallbacks(attachPoll);releaseWheel();try{controller.onClosed();}catch(Throwable ignored){}return true;}
    private void remove(){try{wm.removeViewImmediate(root);}catch(Throwable ignored){}}
    /** The window of the look at hand; before: that of the others. */
    private WindowManager.LayoutParams place(WindowManager.LayoutParams before){return window=ccnc==null?before:ccnc.window();}


    public static ResearchOverlay beginAsync(Context c,Controller controller,AsyncListener listener,long timeoutMs){return beginAsync(c,controller,listener,timeoutMs,null);}
    /** look: null for the popup as it always looked. */
    public static ResearchOverlay beginAsync(Context c,Controller controller,AsyncListener listener,long timeoutMs,Look look){
        if(c==null||controller==null||listener==null||timeoutMs<1||timeoutMs>10000||Looper.myLooper()!=Looper.getMainLooper())return null;
        ResearchOverlay panel=null;
        try {
            if(!controller.safeNow())return null;
            Snapshot initial=controller.snapshot();if(initial==null||!controller.snapshotValidated(initial))return null;
            boolean useRear=initial.rear!=null&&initial.rear.length==4&&(initial.rear[0]>=1&&initial.rear[0]<=6||initial.rear[1]>=1&&initial.rear[1]<=6);
            panel=new ResearchOverlay(c,controller,useRear,initial,look);final ResearchOverlay p=panel;p.asyncListener=listener;
            WindowManager.LayoutParams lp=new WindowManager.LayoutParams(px(c,p.hasRear?1190:630),px(c,548),WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                    |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,PixelFormat.TRANSLUCENT);
            lp.flags|=WindowManager.LayoutParams.FLAG_DIM_BEHIND;lp.dimAmount=.6f;lp.gravity=Gravity.CENTER;lp=p.place(lp);p.live=true;p.wm.addView(p.root,lp);p.update();if(!p.live)return null;
            long now=SystemClock.elapsedRealtime();if(now<0||now>Long.MAX_VALUE-timeoutMs){p.dispose();return null;}
            p.attachDeadline=now+timeoutMs;
            p.attachPoll=new Runnable(){public void run(){
                if(!p.live)return;
                try {
                    if(!p.controller.safeNow()){p.fail();return;}
                    if(p.attachedAndUsable()){
                        p.attachPoll=null;p.main.postDelayed(p.refresh,REFRESH_MS);
                        p.asyncListener.ready();return;
                    }
                    long now=SystemClock.elapsedRealtime();
                    if(now<0||now>=p.attachDeadline||!p.main.postDelayed(this,16)){p.fail();}
                }catch(Throwable error){p.fail();}
            }};
            if(!p.main.postDelayed(p.attachPoll,16)){p.dispose();return null;}
            return p;
        }catch(Throwable error){if(panel!=null)panel.dispose();return null;}
    }
    /** Returns null on any failure; it never changes another window's state. */
    public static ResearchOverlay attach(Context c,Controller controller) {return attach(c,controller,null);}
    public static ResearchOverlay attach(Context c,Controller controller,Look look) {
        if(c==null||controller==null||Looper.myLooper()!=Looper.getMainLooper())return null;
        ResearchOverlay panel=null;
        try {
            if(!controller.safeNow())return null;
            Snapshot initial=controller.snapshot();if(initial==null||!controller.snapshotValidated(initial))return null;
            panel=new ResearchOverlay(c,controller,false,initial,look);
            WindowManager.LayoutParams p=new WindowManager.LayoutParams(px(c,630),px(c,548),
                    WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
                    PixelFormat.TRANSLUCENT);
            p.flags|=WindowManager.LayoutParams.FLAG_DIM_BEHIND;p.dimAmount=.6f;p.gravity=Gravity.CENTER; p=panel.place(p); panel.live=true; panel.wm.addView(panel.root,p); panel.update();
            if(!panel.attachedAndUsable()){panel.dispose();return null;}
            panel.main.postDelayed(panel.refresh,REFRESH_MS);return panel;
        } catch(Throwable failure) { if(panel!=null)panel.dispose();return null; }
    }
    static final class ClimateArtwork {
        private static android.graphics.Bitmap mask(String encoded) {
            byte[] data = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT);
            return android.graphics.BitmapFactory.decodeByteArray(data, 0, data.length).extractAlpha();
        }
        static final android.graphics.Bitmap WHEEL = mask("iVBORw0KGgoAAAANSUhEUgAAAB0AAAAdCAYAAABWk2cPAAACmUlEQVR42sWXPWgUQRTHf+cJuSQm4TAaIggnKAQloATkxEIURPws0igohMNKAhYWdsJBGhsLOYKNlZ3aqcHC5gohJn4cFidWBsTiFIULh0aL8Ld5S96tu3t7GOPAMLtvZ+b/vv5vZjOS2Oi2aR32yG40aBF4BeRD8hpQ+Vegd4Ah4HlIkSHgNLBzvUFLtjlAr4EFigTt0d+CDgLbXRxvRFhddIpgz8Vw3NOAHgFmgXlgCTgIrAIzwLLNmQOu2Pc5ky3bnCWbv9YkxfW8pLuSvmutNSRN2PespA/WB9y6kslqcXvHWbrbkuMy0GfaXwLGgdcR8/fZ2JMqUBGa7JFUd5ZNJnij4qzqcR4KPFAyj7Sti9po0QDrkgoJgEjqdwDFGGXoBHrNWTjWATDoNQOoONmIUyYxpnmLIZZ177vk7Rv3vMtlcCJPDwN7gXfAvS7KYMDLZyHOpqq9R22cB1opQS86nn6KOADOdsreJxbPqZSx9LzsDcmKocRq65sd/hYbGzFWjQGnLAQ54DOwYKFYDc19kZanAVVORvB21jI6aL5KLUq6EGHRdaPdRBJl7tsm0/Y+LOmmpKYDath7MDadAlVJ591+9bhwZdx15Qzw2NyWs6z8YUn1Efhirv/lHDUM9BtFClYygzUDQB04FHa/j+lT4KXV0Zad/AvAW+ArsJJwXRm0A/sAcNwM6AMeRsT7j4o05SrSeJdZHPQZV0ZH05TBrIttQ9KxLgFvuQSLPSiihCOmZZA401EnRagXnLKSVE6an7RJNUSLq5L2S9ohaatR6YSk2yE6lTt5pJO7yhH8bJgnmmpvVVOiYxgyKW74BWASOGdVKWfyn8A3u+M+iLv5RbVMl78V24BRo1rLivxKt3fXzP/4l/kNLnDFGPhvkiUAAAAASUVORK5CYII=");
        static final android.graphics.Bitmap HEAT = mask("iVBORw0KGgoAAAANSUhEUgAAABoAAAAaCAYAAACpSkzOAAACLElEQVR42t2WPWuUQRDHf5fnNHcGOQ5ShRDEUgQ1IJwoqbQ4zkbQKtV9Ab+ARUStbJRckUaw0i8gFkKQFAFBwSOF2EgIKYIBBTXkDTzHwln4Z9m9e6oUDiw7+99nZnbn7dmKmXEcNMYxUWyoC7SAQrAm0EvI9oB6aUtmpmPdR+Hrwsx6jrXku65jvUg+O8aiEwZ66vNloOP8kuzf9bkDTJa5UMWTYQpYjfbmgFdAQ7CHwKwYB/gJXCoboxkXUOEbie9nE9jJTKxuAs+A8xqjcfF7X3xbl7jVBe871s3EZNrMftg/uq8xOsyc9oLw+4n9z1GGBjoTufxIMnz0uSGu6Mt+K6FwHhikknlYHb2UOD2Wm75OZN3iiKzbBLZzhn6LgmuCP5KbTjv/XA61kDDUBk47vxUbGgBvROm489uiVDNRy0HjdBF4IrLvUi1oJnHbIgo+cgg9JMBZ4IXg34H1lKF5qaN96Q4hg75I7XQkiYLhB8A5YEeSaTc2VIjwouBLkt7fnL8dJdGhd5frwB5QA04Ba7mm2k00ypZjTcEmHNNGe9WL9KvPu2bWDvuxoSJT6UUJ7I4rD0Y+mdlU2K9mgqqpfSv4eQRN+HzgMV3RWqoOEWwD99znZWlH+Pd68GGGtqR+DgSvyTrma87vHUmEEW+GNa+JhiipJZQqH9y2Eeqn7ONkAfjgwicSg2gd2s5yHNdKiedWE7jiigaJpvxH1lXgF/A29yv/f951fwESYbRA8Jj0fQAAAABJRU5ErkJggg==");
        static final android.graphics.Bitmap COOL = mask("iVBORw0KGgoAAAANSUhEUgAAABsAAAAbCAYAAACN1PRVAAACI0lEQVR42r3WP2tUQRQF8N+6RncjEhALxT8xXSyCIGoliI2ChSJYiCIWljHfQKvoB7CwEcVORBQRLWxERLRSMBoV0kUIRJAghOwaojybGxgf7+2+LIsDl3kzb2bO3HPPzJ1almX+V1nX4d+WsL6V9QV9w7iJkWh/wkUs99uzYTxKgGAMJ1DvJ1g9PGqWjP3TT7CdOY/aSf28YO5QPwXSLACG03iGF1Hv6QVsFl+7jL+Ha8FAM+qHJaodw20cLvPsDKYKJm6ORfeVMDCe66vjDi5hohON54KqqYS+l9jbweNTufYu7K4as5kAPRDtedzPxa7dATxbq0A2RoxWhTIZ4FcKBDSTmzuLb2h1A9uK83iTxGgkDjw8jkOeHo3LuTUOBo2D+FF2XV3F2RJP98eOV3d+DEfwCgvJuBE8DVG1UsGlYNsLgNoJXYO5fwvhZZ76uwG0En3vi2hcLgh6GpdWhXM7Ht4uYgBz+FIEtoAnJYu0g65OpY6Tub7p1IG8QCZDbe2cAK7n4lKW/0bxHY2g/d0/2SLLsjLbFqaijWZZtpRl2c+wpSzLjqdjal2eBRO4UPGe3YQd+BUC+YxD3TJ1mkgnI5W0KgIuBoXwscqzIFXnXKhqsSJYIzwbwuu1XFfzuBGBbgQ1aZ3/biQZooUPawGDW3gQO10JL1frtAwkJpLqdH6xWoV3YxNHsQG/KyTjZbwtor7W4yO13ssDaJ3eSk8vrb9+NcZxKqZcYwAAAABJRU5ErkJggg==");
    }

}
