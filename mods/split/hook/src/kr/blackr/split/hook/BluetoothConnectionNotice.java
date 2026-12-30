/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Read-only, temporary connection announcement. This class never changes the
 * selected split page, climate rail or device connection. All entry points must
 * be called on the UI thread; the caller must independently verify priority,
 * fresh configuration and event identity before calling show().
 */
final class BluetoothConnectionNotice {
    interface WindowPort {
        boolean attach(View root);
        void remove(View root);
        /** Touchable window covering only the card, in screen coordinates. */
        default boolean attachTouchable(View root,int x,int y,int width,int height){return false;}
        /** Moves an attached card window to y (screen). */
        default void move(View root,int y){}
        /** An independent port for one more stacked card; null when not supported. */
        default WindowPort another(){return null;}
        /** A ccNC card (CcncCard) anywhere on the screen. touch: the only part of the window that takes touches, null for none. */
        default boolean attachCard(View root,int x,int y,int width,int height,int[] touch){return false;}
    }
    interface Listener { void onVisible(); void onUnavailable(); }
    static final class Layout {
        final int railWidth,panelHeight;
        final boolean rounded,light;
        Layout(int railWidth,int panelHeight,boolean rounded,boolean light){
            this.railWidth=railWidth;this.panelHeight=panelHeight;this.rounded=rounded;this.light=light;
        }
        boolean valid(){return (railWidth==0||railWidth==76) && (panelHeight==635||panelHeight==720);}
        boolean same(Layout other){return other!=null && railWidth==other.railWidth && panelHeight==other.panelHeight
                && rounded==other.rounded && light==other.light;}
    }
    private static final long READY_MS=1200, DISPLAY_MS=4500, ACTION_DISPLAY_MS=6500;
    private final Context context;
    private final Handler ui;
    private final WindowPort windows;
    private FrameLayout root;
    private View card;
    private Layout layout;
    private Listener listener;
    private long generation;
    private boolean visible,renderQueued;





    static abstract class Place {
        private int top,height;
        /** A card above has left: go to y (screen). */
        abstract void move(int y);

        boolean leave(){return false;}
    }
    private static final java.util.ArrayList<Place> STACK=new java.util.ArrayList<Place>();
    static final int MAX_STACK=3,STACK_GAP=12,SCREEN_HEIGHT=720;
    /** Room the first count banners take, each with the gap under it. */
    static int stackedHeight(int count){
        int sum=0;for(int i=0;i<count && i<STACK.size();i++)sum+=STACK.get(i).height+STACK_GAP;
        return sum;
    }
    /** The place under the cards that are up, as its y; the oldest leave while there are three or a tall one does not fit. */
    static int join(Place place,int top,int height){
        STACK.remove(place);
        for(int i=0;i<STACK.size() && (STACK.size()>=MAX_STACK || top+stackedHeight(STACK.size())+height>SCREEN_HEIGHT);)
            if(!STACK.get(i).leave())i++;
        place.top=top;place.height=height;
        int y=top+stackedHeight(STACK.size());STACK.add(place);return y;
    }
    static void quit(Place place){if(STACK.remove(place))restack();CcncShape.quit(place);}
    private final class Own extends Place {
        @Override void move(int y){if(root!=null)windows.move(root,y);}
        @Override boolean leave(){clear();return true;}
        void check(boolean permitted,Layout current){validate(permitted,current);}
    }
    private final Own place=new Own();
    /** A separate card for the next notice, so this one can stay up; null when windows cannot be split. */
    BluetoothConnectionNotice another(){
        WindowPort port;try{port=windows.another();}catch(RuntimeException | LinkageError e){port=null;}
        return port==null?null:new BluetoothConnectionNotice(context,ui,port);
    }
    boolean showing(){return root!=null;}
    /** Banners on screen now (the voice answer card goes below them). */
    static int stacked(){return STACK.size();}
    static void validateAll(boolean permitted,Layout current){
        for(Place p:new java.util.ArrayList<Place>(STACK))if(p instanceof Own)((Own)p).check(permitted,current);
        for(Place p:CcncShape.all())if(p instanceof Own)((Own)p).check(permitted,current);
    }
    private static void restack(){
        for(int i=0;i<STACK.size();i++){Place p=STACK.get(i);
            try{p.move(p.top+stackedHeight(i));}catch(RuntimeException | LinkageError ignored){}}
    }
    /**
     * The ringing call takes the top place and keeps it, so that its buttons never move under a finger; the notices go
     * below it, and the oldest leave when there is no room.
     */
    static void callOnTop(Place call,int top,int height){
        STACK.remove(call);
        for(int i=0;i<STACK.size() && (STACK.size()>=MAX_STACK || top+height+stackedHeight(STACK.size())>SCREEN_HEIGHT);)
            if(!STACK.get(i).leave())i++;
        call.top=top;call.height=height;STACK.add(0,call);restack();
    }

    BluetoothConnectionNotice(Context context,Handler ui,WindowPort windows){
        if(context==null || ui==null || windows==null)throw new IllegalArgumentException();
        this.context=context;this.ui=ui;this.windows=windows;
    }
    boolean show(boolean permitted,Layout requested,BluetoothNoticeMessage.Kind kind,boolean connected,Listener callback){
        String message=BluetoothNoticeMessage.text(kind,connected);
        if(stock)return showCcnc(permitted,requested,null,false,message,null,null,callback);
        return showCard(permitted,requested,null,message,false,null,null,callback);
    }
    /**
     * Relayed stock notice (CarPlay connection, smart ventilation, driver
     * position memory). The text comes from the stock notification itself.
     * With a button the card gets its own touchable window; without one the
     * card never takes input.
     */
    boolean showStock(boolean permitted,Layout requested,StockNoticeKind kind,String heading,String message,
            String buttonLabel,Runnable buttonAction,Listener callback){
        return showStock(permitted,requested,kind,heading,message,0,buttonLabel,buttonAction,callback);
    }
    /** iconRes: the stock notification's own small icon in kind's package (0 = drawn icon). */
    boolean showStock(boolean permitted,Layout requested,StockNoticeKind kind,String heading,String message,int iconRes,
            String buttonLabel,Runnable buttonAction,Listener callback){
        if(kind==null || message==null)return false;
        boolean air=kind==StockNoticeKind.SMART_VENT;

        projectionGlyph=kind==StockNoticeKind.CARPLAY_CONNECTED || kind==StockNoticeKind.CARPLAY_VR_GUIDE || kind==StockNoticeKind.CARPLAY_STATUS?1:kind==StockNoticeKind.ANDROID_AUTO_CONNECTED?2:0;

        stockIcon=projectionGlyph!=0?projectionBadge(projectionGlyph==1?"media_source_carplay":"media_source_android_auto",requested.light)
                :iconRes==0?null:stockDrawable(kind.packageName,iconRes);
        try{return stock?showCcnc(permitted,requested,kind,air,message,buttonLabel,buttonAction,callback)
                :showCard(permitted,requested,heading,message,air,buttonLabel,buttonAction,callback);}
        finally{stockIcon=null;projectionGlyph=0;}
    }
    private volatile long timerStart,timerLength;private int timerColor,timerRadius;
    private android.graphics.drawable.Drawable stockIcon;
    private int projectionGlyph;
    static final String MOD_PACKAGE="kr.blackr.customsplit";
    private android.graphics.drawable.Drawable projectionBadge(String name,boolean light){
        try{
            android.content.res.Resources res=context.createPackageContext(MOD_PACKAGE,0).getResources();
            int id=res.getIdentifier(name,"drawable",MOD_PACKAGE);
            if(id==0)return null;
            android.graphics.drawable.Drawable d=res.getDrawable(id).mutate();
            d.setColorFilter(UiColors.glyph(light),android.graphics.PorterDuff.Mode.SRC_IN);
            return d;
        }catch(Exception | LinkageError ignored){return null;}
    }
    private android.graphics.drawable.Drawable stockDrawable(String packageName,int id){
        try{
            Context other=context.createPackageContext(packageName,0);
            android.graphics.drawable.Drawable d=other.getResources().getDrawable(id);
            if(d==null || d.getIntrinsicWidth()<=0 || d.getIntrinsicHeight()<=0)return null;
            return d.mutate();
        }catch(Exception | LinkageError ignored){return null;}
    }
    /** Same independent right-hand window for the identified OEM circulation events. */
    boolean showAir(boolean permitted,Layout requested,AirCirculationEvent event,Listener callback){
        if(event==null)return false;
        if(stock)return showCcnc(permitted,requested,null,true,event.message,null,null,callback);
        return showCard(permitted,requested,null,event.message,true,null,null,callback);
    }
    /** The same notice in the ccNC look: the same times until it must be seen, another card, place and way to come and go. */
    private boolean showCcnc(boolean permitted,Layout requested,StockNoticeKind kind,boolean air,String message,
            String buttonLabel,final Runnable buttonAction,Listener callback){
        clear();
        if(!permitted || requested==null || !requested.valid() || callback==null)return false;
        final long id=++generation;
        layout=requested;listener=callback;
        CcncShape.Plan plan=CcncShape.plan(kind,air,message,buttonAction==null?null:buttonLabel,requested.railWidth,requested.rounded,CcncCard.measure());
        final CcncCard next=new CcncCard(context,plan,stockIcon,()->{if(id==generation && buttonAction!=null)buttonAction.run();});
        next.drawn=()->{
            if(id!=generation || visible || renderQueued)return;
            renderQueued=true;
            ui.post(()->{if(id!=generation)return;renderQueued=false;confirm(id);});
        };
        if(plan.closes)next.setOnClickListener(v->exit(id));
        FrameLayout nextRoot=new FrameLayout(context);
        root=nextRoot;card=next;
        try{
            CcncShape.enter(place,plan.spot);
            if(!next.show(nextRoot,windows,requested.railWidth,true)){clear();return false;}
            next.come(()->{if(id==generation)next.invalidate();});
            ui.postDelayed(()->{if(id==generation && !visible)unavailable();},READY_MS);
            ui.postDelayed(()->{if(id==generation && visible)exit(id);},plan.stay);
            return true;
        }catch(RuntimeException | LinkageError failure){clear();return false;}
    }
    private boolean showCard(boolean permitted,Layout requested,String heading,String message,final boolean air,
            String buttonLabel,final Runnable buttonAction,Listener callback){
        clear();
        if(!permitted || requested==null || !requested.valid() || callback==null)return false;
        final int[] bounds=bannerGeometry(requested);
        if(bounds==null)return false;
        final long id=++generation;
        layout=requested;listener=callback;
        final FrameLayout nextRoot=new FrameLayout(context);
        final LinearLayout nextCard=new LinearLayout(context){
            final Paint timerPaint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void dispatchDraw(Canvas canvas){
                super.dispatchDraw(canvas);
                // Time left until the banner goes away, as a shrinking bar along the bottom.
                long started=timerStart,length=timerLength;
                if(id==generation && started>0 && length>0){
                    float left=1f-(float)(android.os.SystemClock.elapsedRealtime()-started)/length;
                    if(left>0f){
                        // Corner to corner along the bottom edge, clipped to the rounded card.
                        int w=getWidth(),h=getHeight();
                        int save=canvas.save();
                        if(timerRadius>0){
                            android.graphics.Path edge=new android.graphics.Path();
                            edge.addRoundRect(new android.graphics.RectF(0,0,w,h),timerRadius,timerRadius,android.graphics.Path.Direction.CW);
                            canvas.clipPath(edge);
                        }
                        timerPaint.setColor(timerColor);
                        canvas.drawRect(0,h-6,w*Math.min(1f,left),h,timerPaint);
                        canvas.restoreToCount(save);
                        postInvalidateDelayed(33);
                    }
                }
                if(id==generation && !visible && !renderQueued){
                    renderQueued=true;
                    ui.post(()->{if(id!=generation)return;renderQueued=false;confirm(id);});
                }
            }
        };

        nextCard.setOrientation(LinearLayout.HORIZONTAL);nextCard.setGravity(Gravity.CENTER_VERTICAL);nextCard.setPadding(26,20,26,20);
        GradientDrawable background=new GradientDrawable();UiColors.card(background,requested.light);
        background.setCornerRadius(requested.rounded?CORNER:0);nextCard.setBackground(background);
        final int iconColor=UiColors.accent(requested.light);
        final boolean info=heading!=null && !air;
        View icon=new View(context){
            final Paint stroke=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);stroke.setColor(iconColor);
                if(info){
                    float w=getWidth(),h=getHeight();
                    stroke.setStyle(Paint.Style.STROKE);stroke.setStrokeWidth(Math.max(2f,w*.075f));
                    canvas.drawCircle(w/2f,h/2f,w*.42f,stroke);
                    stroke.setStyle(Paint.Style.FILL);
                    canvas.drawCircle(w/2f,h*.30f,w*.055f,stroke);
                    canvas.drawRect(w*.455f,h*.42f,w*.545f,h*.74f,stroke);
                    return;
                }
                if(air){
                    stroke.setStyle(Paint.Style.FILL);
                    float w=getWidth(),h=getHeight();
                    canvas.drawCircle(w/3f,h*3f/8f,w/6f,stroke);
                    canvas.drawCircle(w*17f/24f,h*11f/24f,w/12f,stroke);
                    canvas.drawCircle(w*13f/24f,h*17f/24f,w/8f,stroke);
                    return;
                }
                stroke.setStyle(Paint.Style.STROKE);
                stroke.setStrokeWidth(Math.max(2f,getWidth()*.075f));stroke.setStrokeCap(Paint.Cap.ROUND);
                stroke.setStrokeJoin(Paint.Join.ROUND);
                float w=getWidth(),h=getHeight();
                canvas.drawLine(.50f*w,.10f*h,.50f*w,.90f*h,stroke);
                canvas.drawLine(.50f*w,.10f*h,.78f*w,.29f*h,stroke);
                canvas.drawLine(.78f*w,.29f*h,.23f*w,.73f*h,stroke);
                canvas.drawLine(.50f*w,.90f*h,.78f*w,.71f*h,stroke);
                canvas.drawLine(.78f*w,.71f*h,.23f*w,.27f*h,stroke);
            }
        };
        if(stockIcon!=null){
            // The OEM OSD's own glyph, tinted to the card accent.
            android.widget.ImageView glyph=new android.widget.ImageView(context);
            glyph.setImageDrawable(stockIcon);glyph.setScaleType(android.widget.ImageView.ScaleType.FIT_CENTER);
            glyph.setColorFilter(iconColor,android.graphics.PorterDuff.Mode.SRC_IN);
            nextCard.addView(glyph,new LinearLayout.LayoutParams(52,52));
        }else nextCard.addView(icon,new LinearLayout.LayoutParams(52,52));
        LinearLayout column=new LinearLayout(context);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f);
        columnParams.leftMargin=22;nextCard.addView(column,columnParams);
        final boolean light=requested.light;
        if(heading!=null){
            TextView title=new TextView(context);title.setTypeface(kr.blackr.split.core.Fonts.regular(null));title.setText(heading);title.setGravity(Gravity.LEFT);title.setSingleLine(true);
            title.setTextColor(UiColors.sub(light));title.setTextSize(TypedValue.COMPLEX_UNIT_PX,23f);
            column.addView(title,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        }
        TextView body=new TextView(context);body.setTypeface(kr.blackr.split.core.Fonts.regular(null));body.setText(message);
        body.setGravity(Gravity.LEFT);body.setTextColor(UiColors.text(requested.light));body.setMaxLines(3);body.setEllipsize(android.text.TextUtils.TruncateAt.END);
        body.setTextSize(TypedValue.COMPLEX_UNIT_PX,29f);
        try{body.setTypeface(kr.blackr.split.core.Fonts.regular(Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}
        catch(RuntimeException unavailable){body.setTypeface(kr.blackr.split.core.Fonts.regular(Typeface.create("devicedefault",Typeface.NORMAL)));}
        LinearLayout.LayoutParams bodyParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin=heading==null?0:4;column.addView(body,bodyParams);
        final boolean actionable=buttonLabel!=null && buttonAction!=null;
        if(actionable){
            TextView button=new TextView(context);button.setTypeface(kr.blackr.split.core.Fonts.regular(null));button.setText(buttonLabel);button.setGravity(Gravity.CENTER);
            button.setTextColor(UiColors.onAccent(light));button.setTextSize(TypedValue.COMPLEX_UNIT_PX,25f);
            android.graphics.drawable.StateListDrawable fills=new android.graphics.drawable.StateListDrawable();
            for(boolean held:new boolean[]{true,false}){
                GradientDrawable fill=new GradientDrawable();fill.setCornerRadius(40);
                fill.setColor(held?UiColors.held(UiColors.accent(light)):UiColors.accent(light));
                fills.addState(held?new int[]{android.R.attr.state_pressed}:new int[0],fill);
            }
            button.setBackground(fills);button.setPadding(30,0,30,0);
            button.setOnClickListener(v->{if(id==generation)buttonAction.run();});
            LinearLayout.LayoutParams buttonParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT,62);
            buttonParams.leftMargin=16;nextCard.addView(button,buttonParams);
        }

        bounds[3]=bounds[1]+fitHeight(nextCard,bounds[2]-bounds[0]);
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(bounds[2]-bounds[0],bounds[3]-bounds[1]);
        nextRoot.addView(nextCard,pos);

        nextCard.setOnTouchListener(new View.OnTouchListener(){
            float startY;
            @Override public boolean onTouch(View v,android.view.MotionEvent e){
                if(id!=generation)return false;
                switch(e.getActionMasked()){
                    case android.view.MotionEvent.ACTION_DOWN:startY=e.getRawY();return true;
                    case android.view.MotionEvent.ACTION_MOVE:v.setTranslationY(Math.min(0f,e.getRawY()-startY));return true;
                    case android.view.MotionEvent.ACTION_UP:
                        if(e.getRawY()-startY< -40f){exit(id);return true;}
                        v.animate().translationY(0).setDuration(160).start();return true;
                    case android.view.MotionEvent.ACTION_CANCEL:v.animate().translationY(0).setDuration(160).start();return true;
                    default:return true;
                }
            }
        });
        root=nextRoot;card=nextCard;
        try{
            // Banner-sized touchable window (button and swipe); the rest of the panel stays usable.
            boolean attached=windows.attachTouchable(nextRoot,left()+bounds[0],join(place,bounds[1],pos.height),pos.width,pos.height);
            if(!attached){clear();return false;}
            nextCard.setTranslationY(-(bounds[3]+8));
            nextCard.animate().translationY(0).setDuration(240).withEndAction(()->{
                if(id==generation && card==nextCard)nextCard.invalidate();
            }).start();
            ui.postDelayed(()->{if(id==generation && !visible)unavailable();},READY_MS);
            final long display=actionable?ACTION_DISPLAY_MS:DISPLAY_MS;
            timerColor=UiColors.timer(requested.light);timerRadius=requested.rounded?CORNER:0;timerLength=display;timerStart=android.os.SystemClock.elapsedRealtime();
            ui.postDelayed(()->{if(id==generation && visible)exit(id);},display);
            return true;
        }catch(RuntimeException | LinkageError failure){clear();return false;}
    }
    /** Bar color for the time-left bar on every banner. */
    static int timerColor(boolean light){return UiColors.timer(light);}




    static void drawTimer(View card,Canvas canvas,Paint paint,long started,long length,int color,int radius){
        if(started<=0 || length<=0)return;
        float left=1f-(float)(android.os.SystemClock.elapsedRealtime()-started)/length;
        if(left<=0f)return;
        int w=card.getWidth(),h=card.getHeight();
        int save=canvas.save();
        if(radius>0){
            android.graphics.Path edge=new android.graphics.Path();
            edge.addRoundRect(new android.graphics.RectF(0,0,w,h),radius,radius,android.graphics.Path.Direction.CW);
            canvas.clipPath(edge);
        }
        paint.setColor(color);
        canvas.drawRect(0,h-6,w*Math.min(1f,left),h,paint);
        canvas.restoreToCount(save);
        card.postInvalidateDelayed(33);
    }
    /** Banner bounds in the 640x720 right area: top of the panel, left of the climate rail. */
    static int[] bannerGeometry(Layout requested){
        int[] panel=AirCleaningNotice.panelGeometry(640,720,requested.railWidth,requested.panelHeight,requested.rounded);
        if(panel==null)return null;
        // Inside the (smaller, centred) widget: its margin plus 4 px.
        // The stock window starts at x=1276, this area at 1280.
        // Same margins as StockPanelCover.INSET_X/INSET_Y (24/22) and SQUARE_X/SQUARE_Y (12/10).
        int x=requested.rounded?24:12;
        int y=(requested.rounded?22+4:10)+below;
        return new int[]{x,y,640-requested.railWidth-x,y+BANNER_HEIGHT};
    }
    /** Every card at the top right starts this much lower while the navigation's own clock stands there (NaviLook). */
    private static int below;
    /** UI thread. The cards that are up go with it, also the ringing call. */
    static void lower(int pixels){
        if(pixels==below)return;
        int by=pixels-below;below=pixels;
        for(Place p:STACK)p.top+=by;
        restack();
    }
    private static int aside;
    /** UI thread. Beside the navigation's turn boxes instead of over them (NaviLook.aside); a card that is up stays where it is. */
    static void aside(int pixels){aside=pixels;}
    /** Screen x of the area bannerGeometry() counts from. */
    static int left(){return 1280-aside;}
    static final int BANNER_HEIGHT=156;




    static volatile int CORNER=10;
    private static volatile boolean stock;




    static boolean stock(){return stock;}
    /** Applies the chosen style; true when it changed (callers redraw). */
    static boolean style(String name){
        int next="pleos".equals(name)?24:10;boolean nextStock="stock".equals(name);
        if(next==CORNER && nextStock==stock)return false;
        CORNER=next;stock=nextStock;return true;
    }

    static volatile int WIDGET_CORNER=10;
    static boolean widgetStyle(String name){
        int next="pleos".equals(name)?24:10;
        if(next==WIDGET_CORNER)return false;
        WIDGET_CORNER=next;return true;
    }
    static final int MIN_BANNER_HEIGHT=112,MAX_BANNER_HEIGHT=260;
    /** Height that fits the card's content at this width; the fixed height when it cannot be measured. */
    static int fitHeight(View card,int width){
        try{
            card.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(0,View.MeasureSpec.UNSPECIFIED));
            int h=card.getMeasuredHeight();
            if(h<=0)return BANNER_HEIGHT;
            return Math.max(MIN_BANNER_HEIGHT,Math.min(MAX_BANNER_HEIGHT,h));
        }catch(RuntimeException | LinkageError e){return BANNER_HEIGHT;}
    }
    /** Design C content for the air notices drawn in other hosts: icon, small heading, text. */
    static void fillBanner(LinearLayout card,View icon,String heading,String message,boolean light,boolean rounded){
        Context c=card.getContext();
        card.setOrientation(LinearLayout.HORIZONTAL);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(26,20,26,20);
        GradientDrawable bg=new GradientDrawable();UiColors.card(bg,light);bg.setCornerRadius(rounded?CORNER:0);card.setBackground(bg);
        card.addView(icon,new LinearLayout.LayoutParams(52,52));
        LinearLayout column=new LinearLayout(c);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f);
        columnParams.leftMargin=22;card.addView(column,columnParams);
        TextView title=new TextView(c);title.setTypeface(kr.blackr.split.core.Fonts.regular(null));title.setText(heading);title.setGravity(Gravity.LEFT);title.setSingleLine(true);
        title.setTextColor(UiColors.sub(light));title.setTextSize(TypedValue.COMPLEX_UNIT_PX,23f);
        column.addView(title,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView body=new TextView(c);body.setTypeface(kr.blackr.split.core.Fonts.regular(null));body.setText(message);body.setGravity(Gravity.LEFT);body.setMaxLines(3);body.setEllipsize(android.text.TextUtils.TruncateAt.END);
        body.setTextColor(UiColors.text(light));body.setTextSize(TypedValue.COMPLEX_UNIT_PX,29f);
        try{body.setTypeface(kr.blackr.split.core.Fonts.regular(Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf")));}
        catch(RuntimeException unavailable){body.setTypeface(kr.blackr.split.core.Fonts.regular(Typeface.create("devicedefault",Typeface.NORMAL)));}
        LinearLayout.LayoutParams bodyParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        bodyParams.topMargin=4;column.addView(body,bodyParams);
    }
    private void confirm(long id){
        if(id!=generation || visible || root==null || card==null)return;
        if(card instanceof CcncCard && !((CcncCard)card).settled())return;
        Rect a=new Rect(),b=new Rect();
        if(!root.isAttachedToWindow() || !root.isShown() || !card.isAttachedToWindow()
                || card.getVisibility()!=View.VISIBLE || root.getAlpha()<.99f || card.getAlpha()<.99f
                || Math.abs(card.getTranslationX())>1f || Math.abs(card.getTranslationY())>1f || !card.getGlobalVisibleRect(a)
                || !root.getGlobalVisibleRect(b) || !a.intersect(b)
                || a.right-a.left<card.getWidth()-1 || a.bottom-a.top<card.getHeight()-1)return;
        visible=true;
        try{listener.onVisible();}catch(RuntimeException ignored){}
    }
    /** Call whenever the source priority, window state or settings change. */
    void validate(boolean permitted,Layout current){
        if(root==null)return;

        // Siri hint the moment it drew. A card is its own window, so a geometry change keeps it; only lost
        // permission (reverse camera, call) or a card that is no longer on screen closes it.
        if(!permitted || layout==null || current==null
                || (visible && (!root.isAttachedToWindow() || !root.isShown()))){clear();return;}
        layout=current;
    }
    void clear(){
        generation++;timerStart=0;FrameLayout old=root;View oldCard=card;
        root=null;card=null;layout=null;listener=null;visible=false;renderQueued=false;
        if(oldCard instanceof CcncCard)((CcncCard)oldCard).still();
        else if(oldCard!=null)try{oldCard.animate().cancel();}catch(RuntimeException ignored){}
        if(old!=null)try{windows.remove(old);}catch(RuntimeException | LinkageError ignored){}
        quit(place);
    }
    private void unavailable(){Listener old=listener;clear();if(old!=null)try{old.onUnavailable();}catch(RuntimeException ignored){}}
    private void exit(final long id){
        final View old=card;if(old==null || layout==null)return;
        if(old instanceof CcncCard){
            ((CcncCard)old).leave(()->{if(generation==id && card==old)clear();});
            ui.postDelayed(()->{if(generation==id && card==old)clear();},350);
            return;
        }
        old.animate().translationY(-(old.getHeight()+24)).setDuration(220).withEndAction(()->{
            if(generation==id && card==old)clear();
        }).start();
        ui.postDelayed(()->{if(generation==id && card==old)clear();},350);
    }
}
