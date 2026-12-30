/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.climate;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Rect;
import android.os.SystemClock;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import kr.blackr.split.core.RightMove;

/** Compact rail. Levels and transitions are driven by the stock feedback snapshot. */
public final class ClimateRail extends LinearLayout {
    public static final int WIDTH=76;
    private final Key[] seats=new Key[2];
    private final View[] titles=new View[2],temps=new View[2];
    private FrameLayout fanGroup;
    private final java.util.IdentityHashMap<View,View[]> parts=new java.util.IdentityHashMap<View,View[]>();
    private final Key wheel;
    private final LinearLayout wheelSlot;
    private final long[] until=new long[2];
    private final boolean[] nextCool=new boolean[2];
    private int[] snapshot;
    private int order;
    private StockClimateFeed feed;
    private boolean preview;
    private TextView driverTemp, passengerTemp, fanValue, acButton, heatButton, syncButton;
    private View driverUp, driverDown, passengerUp, passengerDown, fanUp, fanDown;
    private StockClimateFeed.Values climate;
    private final AirKey airKey;
    private final AutoKey autoKey;
    private final VentKey ventKey;
    private final FrontKey frontKey;
    private final RearKey rearKey;
    private final IntakeKey intakeKey;
    private final TextView warmerButton;
    private final View mediaButton;
    private Runnable mediaToggle;
    private final View appsButton;
    private Runnable appsAction;
    private final java.util.LinkedHashMap<String,View> items=new java.util.LinkedHashMap<>();
    private boolean wheelAllowed=true;
    private String[] selectedIds;
    /** Every text of the bar, for its colour. */
    private final java.util.List<TextView> words=new java.util.ArrayList<>();
    private boolean ccnc;

    public ClimateRail(Context c,ClimateCard.Actions actions){
        super(c);
        setOrientation(VERTICAL);setBackgroundColor(Color.BLACK);setPadding(0,16,0,16);
        LinearLayout driver=seatSlot(c,0,actions), passenger=seatSlot(c,1,actions);
        items.put("temperature",driver);
        View fanArrowUp=arrow(c,true,false,()->adjust(4,1));fanValue=fanLabel(c);View fanArrowDown=arrow(c,false,false,()->adjust(4,2));
        HitArea fanHitUp=new HitArea(c,fanArrowUp),fanHitDown=new HitArea(c,fanArrowDown);
        fanUp=fanHitUp;fanDown=fanHitDown;
        FrameLayout fan=adjustment(c,fanArrowUp,fanValue,fanArrowDown,fanHitUp,fanHitDown,20,30,false);
        items.put("fan",fan);fanGroup=fan;
        acButton=toggle(c,"A/C",9);items.put("ac",acButton);
        heatButton=toggle(c,"HEAT",48);items.put("heater",heatButton);
        syncButton=toggle(c,"SYNC",22);items.put("sync",syncButton);
        autoKey=new AutoKey(c);autoKey.setText("AUTO");autoKey.setTextSize(TypedValue.COMPLEX_UNIT_PX,19);
        autoKey.setGravity(Gravity.CENTER);autoKey.setTextColor(0xfff3f5f4);words.add(autoKey);
        try{autoKey.setTypeface(kr.blackr.split.core.Fonts.regular(android.graphics.Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}catch(RuntimeException ignored){}
        autoKey.setOnClickListener(v->adjust(8,1));items.put("auto",autoKey);
        ventKey=new VentKey(c);
        ventKey.setOnClickListener(v->{if(climate!=null&&feed!=null){
            // Only the FRONT button sends defroster commands. If the OEM reports
            // mode 10, request the next supported outlet via the normal mode API.
            int target=nextOutlet(climate.outlet);if(target>0)adjust(6,target);
        }});
        items.put("outlet",ventKey);
        frontKey=new FrontKey(c);
        frontKey.setOnClickListener(v->{if(climate!=null&&climate.front>=0&&feed!=null)feed.setFront(climate.front==0,false);});
        items.put("front",frontKey);
        rearKey=new RearKey(c);
        rearKey.setOnClickListener(v->{if(climate!=null&&climate.rear>=0&&feed!=null)feed.setRear(climate.rear==0);});
        items.put("rear",rearKey);
        intakeKey=new IntakeKey(c);
        intakeKey.setOnClickListener(v->{if(climate!=null&&climate.intake>0)adjust(11,climate.intake==1?0:1);});
        items.put("intake",intakeKey);
        airKey=new AirKey(c);airKey.setContentDescription("공기청정");
        airKey.setOnClickListener(v->{if(climate!=null&&climate.air>=0)adjust(7,climate.air==0?1:0);});
        items.put("air",airKey);
        warmerButton=new PressText(c);
        warmerButton.setText("WAM");warmerButton.setGravity(Gravity.CENTER);
        warmerButton.setTextColor(0xfff3f5f4);warmerButton.setTextSize(TypedValue.COMPLEX_UNIT_PX,19);
        try{warmerButton.setTypeface(kr.blackr.split.core.Fonts.regular(android.graphics.Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}catch(RuntimeException ignored){}
        warmerButton.setContentDescription("열선 / 통풍 열기");words.add(warmerButton);
        warmerButton.setOnClickListener(v->{if(snapshot!=null)actions.request(10);});
        items.put("wam",warmerButton);
        mediaButton=new MediaKey(c);
        mediaButton.setContentDescription("미디어 재생 / 일시정지");
        mediaButton.setEnabled(false);
        mediaButton.setOnClickListener(v->{if(mediaToggle!=null)mediaToggle.run();});
        items.put("media",mediaButton);
        appsButton=new AppsKey(c);
        appsButton.setContentDescription("Apps");
        appsButton.setEnabled(false);
        appsButton.setOnClickListener(v->{if(appsAction!=null)appsAction.run();});
        items.put("apps",appsButton);
        items.put("passenger",passenger);
        wheelSlot=new LinearLayout(c);wheelSlot.setGravity(Gravity.CENTER);
        items.put("wheel",wheelSlot);
        wheel=new Key(c);wheel.setContentDescription("핸들 열선");wheel.setOnClickListener(v->actions.request(9));
        wheelSlot.addView(wheel,new LayoutParams(-1,-1));setItems(null);render(null);renderClimate(null);
    }




    public void setCcnc(boolean on){
        if(ccnc==on)return;ccnc=on;
        for(TextView word:words)word.setTextColor(ink());
        fanMark();renderClimate(climate);render(snapshot);
        for(View key:new View[]{mediaButton,appsButton})if(key.getAlpha()<1)key.setAlpha(dim());
        repaint(this);
    }
    private static void repaint(View v){v.invalidate();if(v instanceof android.view.ViewGroup)for(int i=0;i<((android.view.ViewGroup)v).getChildCount();i++)repaint(((android.view.ViewGroup)v).getChildAt(i));}
    private int ink(){return ccnc?ClimateGlyphs.INK:0xfff3f5f4;}
    private int white(){return ccnc?ClimateGlyphs.INK:Color.WHITE;}
    /** What cannot be used now. */
    private float dim(){return ccnc?ClimateGlyphs.OFF:.45f;}
    private int warm(){return ccnc?ClimateGlyphs.HEAT:0xffffb181;}
    private int cool(){return ccnc?ClimateGlyphs.COOL:0xff77c9fa;}
    /** The line under a key: one mark. */
    private void mark(Canvas canvas,Paint paint,View key,int lit){
        float x=key.getWidth()/2f;int bottom=markBottom(key);
        if(ccnc){ClimateGlyphs.marks(canvas,paint,x,bottom-4,1,lit==0?0:1,lit,ClimateGlyphs.UNLIT_BAR,14,4,4,28);return;}
        paint.setColor(lit==0?0xff596267:lit);canvas.drawRoundRect(new RectF(x-14,bottom-3,x+14,bottom),2,2,paint);
    }
    private void addSpace(){addView(new View(getContext()),new LayoutParams(1,0,1));}
    private TextView label(Context c,String text,int size){
        TextView v=new TextView(c);v.setTypeface(kr.blackr.split.core.Fonts.regular(null));words.add(v);v.setText(text);v.setGravity(Gravity.CENTER);v.setTextColor(0xfff3f5f4);v.setTextSize(TypedValue.COMPLEX_UNIT_PX,size);
        try{v.setTypeface(kr.blackr.split.core.Fonts.regular(android.graphics.Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}catch(RuntimeException ignored){}
        return v;
    }
    private View arrow(Context c,boolean up,boolean temperature,Runnable action){
        View v=new View(c){
            final Paint paint=new Paint(3);ClimateGlyphs.Glyph glyph;float glyphX,glyphY;
            @Override protected void onDraw(Canvas canvas){
                float x=getWidth()/2f,y=getHeight()/2f;
                // Over the map: the number's letters stand low in their line, so both arrows go down with them (as far from the number above as below).
                if(map && temperature)y+=up?RailPlan.ARROW_UP:RailPlan.ARROW_DOWN;
                if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(x-15,y-10,x+15,y+10),5,5,paint);}
                if(ccnc){
                    if(glyph==null||glyphX!=x||glyphY!=y){glyph=ClimateGlyphs.chevron(x,y,up,temperature?8.6f:8.2f,temperature?8.4f:7.6f,temperature?2.4f:2.2f);glyphX=x;glyphY=y;}
                    glyph.draw(canvas,paint,ClimateGlyphs.faint(!temperature?ClimateGlyphs.INK:up?ClimateGlyphs.UP:ClimateGlyphs.DOWN,isEnabled()?1:ClimateGlyphs.OFF));return;
                }
                Bitmap icon=RailArtwork.UP;
                if(icon==null)return;
                int color=temperature?(up?0xffffb181:0xff87d4ef):Color.WHITE;
                paint.setColorFilter(new android.graphics.PorterDuffColorFilter(color,android.graphics.PorterDuff.Mode.SRC_IN));
                paint.setAlpha(isEnabled()?255:100);
                canvas.save();if(!up)canvas.scale(1f,-1f,x,y);
                canvas.drawBitmap(icon,null,new RectF(x-10,y-7,x+10,y+7),paint);
                canvas.restore();paint.setColorFilter(null);
            }
        };
        v.setContentDescription(temperature?(up?"온도 올리기":"온도 내리기"):(up?"풍량 올리기":"풍량 내리기"));
        v.setOnClickListener(w->action.run());return v;
    }
    private FrameLayout adjustment(Context c,View up,TextView value,View down,HitArea upHit,HitArea downHit,int arrowHeight,int valueHeight,boolean temperature){
        FrameLayout group=new FrameLayout(c);
        LinearLayout content=new LinearLayout(c);content.setOrientation(VERTICAL);content.setGravity(temperature?Gravity.TOP|Gravity.CENTER_HORIZONTAL:Gravity.CENTER);
        // Give the down-arrow canvas extra space below the fixed-height group.
        // This moves its centre 5px down without clipping or moving the upper
        // arrow, while the separate hit layer remains two equal halves.
        if(temperature){content.setClipChildren(false);group.setClipChildren(false);}
        content.addView(up,new LayoutParams(-1,arrowHeight));
        content.addView(value,new LayoutParams(LayoutParams.WRAP_CONTENT,valueHeight));
        content.addView(down,new LayoutParams(-1,arrowHeight+(temperature?10:0)));
        group.addView(content,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout hits=new LinearLayout(c);hits.setOrientation(VERTICAL);
        hits.addView(upHit,new LayoutParams(-1,0,1));hits.addView(downHit,new LayoutParams(-1,0,1));
        group.addView(hits,new FrameLayout.LayoutParams(-1,-1));
        parts.put(group,new View[]{content,up,value,down});
        return group;
    }
    private static final class HitArea extends View {
        private final View arrow;
        HitArea(Context context,View arrow){
            super(context);this.arrow=arrow;setClickable(true);setFocusable(true);
            setContentDescription(arrow.getContentDescription());
            arrow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        }
        @Override public void setEnabled(boolean enabled){super.setEnabled(enabled);if(arrow!=null){arrow.setEnabled(enabled);if(!enabled)arrow.setPressed(false);}}
        @Override public boolean onTouchEvent(MotionEvent event){
            if(!isEnabled())return false;
            switch(event.getActionMasked()){
                case MotionEvent.ACTION_DOWN:arrow.setPressed(true);return true;
                case MotionEvent.ACTION_MOVE:
                    arrow.setPressed(insideHit(event.getX(),event.getY(),getWidth(),getHeight()));return true;
                case MotionEvent.ACTION_UP:
                    boolean activate=arrow.isPressed()&&insideHit(event.getX(),event.getY(),getWidth(),getHeight());arrow.setPressed(false);
                    if(activate)performClick();return true;
                case MotionEvent.ACTION_CANCEL:arrow.setPressed(false);return true;
                default:return true;
            }
        }
        @Override public boolean performClick(){super.performClick();return isEnabled()&&arrow.performClick();}
    }
    static boolean insideHit(float x,float y,int width,int height){
        return x>=0&&x<width&&y>=0&&y<height;
    }
    private TextView fanLabel(Context c){
        TextView label=label(c,"—",18);
        fanMark(label);
        return label;
    }
    private void fanMark(){fanMark(fanValue);}
    /** The fan before the number: as wide in both looks, so the number stays where it is. */
    private void fanMark(TextView label){
        if(ccnc){FanMark icon=new FanMark();icon.setBounds(0,0,22,22);label.setCompoundDrawables(icon,null,null,null);label.setCompoundDrawablePadding(5);return;}
        if(RailArtwork.FAN!=null){
            android.graphics.drawable.BitmapDrawable icon=new android.graphics.drawable.BitmapDrawable(getContext().getResources(),RailArtwork.FAN);
            icon.setColorFilter(Color.WHITE,android.graphics.PorterDuff.Mode.SRC_IN);
            icon.setBounds(0,0,24,24);
            label.setCompoundDrawables(icon,null,null,null);label.setCompoundDrawablePadding(3);
        }else label.setCompoundDrawables(null,null,null,null);
    }
    private static final class FanMark extends android.graphics.drawable.Drawable {
        private final Paint paint=new Paint(3);private final ClimateGlyphs.Glyph fan=ClimateGlyphs.fan(11,11,11);
        @Override public void draw(Canvas canvas){fan.draw(canvas,paint,ClimateGlyphs.INK);}
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(android.graphics.ColorFilter filter){}
        @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
    }
    private TextView toggle(Context c,String name,int flag){Toggle v=new Toggle(c);words.add(v);v.setText(name);v.setTextSize(TypedValue.COMPLEX_UNIT_PX,19);v.setGravity(Gravity.CENTER);v.setTextColor(0xfff3f5f4);try{v.setTypeface(kr.blackr.split.core.Fonts.regular(android.graphics.Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}catch(RuntimeException ignored){}v.setContentDescription(name);v.setOnClickListener(w->{
        if(climate==null)return;int state=flag==9?climate.ac:flag==48?climate.heat:climate.sync;
        if(state<0)return;adjust(flag,flag==22?(state==0?2:1):(state==0?1:0));
    });return v;}
    private void adjust(int flag,int value){if(feed!=null)feed.adjust(flag,value);}
    private LinearLayout seatSlot(Context c,int side,ClimateCard.Actions actions){
        LinearLayout slot=new LinearLayout(c);slot.setOrientation(VERTICAL);slot.setGravity(Gravity.CENTER);slot.setClipChildren(false);
        TextView title=label(c,side==0?"운전석":"조수석",15);slot.addView(title,new LayoutParams(-1,23));titles[side]=title;
        int flag=side==0?50:49;
        View up=arrow(c,true,true,()->adjust(flag,1));TextView value=label(c,"—",21);View down=arrow(c,false,true,()->adjust(flag,2));
        HitArea upHit=new HitArea(c,up),downHit=new HitArea(c,down);
        FrameLayout temp=adjustment(c,up,value,down,upHit,downHit,18,25,true);temps[side]=temp;
        Key seat=new Key(c);seats[side]=seat;seat.right=side==1;
        seat.setOnClickListener(v->{if(snapshot!=null&&seat.isEnabled())actions.request(side*2+(coolAction(side)?2:1));});
        LayoutParams first=new LayoutParams(-1,side==0?61:44);first.topMargin=4;
        LayoutParams second=new LayoutParams(-1,side==0?44:61);second.topMargin=side==0?8:12;
        if(side==0){driverTemp=value;driverUp=upHit;driverDown=downHit;slot.addView(temp,first);slot.addView(seat,second);}
        else{passengerTemp=value;passengerUp=upHit;passengerDown=downHit;slot.addView(seat,first);slot.addView(temp,second);}
        slots[side]=slot;
        return slot;
    }

    // passenger's seat above), or the same for both seats. Everywhere the bar stands.
    private final LinearLayout[] slots=new LinearLayout[2];
    private int seatOrder=RailPlan.MIRROR;
    private boolean seatFirst(int side){return RailPlan.seatFirst(side==0?"temperature":"passenger",seatOrder);}
    /** RailPlan.MIRROR, TEMP_FIRST or SEAT_FIRST. */
    public void setSeatOrder(int value){
        if(value==seatOrder)return;seatOrder=value;
        for(int side=0;side<2;side++){
            LinearLayout slot=slots[side];View upper=seatFirst(side)?seats[side]:temps[side],lower=seatFirst(side)?temps[side]:seats[side];
            if(slot.getChildAt(1)==upper)continue;
            slot.removeView(upper);slot.removeView(lower);slot.addView(upper);slot.addView(lower);
        }
        if(map)applyItemHeights();else shapeSlots(null,0,0);
    }
    private final Runnable climateWatchdog=new Runnable(){public void run(){
        if(!preview && climate!=null && SystemClock.elapsedRealtime()-climate.sampledAt>2500)renderClimate(null);
        if(isAttachedToWindow())postDelayed(this,1000);
    }};
    public void setPreview(boolean enabled){
        if(preview==enabled)return;preview=enabled;
        setMediaPlayback(enabled?RailMediaState.Playback.PLAYING:RailMediaState.Playback.UNKNOWN);
        if(enabled)setMediaAvailable(true);
        else setMediaAvailable(false);
        setAppsAvailable(enabled);
        if(preview){
            if(feed!=null){feed.stop();feed=null;}
            StockClimateFeed.Values sample=new StockClimateFeed.Values();
            sample.driver=22f;sample.passenger=22f;sample.unit=1;sample.fan=2;
            sample.ac=0;sample.heat=0;sample.sync=0;sample.air=0;sample.airColor=2;sample.auto=0;sample.autoLevel=0;sample.outlet=1;sample.front=0;sample.rear=0;sample.intake=2;
            sample.sampledAt=SystemClock.elapsedRealtime();renderClimate(sample);
            render(new int[]{6,6,0,0,1,0,0,0,0,0,0,0});
        }else{
            render(null);renderClimate(null);
            if(isAttachedToWindow() && feed==null)startFeed();
        }
    }
    private void startFeed(){feed=new StockClimateFeed(getContext(),new Handler(Looper.getMainLooper()),this::renderClimate);feed.start();}
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();if(!preview&&feed==null)startFeed();postDelayed(climateWatchdog,1000);}
    @Override protected void onDetachedFromWindow(){removeCallbacks(climateWatchdog);if(feed!=null){feed.stop();feed=null;}renderClimate(null);super.onDetachedFromWindow();}
    private void renderClimate(StockClimateFeed.Values values){
        climate=values;
        driverTemp.setText(values==null?"—":degrees(values.unit,values.driver));
        passengerTemp.setText(values==null?"—":degrees(values.unit,values.passenger));
        driverUp.setEnabled(StockClimateFeed.stepAllowed(values,true,1));
        driverDown.setEnabled(StockClimateFeed.stepAllowed(values,true,2));
        passengerUp.setEnabled(StockClimateFeed.stepAllowed(values,false,1));
        passengerDown.setEnabled(StockClimateFeed.stepAllowed(values,false,2));
        int fan=values==null?-1:values.fan;fanValue.setText(fan<0?"—":fan==0?ccnc?"OFF":"Off":Integer.toString(fan));fanUp.setEnabled(fan>=0&&fan<8);fanDown.setEnabled(fan>0);
        renderToggle(acButton,values==null?-1:values.ac,cool());
        renderToggle(heatButton,values==null?-1:values.heat,warm());
        renderToggle(syncButton,values==null?-1:values.sync,ccnc?ClimateGlyphs.SYNC:0xff77c9fa);

        if(values!=null&&values.sync>=0&&values.power==0){syncButton.setAlpha(dim());syncButton.setContentDescription("SYNC 공조 꺼짐");}
        airKey.update(values==null?-1:values.air,values==null?-1:values.airColor,values==null?-1:values.airSign);
        autoKey.update(values==null?-1:values.auto,values==null?-1:values.autoLevel);
        ventKey.update(values==null?-1:values.outlet,values==null?-1:values.front);
        frontKey.update(values==null?-1:values.front);
        rearKey.update(values==null?-1:values.rear,values!=null&&values.rearBusy);
        intakeKey.update(values==null?-1:values.intake);
    }
    /** A ccNC shows the number alone. */
    private String degrees(int unit,float value){String text=StockClimateFeed.temperatureText(unit,value);return ccnc?text.replace("°",""):text;}
    private void renderToggle(TextView button,int value,int color){button.setEnabled(value>=0);button.setAlpha(value<0?dim():1f);((Toggle)button).setState(value,color);button.setContentDescription(button.getText()+" "+(value<0?"연결 안 됨":value==1?"켜짐":"꺼짐"));}
    @Override public boolean shouldDelayChildPressedState(){return false;}
    /** Every touch on the bar ends here, also between the keys and on a key without a state: nothing is left for what is behind it. */
    @Override public boolean dispatchTouchEvent(MotionEvent event){
        if(leaving)return true;
        if(!preview&&event.getActionMasked()==MotionEvent.ACTION_DOWN){
            RailLog.line("touch "+Math.round(event.getRawX())+","+Math.round(event.getRawY())+" "+keyAt(event.getX(),event.getY()));
            if(touched!=null)touched.run();
        }
        super.dispatchTouchEvent(event);
        return true;
    }
    /** The key at a point and why it does nothing, for the log. */
    String keyAt(float x,float y){
        View at=this;String name="no key";boolean on=true;
        while(at instanceof android.view.ViewGroup){
            android.view.ViewGroup group=(android.view.ViewGroup)at;View next=null;
            for(int i=group.getChildCount()-1;i>=0&&next==null;i--){
                View child=group.getChildAt(i);
                if(x>=child.getLeft()&&x<child.getRight()&&y>=child.getTop()&&y<child.getBottom())next=child;
            }
            if(next==null)break;
            x-=next.getLeft();y-=next.getTop();at=next;
            if(at.getContentDescription()!=null){name=at.getContentDescription().toString();on=at.isEnabled();}
        }
        return name+(on?"":" (off)")+", seats="+(snapshot==null?"no answer":"ok")+", climate="+(climate==null?"no answer":"power "+climate.power);
    }
    public void setMediaToggle(Runnable action){mediaToggle=action;}
    public void setMediaPlayback(RailMediaState.Playback playback){((MediaKey)mediaButton).setPlayback(playback);}
    public void setMediaAvailable(boolean available){mediaButton.setEnabled(available);mediaButton.setAlpha(available?1f:dim());}
    public boolean hasMediaControl(){return mediaButton.getParent()==this;}
    public void setAppsAction(Runnable action){appsAction=action;}
    private Runnable touched;
    /** Told at every touch on the bar. */
    public void setTouched(Runnable action){touched=action;}
    public void setAppsAvailable(boolean available){appsButton.setEnabled(available);appsButton.setAlpha(available?1f:dim());}
    public boolean hasAppsControl(){return appsButton.getParent()==this;}
    public void setWheelVisible(boolean visible){
        if(wheelAllowed==visible)return;wheelAllowed=visible;
        String[] previous=selectedIds;selectedIds=null;setItems(previous);
    }
    private static final String[] USUAL={"temperature","fan","ac","heater","sync","passenger","wheel"};

    public static String[] overMap(String[] selected){
        String[] order=selected==null?USUAL:selected;
        if(java.util.Arrays.asList(order).contains("auto"))return order;
        String[] more=new String[order.length+1];more[0]="auto";System.arraycopy(order,0,more,1,order.length);return more;
    }




    public static String[] overMap(String[] selected,boolean one){
        String[] more=overMap(selected);
        return !one || RailPlan.fits(more,RailPlan.MAP)?more:selected==null?USUAL:selected;
    }
    public void setItems(String[] selected){
        String[] order=selected==null?USUAL:selected;
        if(java.util.Arrays.equals(selectedIds,order))return;
        selectedIds=order.clone();removeAllViews();java.util.HashSet<String> used=new java.util.HashSet<>();
        if(map){
            for(String id:order){View item=items.get(id);if(item==null||!used.add(id)||(id.equals("wheel")&&!wheelAllowed))continue;
                if(getChildCount()>0)addView(new View(getContext()),new LayoutParams(1,0));
                addView(item,new LayoutParams(-1,RailPlan.DENSE.cell(id)));
            }
            applyItemHeights();return;
        }
        for(String id:order){View item=items.get(id);if(item==null||!used.add(id)||(id.equals("wheel")&&!wheelAllowed))continue;
            if(getChildCount()>0)addSpace();
            int height=id.equals("temperature")||id.equals("passenger")?144:id.equals("fan")||id.equals("wheel")?70:id.equals("front")||id.equals("rear")?55:42;
            addView(item,new LayoutParams(-1,height));
        }
        if(whole!=null){
            // One of two bars: its keys stand from the top with the gaps the one bar with all keys has, the rest stays free below.
            for(int i=0;i<getChildCount();i++){View v=getChildAt(i);if(!items.containsValue(v))v.setLayoutParams(new LayoutParams(1,6));}
            addSpace();
        }else if(getChildCount()==1){
            addView(new View(getContext()),0,new LayoutParams(1,0,1));
            addSpace();
        }
        applyItemHeights();
    }
    private String[] whole;

    public void setWhole(String[] all){
        if(java.util.Arrays.equals(whole,all))return;
        whole=all==null?null:all.clone();String[] previous=selectedIds;selectedIds=null;if(previous!=null)setItems(previous);
    }
    private static int itemHeight(String id,boolean roomy){
        if(id.equals("temperature")||id.equals("passenger"))return roomy?150:144;
        if(id.equals("fan"))return roomy?82:70;
        if(id.equals("wheel"))return roomy?60:70;
        if(id.equals("front")||id.equals("rear"))return roomy?58:55;
        return roomy?48:42;
    }
    // Match the simulator's individual control heights when they fit. Leave
    // the weighted spacers to distribute the rest evenly, and retain compact
    // heights in dense configurations or the shorter, footer-free rail.
    private void applyItemHeights(){
        if(getHeight()<=0)return;
        if(map){planMap();return;}
        int required=0,count=0;
        for(java.util.Map.Entry<String,View> entry:items.entrySet())
            if(entry.getValue().getParent()==this){required+=itemHeight(entry.getKey(),true);count++;}
        required+=Math.max(0,count-1)*6;
        int room=getHeight()-getPaddingTop()-getPaddingBottom();
        boolean roomy=required<=room;int gap=-1;
        if(whole!=null){
            java.util.HashSet<String> used=new java.util.HashSet<String>();int all=0,n=0;
            for(int pass=0;pass<2;pass++){
                all=0;n=0;used.clear();
                for(String id:whole){if(!items.containsKey(id)||!used.add(id)||(id.equals("wheel")&&!wheelAllowed))continue;all+=itemHeight(id,pass==0);n++;}
                if(pass==0){roomy=all+Math.max(0,n-1)*6<=room;if(roomy)break;}
            }
            gap=n>1?Math.max(0,(room-all)/(n-1)):0;
        }
        for(java.util.Map.Entry<String,View> entry:items.entrySet()){
            View item=entry.getValue();if(item.getParent()!=this)continue;
            LayoutParams p=(LayoutParams)item.getLayoutParams();int height=itemHeight(entry.getKey(),roomy);
            if(p.height!=height){p.height=height;item.setLayoutParams(p);}
        }
        if(gap>=0)for(int i=0;i<getChildCount()-1;i++){
            View v=getChildAt(i);if(items.containsValue(v))continue;
            LayoutParams p=(LayoutParams)v.getLayoutParams();if(p.height!=gap||p.weight!=0){p.height=gap;p.weight=0;v.setLayoutParams(p);}
        }
    }

    // least 60 high, and what one sees of the keys stands at even distances, the temperature and its seat included (RailPlan).
    private boolean map;
    /** True for a bar over the ccNC map. Elsewhere everything is as it was. */


    public static final int MAP_GROUND=0xe6000000;
    public void setMap(boolean value){
        if(map==value)return;map=value;
        setBackgroundColor(map?MAP_GROUND:Color.BLACK);
        int pad=map?8:0;
        for(TextView word:new TextView[]{autoKey,acButton,heatButton,syncButton,warmerButton})word.setPadding(0,0,0,pad);
        if(!map){setPadding(0,16,0,16);sign=1f;shapeSlots(null,0,0);}
        String[] previous=selectedIds;selectedIds=null;if(previous!=null)setItems(previous);
        repaint(this);
    }
    private int markBottom(View key){return map?key.getHeight()/2+12:key.getHeight()-2;}
    /** How large the seats and the wheel are drawn over the map. */
    private float sign=1f;
    private void planMap(){
        java.util.ArrayList<String> ids=new java.util.ArrayList<String>();java.util.ArrayList<View> gaps=new java.util.ArrayList<View>();
        for(int i=0;i<getChildCount();i++){
            View v=getChildAt(i);String id=null;
            for(java.util.Map.Entry<String,View> entry:items.entrySet())if(entry.getValue()==v)id=entry.getKey();
            if(id==null)gaps.add(v);else ids.add(id);
        }
        RailPlan.Result plan=RailPlan.of(ids.toArray(new String[0]),getHeight(),whole!=null,seatOrder);
        if(getPaddingTop()!=plan.top||getPaddingBottom()!=0)setPadding(0,plan.top,0,0);
        if(sign!=plan.shape.sign){sign=plan.shape.sign;repaint(this);}
        shapeSlots(plan.shape,plan.inner,plan.innerOther);
        for(int i=0;i<ids.size();i++){
            View item=items.get(ids.get(i));LayoutParams p=(LayoutParams)item.getLayoutParams();
            if(p.height!=plan.heights[i]){p.height=plan.heights[i];item.setLayoutParams(p);}
            if(i<gaps.size()){
                View gap=gaps.get(i);LayoutParams g=(LayoutParams)gap.getLayoutParams();
                if(g.height!=plan.gaps[i]||g.weight!=0){g.height=plan.gaps[i];g.weight=0;gap.setLayoutParams(g);}
            }
        }
    }
    private static void tall(View v,int height,int top){
        LayoutParams p=(LayoutParams)v.getLayoutParams();
        if(p.height!=height||p.topMargin!=top){p.height=height;p.topMargin=top;v.setLayoutParams(p);}
    }
    private void arrows(View group,int gravity,int up,int value,int down){
        View[] part=parts.get(group);((LinearLayout)part[0]).setGravity(gravity);
        tall(part[1],up,0);tall(part[2],value,0);tall(part[3],down,0);
    }
    /** The parts of the two seats' keys and of the fan: null as everywhere else, or as the plan for the map has them. */
    private void shapeSlots(RailPlan.Shape shape,int inner,int innerOther){
        for(int side=0;side<2;side++){
            View title=titles[side],temp=temps[side],seat=seats[side];
            if(shape==null){
                title.setVisibility(VISIBLE);tall(title,23,0);
                tall(temp,61,seatFirst(side)?12:4);tall(seat,44,seatFirst(side)?4:8);
                arrows(temp,Gravity.TOP|Gravity.CENTER_HORIZONTAL,18,25,28);
            }else{
                title.setVisibility(shape.title>0?VISIBLE:GONE);tall(title,Math.max(1,shape.title),0);
                int between=side==0?inner:innerOther;
                tall(temp,shape.temp,seatFirst(side)?between:0);tall(seat,shape.seat,seatFirst(side)?0:between);
                arrows(temp,Gravity.CENTER,shape.arrow,shape.value,shape.arrow);
            }
        }
        if(shape==null)arrows(fanGroup,Gravity.CENTER,20,30,20);else arrows(fanGroup,Gravity.CENTER,shape.fanArrow,shape.fanValue,shape.fanArrow);
    }
    @Override protected void onSizeChanged(int w,int h,int oldw,int oldh){
        super.onSizeChanged(w,h,oldw,oldh);applyItemHeights();
    }
    // --- coming and going over the ccNC map: its window stands at its place, what is in it comes out of the screen's edge and goes back there
    private int from;private long start;private boolean leaving;
    public void comeIn(long at){from=WIDTH;start=at;invalidate();}

    private Runnable drawn;
    public void whenDrawn(Runnable value){drawn=value;}
    /** For a bar that stands or still comes in. done runs when it is out of the screen; the window is the caller's. */
    public void goOut(long at,Runnable done){
        long now=SystemClock.uptimeMillis();
        from=off(now)-WIDTH;start=at;leaving=true;invalidate();
        postDelayed(done,Math.max(0,at+RightMove.MS-now));
    }
    public boolean leaving(){return leaving;}
    int off(long now){return (leaving?WIDTH:0)+RightMove.off(from,start,now);}
    @Override public void draw(Canvas canvas){
        if(drawn!=null && getWidth()>0 && !isLayoutRequested()){post(drawn);drawn=null;}   // the keys take their heights in a second layout
        long now=SystemClock.uptimeMillis();int off=off(now);
        if(!RightMove.over(start,now))postInvalidateOnAnimation();
        if(off==0){super.draw(canvas);return;}
        int save=canvas.save();canvas.translate(leftEdge?-off:off,0);super.draw(canvas);canvas.restoreToCount(save);
    }
    /** A bar at the left end of the screen comes out of that edge and goes back there. */
    private boolean leftEdge;
    public void setLeftEdge(boolean value){leftEdge=value;}
    public void setOrder(int value){if(value!=order){order=value;until[0]=until[1]=0;}}
    private boolean coolAction(int side){
        int option=snapshot[side],raw=snapshot[side+2];
        if(option==1||option==2)return false;
        if(option==3||option==4)return true;
        if(order>=2)return order==3;
        if(raw>=3&&raw<=5)return true;
        if(raw>=6&&raw<=8)return false;
        return SystemClock.elapsedRealtime()<until[side]?nextCool[side]:order==1;
    }
    public void render(int[] state){
        int[] last=snapshot;snapshot=state!=null&&state.length==12?state.clone():null;
        for(int i=0;i<2;i++){
            int option=snapshot==null?0:snapshot[i],raw=snapshot==null?0:snapshot[i+2];
            if(snapshot==null||last==null||last[i]!=option)until[i]=0;
            else if((raw<3||raw>8)&&last[i+2]>=3&&last[i+2]<=8){
                nextCool[i]=last[i+2]>=6;until[i]=SystemClock.elapsedRealtime()+3000;
            }
            boolean cool=raw>=3&&raw<=5;
            int steps=option%2==1?2:3,level=raw-(cool?2:5);
            level=level<1||level>3?0:Math.min(level,steps);
            Key seat=seats[i];seat.setEnabled(option>=1&&option<=6 && !(order==2&&(option==3||option==4)) && !(order==3&&(option==1||option==2)));
            seat.what=level==0?ClimateGlyphs.SEAT:cool?ClimateGlyphs.SEAT_VENT:ClimateGlyphs.SEAT_HEAT;
            seat.update(level==0?ClimateCard.ClimateArtwork.SEAT:cool?ClimateCard.ClimateArtwork.COOL:ClimateCard.ClimateArtwork.HEAT,steps,level,!cool?warm():ccnc?ClimateGlyphs.COOL:0xff87d4ef);
            seat.setContentDescription((i==0?"운전석 ":"조수석 ")+(cool?"통풍 ":"열선 ")+(level>0?level+"단":"꺼짐"));
        }
        wheel.setEnabled(snapshot!=null&&snapshot[4]==1);
        warmerButton.setEnabled(snapshot!=null);
        warmerButton.setAlpha(snapshot==null?dim():1f);
        // Same state bar as HEAT/A/C: orange while any seat or wheel heater is on, blue for

        boolean anyHeat=false,anyCool=false;
        if(snapshot!=null){
            for(int i=0;i<2;i++){int raw=snapshot[i+2];if(raw>=3&&raw<=5)anyCool=true;else if(raw>=6&&raw<=8)anyHeat=true;}
            if(snapshot[4]==1&&snapshot[5]==1)anyHeat=true;
        }
        PressText wam=(PressText)warmerButton;

        int nextMark=0;
        if(wam.mark!=nextMark){wam.mark=nextMark;wam.invalidate();}
        wam.setContentDescription("열선 / 통풍 열기"+(anyHeat?", 열선 켜짐":anyCool?", 통풍 켜짐":""));
        wheel.what=Key.WHEEL;
        wheel.update(ClimateCard.ClimateArtwork.WHEEL,1,wheel.isEnabled()&&snapshot[5]==1?1:0,warm());
    }
    /** Masks from the same vehicle icon assets used by the simulator. */
    private static final class RailArtwork {
        static final Bitmap UP=load("iVBORw0KGgoAAAANSUhEUgAAABkAAAAZCAYAAADE6YVjAAAAw0lEQVR42u2VvQkDMQyFn6PChBQho6S7HW6K2ydFwLPcJOmzQwY4XhofCIP/uCiVBcbGP/r0JGM7krC2E/5gA2IOuVhDAoBX7H3rIdd4hT2AB4BZzX0A3H+pJAUAwDUqkqMQiY40YFXjGcCzGiLJUgsk36otJIXklMwHkj7nJ+dcMoB93WdAXZASQAeytCjqVdAKKkJyNajVrlijmoIWgNRqtG88d6SoJ3W3NF3hAECDplSJM/gZBcCmXoLNje93QMzsC7kcn6SnSedaAAAAAElFTkSuQmCC");
        static final Bitmap DOWN=load("iVBORw0KGgoAAAANSUhEUgAAABkAAAAZCAYAAADE6YVjAAAA9ElEQVR42u3VMU7DQBSE4c80KD29XSFRcAGugSWi5CipuQqicDqQuAAHQCmQUpEjpIooItNspNXKie2EIApPtZa87/ebebvO6rp2bl34Aw2Q/w2Z4gX5iTVzVKEeyMIIX+IdI2xQ4utIwDzUgTusd518YxnWI7yiOBGwwDq1a4KP6LnCdUdA0QAY7wt+El7YdfTUAVSED2oExJmkqnAT1hvcY9XBos+Qpy4QeMbtAdAV3hLAA7Z9zsk0sW4ejXfeACibAG2d7OvoEbM2i/pC0oxitQL6XCtlZJ0kg1+9u8YRaHEog2PtSsd21WdDNvx+B8jZ9AN1ZUlg+Pm9fAAAAABJRU5ErkJggg==");
        static final Bitmap FAN=load("iVBORw0KGgoAAAANSUhEUgAAABoAAAAaCAYAAACpSkzOAAACR0lEQVR42r3WT4hPURTA8c8MGX7PGMrPn4WFRPlTTJqd/BdZSbFQLCyEDSvZUUqDKDs2SlZMYUGxsxHFjJI/0dRIImOSaAZpGpvzq9vz3m9+o2levX7nd+6573vOveece5tGRkZMxDN5lPGFWIs2fMB9DP4PqKkkokk4iF2oJvpnOIQf4wW6iM0F3mc4i6s5/SrMRz+6G126AznIEColjrbgNLYluhc4g57UsDk3cQb25CKpBEzoU48vBGQweVfgGrbXAy1O9mSoIKJ+vA95J9bnIocvoTuGJWWg4YJIKsn+fMP3+L8/B8jbV7G3DPQGfXWW7VfI6zAndJUCWM2+PfbxH9BPnEgiSCdnaA3dhmQ8jSKfONNrCddckEnd2Bc1k8VbCQ8XYjeWJntTzTklcexzza5plBa0A1vQUTLeh4FY0jbMC2ckCfGgCNSCKQWVPyuAh8PrDI9wJFcKrViORVFHr4s6wxocT5KiB59iGaZiE7YmHx1CL17iFt410oIWRJFVw8MsCT+V4S1mRtalY09wrgxYS4b2BFKb+KVAznAJV0JOxzpwAxvrgSq5JVFQH7Wqf4WPiVOpHXRiZRmot2RiKmeR+l/xJ/edvN2BMtBTPA+jegXYFb9zR1mB2WUgOB9RVQsgGW7icXLyFhVpTR6oB3qNo7EPWQLM4ozpTGyX1enwcLeRE7Y1WlB7yA9xGb8T8PVI76LIu3Cy0aN8tOdUnEeDuQZ8L9rO8HiBpkUXWR0duhe3cWesl5OxAJsbuYI1TdQF8i/+Arn1WGZizgAAAABJRU5ErkJggg==");
        private static Bitmap load(String data){
            byte[] bytes=android.util.Base64.decode(data,android.util.Base64.DEFAULT);
            Bitmap image=android.graphics.BitmapFactory.decodeByteArray(bytes,0,bytes.length);
            return image==null?null:image.extractAlpha();
        }
    }
    private final class Toggle extends TextView {
        private final Paint paint=new Paint(3);private int state=-1,color;
        Toggle(Context context){super(context);setFocusable(true);}
        void setState(int value,int accent){state=value;color=accent;invalidate();}
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            super.onDraw(canvas);mark(canvas,paint,this,state==1?color:0);
        }
    }
    private static final class PressText extends TextView {
        private final Paint paint=new Paint(3);
        private long releasedAt;
        /** 0 = no state bar; otherwise the bar colour under the label (WAM only). */
        int mark;
        PressText(Context context){super(context);setFocusable(true);}
        @Override public void setPressed(boolean pressed){
            boolean wasPressed=isPressed();super.setPressed(pressed);
            if(wasPressed&&!pressed)releasedAt=SystemClock.uptimeMillis();
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas){
            float press=isPressed()?1f:Math.max(0f,1f-(SystemClock.uptimeMillis()-releasedAt)/140f);
            if(isEnabled()&&press>0){paint.setColor(Color.argb(Math.round(68*press),255,255,255));canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);if(!isPressed())postInvalidateOnAnimation();}
            super.onDraw(canvas);
            if(mark!=0){paint.setColor(mark);canvas.drawRoundRect(new RectF(getWidth()/2f-14,getHeight()-5,getWidth()/2f+14,getHeight()-2),2,2,paint);}
        }
    }
    private final class AutoKey extends TextView {
        private final Paint paint=new Paint(3);
        private int level=-1;
        AutoKey(Context context){super(context);setFocusable(true);}
        void update(int state,int value){
            level=value;setEnabled(state>=0);setAlpha(state<0?dim():1f);
            setContentDescription(state<0?"AUTO 연결 안 됨":state==0?"AUTO 꺼짐":level<0?"AUTO 켜짐": "AUTO "+level+"단");
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            super.onDraw(canvas);
            if(ccnc){ClimateGlyphs.marks(canvas,paint,getWidth()/2f,markBottom(this)-4,3,level,ClimateGlyphs.COOL,ClimateGlyphs.UNLIT_BAR,14,4,4,28);return;}
            float start=getWidth()/2f-22;
            for(int i=0;i<3;i++){
                paint.setColor(level>i?0xffffb181:0xff596267);
                float left=start+i*16;
                canvas.drawRoundRect(new RectF(left,getHeight()-5,left+13,getHeight()-2),2,2,paint);
            }
        }
    }
    static int nextOutlet(int mode){
        switch(mode){case 1:return 3;case 3:return 2;case 2:return 4;case 4:return 1;case 10:return 4;default:return -1;}
    }
    private final class VentKey extends View {
        private final Paint paint=new Paint(3);
        private final Bitmap artwork=VentArtwork.load();
        private int mode=-1,drawnMode=-1;private float drawnX,drawnY;private ClimateGlyphs.Glyph glyph;
        VentKey(Context context){super(context);setFocusable(true);setClickable(true);}
        void update(int value,int front){
            mode=value;boolean frontReady=mode!=10||front==1;
            setEnabled(nextOutlet(mode)>0&&frontReady&&(ccnc||artwork!=null));setAlpha(isEnabled()?1f:dim());
            setContentDescription(mode==1?"바람 방향 전면":mode==3?"바람 방향 하단":mode==2?"바람 방향 전면과 하단":mode==4?"바람 방향 앞유리와 하단":mode==10?"바람 방향 앞유리":"바람 방향 연결 안 됨");
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            if(ccnc){
                if(mode<0)return;float x=getWidth()/2f,y=getHeight()/2f;
                if(glyph==null||drawnMode!=mode||drawnX!=x||drawnY!=y){glyph=ClimateGlyphs.vent(mode,x-97*.6f,y-45*.6f,.6f);drawnMode=mode;drawnX=x;drawnY=y;}
                glyph.draw(canvas,paint,ClimateGlyphs.INK);return;
            }
            if(artwork==null||mode<0)return;
            int index=mode==1?0:mode==3?1:mode==2?2:mode==10?3:4;
            paint.setColor(Color.WHITE);
            canvas.drawBitmap(artwork,new Rect(index*118,0,(index+1)*118,75),new RectF(getWidth()/2f-24,getHeight()/2f-15,getWidth()/2f+24,getHeight()/2f+15),paint);
        }
    }
    private final class FrontKey extends View {
        private final Paint paint=new Paint(3);
        private final Bitmap artwork=VentArtwork.front();
        private int state=-1;
        FrontKey(Context context){super(context);setFocusable(true);setClickable(true);}
        void update(int value){state=value;setEnabled(value>=0&&artwork!=null);setAlpha(isEnabled()?1f:dim());
            setContentDescription(value<0?"앞유리 김서림 제거 연결 안 됨":value==1?"앞유리 김서림 제거 켜짐":"앞유리 김서림 제거 꺼짐");invalidate();}
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            float x=getWidth()/2f;paint.setColor(white());
            if(artwork!=null)canvas.drawBitmap(artwork,null,new RectF(x-11,3,x+11,25),paint);
            paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(kr.blackr.split.core.Fonts.regular(null));paint.setTextSize(13);canvas.drawText("FRONT",x,40,paint);
            mark(canvas,paint,this,state==1?warm():0);
        }
    }
    private final class RearKey extends View {
        private final Paint paint=new Paint(3);
        private final Bitmap artwork=VentArtwork.rear();
        private int state=-1;
        RearKey(Context context){super(context);setFocusable(true);setClickable(true);}
        void update(int value,boolean busy){state=value;setEnabled(value>=0&&!busy&&artwork!=null);setAlpha(value<0?dim():1f);
            setContentDescription(value<0?"뒷유리 열선 연결 안 됨":value==1?"뒷유리 열선 켜짐":"뒷유리 열선 꺼짐");invalidate();}
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            float x=getWidth()/2f;paint.setColor(white());
            if(artwork!=null)canvas.drawBitmap(artwork,null,new RectF(x-11,3,x+11,25),paint);
            paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(kr.blackr.split.core.Fonts.regular(null));paint.setTextSize(13);canvas.drawText("REAR",x,40,paint);
            mark(canvas,paint,this,state==1?warm():0);
        }
    }
    private final class IntakeKey extends View {
        private final Paint paint=new Paint(3);
        private final Bitmap artwork=VentArtwork.intake();
        private int state=-1;
        IntakeKey(Context context){super(context);setFocusable(true);setClickable(true);}
        void update(int value){state=value;setEnabled((value==1||value==2)&&artwork!=null);setAlpha(isEnabled()?1f:dim());
            setContentDescription(value==1?"내기 순환":value==2?"외기 유입":"내외기 연결 안 됨");invalidate();}
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            float x=getWidth()/2f,y=getHeight()/2f;paint.setColor(white());
            if(artwork!=null)canvas.drawBitmap(artwork,null,new RectF(x-15,y-15,x+15,y+15),paint);
            mark(canvas,paint,this,state==1?cool():0);
        }
    }
    private final class AirKey extends View {
        private final Paint paint=new Paint(3);
        private int state=-1,color=-1,sign=-1;
        private ClimateGlyphs.Air trees;private float drawnX,drawnY;
        AirKey(Context context){super(context);setFocusable(true);setClickable(true);}
        void update(int value,int grade,int shown){state=value;color=grade;sign=shown;setEnabled(value>=0);setAlpha(value<0?dim():1f);invalidate();}
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            float x=getWidth()/2f,y=getHeight()/2f-4;
            if(ccnc){
                // The sign of the real ccNC in the colour the car gives for the air inside; a car that gives none keeps the plain picture.
                float size=34;if(trees==null||drawnX!=x||drawnY!=y){trees=new ClimateGlyphs.Air(x-size/2,y-size/2,size/58f);drawnX=x;drawnY=y;}
                boolean signed=ClimateGlyphs.airSigned(sign);
                trees.draw(canvas,paint,signed?ClimateGlyphs.airInk(sign,color):ClimateGlyphs.ICON,0xff000000,0,!signed||ClimateGlyphs.airRinged(sign));
                mark(canvas,paint,this,state==1?cool():0);return;
            }
            paint.setColor(color==2?0xff77c9fa:color==3?0xff82bad6:color==4||color==6?0xffffab72:color==5?0xffef7474:0xff838e95);
            canvas.drawCircle(x-5,y-4,5,paint);canvas.drawCircle(x+5,y-2,2.5f,paint);canvas.drawCircle(x+1,y+5,3.5f,paint);
            mark(canvas,paint,this,state==1?cool():0);
        }
    }
    /** Same triangular play symbol as the simulator's media shortcut. */
    private final class MediaKey extends View {
        private final Paint paint=new Paint(3);
        private final android.graphics.Path triangle=new android.graphics.Path();
        private RailMediaState.Playback playback=RailMediaState.Playback.UNKNOWN;
        MediaKey(Context context){super(context);setFocusable(true);setClickable(true);}
        void setPlayback(RailMediaState.Playback state){
            playback=state==null?RailMediaState.Playback.UNKNOWN:state;
            setContentDescription(playback==RailMediaState.Playback.PLAYING?"일시정지":playback==RailMediaState.Playback.PAUSED?"재생":"미디어 재생 / 일시정지");
            invalidate();
        }
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            float x=getWidth()/2f,y=getHeight()/2f;
            paint.setColor(white());
            if(playback==RailMediaState.Playback.PLAYING){
                canvas.drawRoundRect(new RectF(x-13,y-17,x-4,y+17),2,2,paint);
                canvas.drawRoundRect(new RectF(x+4,y-17,x+13,y+17),2,2,paint);
            }else{
                triangle.reset();triangle.moveTo(x-14,y-17);triangle.lineTo(x+14,y);triangle.lineTo(x-14,y+17);triangle.close();
                canvas.drawPath(triangle,paint);
            }
        }
    }
    private final class AppsKey extends View {
        private final Paint paint=new Paint(3);
        AppsKey(Context context){super(context);setFocusable(true);setClickable(true);}
        @Override protected void onDraw(Canvas canvas){
            if(isPressed()){paint.setColor(0x44ffffff);paint.setStyle(Paint.Style.FILL);canvas.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),8,8,paint);}
            float x=getWidth()/2f,y=getHeight()/2f;
            paint.setColor(white());paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2.5f);
            for(int row=0;row<2;row++)for(int col=0;col<2;col++){
                float left=x-15+col*17,top=y-15+row*17;
                canvas.drawRect(left,top,left+12,top+12,paint);
            }
            paint.setStyle(Paint.Style.FILL);
        }
    }
    private static final java.util.IdentityHashMap<Bitmap,AdjustedIcon> adjustedIcons=new java.util.IdentityHashMap<>();
    private static final class AdjustedIcon {
        final Bitmap mask;final float offset;
        AdjustedIcon(Bitmap mask,float offset){this.mask=mask;this.offset=offset;}
    }
    private final class Key extends View{
        /** Beside ClimateGlyphs' three kinds of a seat. */
        static final int WHEEL=3;
        final Paint paint=new Paint(3);final RectF rect=new RectF();
        Bitmap icon;boolean right;int count,level,accent,what;
        private ClimateGlyphs.Glyph glyph;private int drawnWhat=-1;private float drawnX,drawnY,drawnK;
        private AdjustedIcon adjusted(Bitmap original){
            AdjustedIcon cached=adjustedIcons.get(original);if(cached!=null)return cached;
            boolean wheel=original==ClimateCard.ClimateArtwork.WHEEL;
            try{
                int width=original.getWidth(),height=original.getHeight();
                Bitmap pixels=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
                Paint white=new Paint();white.setColor(Color.WHITE);
                new Canvas(pixels).drawBitmap(original,0,0,white);
                int[] colors=new int[width*height];pixels.getPixels(colors,0,width,0,0,width,height);
                for(int i=0;i<colors.length;i++){
                    int alpha=RailIconOptics.sharpenAlpha(colors[i]>>>24,wheel);
                    colors[i]=(alpha<<24)|0x00ffffff;
                }
                pixels.setPixels(colors,0,width,0,0,width,height);
                float offset=wheel?1.5f:RailIconOptics.horizontalOffset(colors,width,height,36);
                cached=new AdjustedIcon(pixels.extractAlpha(),offset);
                pixels.recycle();
            }catch(RuntimeException unavailable){cached=new AdjustedIcon(original,0);}
            adjustedIcons.put(original,cached);return cached;
        }
        private long releasedAt;
        Key(Context c){super(c);setFocusable(true);}
        @Override public void setPressed(boolean pressed){
            boolean wasPressed=isPressed();super.setPressed(pressed);
            if(wasPressed&&!pressed)releasedAt=SystemClock.uptimeMillis();
            invalidate();
        }
        void update(Bitmap b,int n,int l,int color){icon=b;count=n;level=l;accent=color;invalidate();}
        @Override protected void onDraw(Canvas c){
            float press=isPressed()?1f:Math.max(0f,1f-(SystemClock.uptimeMillis()-releasedAt)/140f);
            if(isEnabled() && press>0f){
                paint.setColor(Color.argb(Math.round(68*press),255,255,255));
                rect.set(0,0,getWidth(),getHeight());c.drawRoundRect(rect,8,8,paint);
                if(!isPressed())postInvalidateOnAnimation();
            }
            float x=getWidth()/2f,y=getHeight()/2f-5;
            if(ccnc){
                float share=isEnabled()?1:ClimateGlyphs.OFF;
                float k=map?sign:1f,wide=.76f*k,narrow=.74f*k;
                if(glyph==null||drawnWhat!=what||drawnX!=x||drawnY!=y||drawnK!=k){
                    glyph=what==WHEEL?ClimateGlyphs.wheel(x-61.4f*wide,y-50*wide,wide):ClimateGlyphs.seat(what,x-61*narrow,y-50*narrow,narrow,right,3f);
                    drawnWhat=what;drawnX=x;drawnY=y;drawnK=k;
                }
                glyph.draw(c,paint,ClimateGlyphs.faint(ClimateGlyphs.INK,share));
                ClimateGlyphs.marks(c,paint,x,y+Math.round(23*k),count,level,ClimateGlyphs.faint(accent,share),ClimateGlyphs.faint(ClimateGlyphs.UNLIT_BAR,share),14,4,4,28);return;
            }
            if(icon==null)return;
            paint.setColor(level>0?accent:Color.WHITE);paint.setAlpha(isEnabled()?255:100);
            AdjustedIcon image=adjusted(icon);
            rect.set(x-18+image.offset,y-18,x+18+image.offset,y+18);c.save();if(right)c.scale(-1,1,x,y);
            c.drawBitmap(image.mask,null,rect,paint);c.restore();
            float width=count==1?27:13,start=x-(count*width+(count-1)*3)/2;
            for(int i=0;i<count;i++){paint.setColor(i<level?accent:0xff596267);float l=start+i*(width+3);rect.set(l,y+23,l+width,y+27);c.drawRoundRect(rect,2,2,paint);}
        }
    }
}
