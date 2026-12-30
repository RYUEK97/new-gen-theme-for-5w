/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;








final class NaviVoiceFocus {
    static final String BAR_PREFIX="dev.neev.ccnc_media.BottomMediaView";

    static final int SEARCH_LEFT=4,SEARCH_TOP=2,SEARCH_RIGHT=108,SEARCH_BOTTOM=102;
    private static boolean installed;
    private static volatile boolean voice;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    private static final java.util.Map<ViewTreeObserver.OnWindowFocusChangeListener,Gate> gates=
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<ViewTreeObserver.OnWindowFocusChangeListener,Gate>());
    private static WeakReference<Activity> map=new WeakReference<Activity>(null);
    private static View shade;
    private static ModContext mod;

    private NaviVoiceFocus(){}

    /** A press on the climate bar's place that the map got instead, next to the bar's own lines in core.log. */
    private static void noteTouchesAtTheBar(){
        try{
            Bridge.hookMethod(Activity.class.getDeclaredMethod("dispatchTouchEvent",android.view.MotionEvent.class),new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    if(p.args==null||p.args.length!=1||!(p.args[0] instanceof android.view.MotionEvent))return;
                    android.view.MotionEvent e=(android.view.MotionEvent)p.args[0];
                    if(e.getActionMasked()==android.view.MotionEvent.ACTION_DOWN&&e.getRawX()>=BAR_PLACE)
                        kr.blackr.split.climate.RailLog.line("the map got the touch "+Math.round(e.getRawX())+","+Math.round(e.getRawY()));
                }
            });
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","map touches are not noted: "+failure);}
    }
    /** The open bar with the guard beside it (StockPanelEntry): 1920-76-24, and a little more. */
    static final int BAR_PLACE=1800;
    private static boolean floorLogged;
    private static void dumpTree(View v,int depth){
        if(depth>14)return;
        StringBuilder line=new StringBuilder();for(int i=0;i<depth;i++)line.append(' ');
        line.append(v.getClass().getName());
        try{if(v.getId()!=View.NO_ID)line.append(" #").append(v.getResources().getResourceEntryName(v.getId()));}catch(RuntimeException ignored){}
        int[] at=new int[2];v.getLocationOnScreen(at);
        line.append(" @").append(at[0]).append(',').append(at[1]).append(' ').append(v.getWidth()).append('x').append(v.getHeight());
        if(v.getVisibility()!=View.VISIBLE)line.append(" vis=").append(v.getVisibility());
        if(v instanceof android.widget.TextView)line.append(" '").append(((android.widget.TextView)v).getText()).append('\'');
        if(v instanceof android.widget.AdapterView)line.append(" count=").append(((android.widget.AdapterView<?>)v).getCount());
        android.util.Log.i("CustomSplitFloor",line.toString());
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)dumpTree(g.getChildAt(i),depth+1);}
    }
    static void install(ModContext m,LoadedApp app){
        if(installed||app==null||app.context==null)return;
        mod=m;
        try{
            Bridge.hookMethod(ViewTreeObserver.class.getDeclaredMethod("addOnWindowFocusChangeListener",ViewTreeObserver.OnWindowFocusChangeListener.class),new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        Object l=p.args==null||p.args.length!=1?null:p.args[0];
                        if(l==null||l instanceof Gate||!l.getClass().getName().startsWith(BAR_PREFIX))return;
                        ViewTreeObserver.OnWindowFocusChangeListener original=(ViewTreeObserver.OnWindowFocusChangeListener)l;
                        Gate g=gates.get(original);if(g==null){g=new Gate(original);gates.put(original,g);}
                        p.args[0]=g;
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            Bridge.hookMethod(ViewTreeObserver.class.getDeclaredMethod("removeOnWindowFocusChangeListener",ViewTreeObserver.OnWindowFocusChangeListener.class),new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        Object l=p.args==null||p.args.length!=1?null:p.args[0];
                        if(l==null||l instanceof Gate)return;
                        Gate g=gates.remove(l);if(g!=null)p.args[0]=g;
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            MethodHook resumed=new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(!(p.thisObject instanceof Activity))return;
                map=new WeakReference<Activity>((Activity)p.thisObject);
                // The split process looks at once: its climate bar was back up to a second after the map, and a press in that second went to the map.
                try{((Activity)p.thisObject).getContentResolver().notifyChange(android.net.Uri.parse("content://kr.blackr.customsplit.config/climate-host"),null,false);}
                catch(RuntimeException | LinkageError ignored){}
            }};
            Bridge.hookMethod(Activity.class.getDeclaredMethod("onResume"),resumed);
            // The theme can attach a new bar in the middle of a voice session (car 1.1.2, w7): it must not go back
            // between the map and the voice window, so it is added without the map's token too.
            try{
                Class<?> wg=Class.forName("android.view.WindowManagerGlobal");
                Bridge.hookMethod(wg.getDeclaredMethod("addView",View.class,ViewGroup.LayoutParams.class,android.view.Display.class,android.view.Window.class),new MethodHook(){
                    @Override protected void beforeHookedMethod(Param p){
                        try{
                            if(!voice || p.args==null || p.args.length!=4 || p.args[3]==null)return;
                            if(!(p.args[1] instanceof android.view.WindowManager.LayoutParams) || !isBar((android.view.WindowManager.LayoutParams)p.args[1]))return;
                            android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)p.args[1];
                            if(lp.token!=null)return;
                            if(lp.packageName==null && p.args[0] instanceof View)lp.packageName=((View)p.args[0]).getContext().getPackageName();
                            p.args[3]=null;
                            if(barHidden){lp.alpha=0f;lp.flags|=android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;}
                            android.util.Log.i("CustomSplitVoice","new theme bar kept out of the map's windows");
                        }catch(RuntimeException | LinkageError ignored){}
                    }
                });
            }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar add hook unavailable: "+failure);}

            // so it can be redrawn in the split style. Read only.
            Bridge.hookMethod(android.widget.TextView.class.getDeclaredMethod("setText",CharSequence.class,android.widget.TextView.BufferType.class,boolean.class,int.class),new MethodHook(){
                @Override protected void afterHookedMethod(Param p){
                    try{
                        if(floorLogged || p.args==null || !(p.args[0] instanceof CharSequence) || !String.valueOf(p.args[0]).contains("현재 위치 선택"))return;
                        floorLogged=true;final View v=(View)p.thisObject;
                        new Handler(Looper.getMainLooper()).postDelayed(()->{try{View top=v.getRootView();dumpTree(top,0);}catch(RuntimeException ignored){}},800);
                    }catch(RuntimeException | LinkageError ignored){}
                }});
            // Another navigation screen (search, destination) replaces the map: the page changed, no shade.
            Bridge.hookMethod(Activity.class.getDeclaredMethod("onPause"),new MethodHook(){@Override protected void afterHookedMethod(Param p){
                if(p.thisObject==map.get())ui.post(new Runnable(){public void run(){hideShade();}});
            }});
            IntentFilter f=new IntentFilter();
            f.addAction(VoiceSplitGate.START);f.addAction(VoiceSplitGate.BEGIN);f.addAction(VoiceSplitGate.FINISH);
            f.addAction("com.mobis.intent.action.VR_ACTIVITY_BEGIN_TO_NAVI");f.addAction(STOCK_SCENE);
            Context c=app.context.getApplicationContext()!=null?app.context.getApplicationContext():app.context;
            c.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){
                String a=intent==null?null:intent.getAction();
                if(VoiceSplitGate.START.equals(a)||VoiceSplitGate.BEGIN.equals(a)){if(enabled()){
                    ui.removeCallbacks(goBack);
                    // Voice again before the bar went back: it stays where it is.
                    if(!voice){ui.removeCallbacks(unhide);barHidden=false;if(swap.busy())swap.abandon();}
                    voice=true;showShade();
                    restackContext=context;ui.removeCallbacks(restack);ui.removeCallbacks(restackLate);ui.post(restack);ui.postDelayed(restackLate,1300);}}
                else if(VoiceSplitGate.FINISH.equals(a)){voice=false;hideShade();ui.removeCallbacks(restack);ui.removeCallbacks(restackLate);settle();releaseAll();}
                else if(STOCK_SCENE.equals(a)){
                    // The voice app shows one of its own screens (list, "이 장소로 안내할까요?"): no bar over it.
                    if(voice&&enabled()){restackContext=context;barHidden=true;ui.removeCallbacks(restack);ui.post(restack);
                        ui.removeCallbacks(unhide);ui.postDelayed(unhide,60000);}
                }
                else {
                    hideShade();
                    // The voice window often appears 0.5-0.8 s after VR_START (car 22:42:57 "+792ms"), after the
                    // 350 ms re-add: do it again once the voice activity is really up, so its stock screens
                    // (result list, guidance question) are not left under the map.
                    if(voice&&enabled()){restackContext=context;ui.removeCallbacks(restack);ui.postDelayed(restack,250);}
                }
            }},f);
            installed=true;
            android.util.Log.i("CustomSplitVoice","navi voice focus ready");
            noteTouchesAtTheBar();
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","navi voice focus unavailable: "+failure);}
    }

    // WindowManager, so it carries the map's app token and sits in the window list right above NaviApp. The voice
    // window above it then restarts the app layer count (21000/21005) and lands under the map (21015/21020): every
    // stock voice screen was invisible, sound only. The old re-add copied the params WITH that token, so the bar

    // re-added with no token while voice is up: it is then ordered by its own layer, above all apps, and the voice
    // window follows the map directly (21025/21030 as on a stock car).
    static final boolean RESTACK=true;
    static final String STOCK_SCENE="kr.blackr.split.action.VOICE_STOCK_SCENE";
    private static Context restackContext;
    private static View liftedBar;private static android.os.IBinder liftedToken;
    private static boolean barHidden;
    private static Object[] findBar() throws Exception {
        Class<?> g=Class.forName("android.view.WindowManagerGlobal");
        Object global=g.getMethod("getInstance").invoke(null);
        java.lang.reflect.Field fv=g.getDeclaredField("mViews"),fp=g.getDeclaredField("mParams");fv.setAccessible(true);fp.setAccessible(true);
        Object views=fv.get(global),params=fp.get(global);
        synchronized(global){
            java.util.List<?> vl=views instanceof java.util.List?(java.util.List<?>)views:java.util.Arrays.asList((Object[])views);
            java.util.List<?> pl=params instanceof java.util.List?(java.util.List<?>)params:java.util.Arrays.asList((Object[])params);
            for(int i=0;i<vl.size() && i<pl.size();i++){
                Object q=pl.get(i);
                if(q instanceof android.view.WindowManager.LayoutParams && isBar((android.view.WindowManager.LayoutParams)q))return new Object[]{vl.get(i),q};
            }
        }
        return null;
    }
    static boolean isBar(android.view.WindowManager.LayoutParams lp){CharSequence t=lp==null?null:lp.getTitle();return t!=null && "ccnc_media".contentEquals(t);}
    private static android.view.WindowManager plainWm(View bar){
        Context c=bar.getContext().getApplicationContext();if(c==null)c=restackContext;
        return (android.view.WindowManager)c.getSystemService(Context.WINDOW_SERVICE);
    }
    /** Second pass once the voice window is surely up (car: displayed 0.5-0.9 s after VR_START). */
    private static final Runnable restackLate=new Runnable(){public void run(){restack.run();}};
    /** Voice is up: the bar must not sit between the map and the voice window. */
    private static final Runnable restack=new Runnable(){public void run(){
        try{
            if(!RESTACK || !voice)return;
            if(swap.busy()){
                if(!barHidden)return;
                // A stock voice screen comes up in the middle of the move: no bar and no picture over it.
                swap.finish();
            }
            Object[] found=findBar();if(found==null)return;
            View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];
            if(lp.token!=null){
                if(!bar.isAttachedToWindow())return;
                if(!barHidden){swapNow();return;}
                lift(bar,lp);
            }else if(liftedBar!=bar){liftedBar=bar;undim(bar);}
            applyHidden(bar,lp);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar restack failed: "+failure);}
    }};
    /** Out of the map's windows. */
    private static void lift(View bar,android.view.WindowManager.LayoutParams lp){
        android.os.IBinder token=lp.token;android.view.WindowManager wm=plainWm(bar);
        keepContent(bar);
        wm.removeViewImmediate(bar);
        lp.token=null;
        try{wm.addView(bar,lp);}
        catch(RuntimeException failure){

            lp.token=token;
            try{wm.addView(bar,lp);}catch(RuntimeException again){android.util.Log.w("CustomSplitVoice","theme bar lost: "+again);}
            android.util.Log.w("CustomSplitVoice","theme bar could not leave the map's windows: "+failure);return;
        }
        liftedBar=bar;liftedToken=token;
        android.util.Log.i("CustomSplitVoice","theme bar moved out of the map's windows for voice");
        undim(bar);
    }


    // between taking the bar off and its first new frame, and after it a bar without song and picture, because the theme's

    // stops the second. The picture has no token either: it is ordered by its own layer after every app window
    // (addFreeWindowToListLocked), so it never sits between the map and the voice window.
    static final String STILL="ccnc_media_still";
    static final long GO_BACK_MS=600;

    static final long HELD_LOOK_MS=100,HELD_MAX_MS=3000;
    private static Still still;private static View stillOf;private static android.view.WindowManager.LayoutParams stillAt;
    private static boolean barDrawn;
    private static final BarSwap swap=new BarSwap(new BarSwap.Port(){
        @Override public boolean putStill(){return NaviVoiceFocus.putStill();}
        @Override public boolean barResizing(){
            try{
                Object[] found=findBar();if(found==null)return false;
                View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];
                return bar.isAttachedToWindow() && bar.isShown() && bar.getWidth()>0 && (bar.getWidth()!=lp.width || bar.getHeight()!=lp.height);
            }catch(Exception | LinkageError failure){return false;}
        }
        @Override public boolean stillDrawn(){return still!=null && still.drawn;}
        @Override public void dropStill(){NaviVoiceFocus.dropStill();}
        @Override public boolean barInPlace(){
            try{
                Object[] found=findBar();
                if(found==null || found[0]!=stillOf || stillAt==null)return false;
                View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];
                return bar.getParent()!=null && bar.getVisibility()==View.VISIBLE && lp.x==stillAt.x && lp.y==stillAt.y && lp.width==stillAt.width && lp.height==stillAt.height;
            }catch(Exception | LinkageError failure){return false;}
        }
        @Override public void move(){
            try{
                Object[] found=findBar();if(found==null)return;
                View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];
                if(!bar.isAttachedToWindow())return;
                if(voice){if(lp.token!=null)lift(bar,lp);}
                else if(lp.token==null)putBack(bar,lp);
            }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar move failed: "+failure);}
        }
        @Override public boolean barDrawn(){return barDrawn;}
    });
    private static final Runnable swapStep=new Runnable(){public void run(){stepLater(swap.step(android.os.SystemClock.uptimeMillis()));}};
    private static void stepLater(long wait){ui.removeCallbacks(swapStep);if(wait>=0)ui.postDelayed(swapStep,wait);}
    private static void swapNow(){stepLater(swap.start(android.os.SystemClock.uptimeMillis()));}
    private static boolean putStill(){
        android.graphics.Bitmap picture=null;
        try{
            dropStill();
            Object[] found=findBar();if(found==null)return false;
            View bar=(View)found[0];android.view.WindowManager.LayoutParams lp=(android.view.WindowManager.LayoutParams)found[1];

            if(!bar.isAttachedToWindow() || !bar.isShown() || bar.getAlpha()!=1f || lp.alpha!=1f || bar.getWidth()<=0 || bar.getHeight()<=0
                    || bar.getWidth()!=lp.width || bar.getHeight()!=lp.height)return false;
            picture=android.graphics.Bitmap.createBitmap(bar.getWidth(),bar.getHeight(),android.graphics.Bitmap.Config.ARGB_8888);
            bar.draw(new android.graphics.Canvas(picture));
            picture.setDensity(android.graphics.Bitmap.DENSITY_NONE);
            Context app=bar.getContext().getApplicationContext();
            Still view=new Still(app!=null?app:restackContext,picture);
            android.view.WindowManager.LayoutParams at=new android.view.WindowManager.LayoutParams();
            at.copyFrom(lp);at.token=null;at.setTitle(STILL);
            // Touches go through to the bar; one bitmap needs no GL surface, which would take longer to come up.
            at.flags|=android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|android.view.WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE;
            at.flags&=~android.view.WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED;
            plainWm(bar).addView(view,at);
            still=view;stillOf=bar;stillAt=at;barDrawn=false;
            return true;
        }catch(Exception | LinkageError | OutOfMemoryError failure){
            android.util.Log.w("CustomSplitVoice","no picture of the bar, plain move: "+failure);
            if(still==null && picture!=null)picture.recycle();
            return false;
        }
    }
    private static void dropStill(){
        Still view=still;View bar=stillOf;still=null;stillOf=null;stillAt=null;
        if(view==null)return;
        try{plainWm(bar).removeViewImmediate(view);}catch(RuntimeException failure){android.util.Log.w("CustomSplitVoice","bar picture: "+failure);}
    }
    private static final class Still extends View{
        private final android.graphics.Bitmap picture;boolean drawn;
        Still(Context c,android.graphics.Bitmap picture){super(c);this.picture=picture;}
        @Override protected void onDraw(android.graphics.Canvas canvas){canvas.drawBitmap(picture,0,0,null);drawn=true;}
    }
    /**
     * The theme's bar forgets its media source when it is attached (currentMode=-999) and clears song, singer and picture
     * a moment later. It is the same bar with the same song: give it its source back before that look, and ask the player
     * once for anything that came while the bar was off.
     */
    private static void keepContent(final View bar){
        final java.lang.reflect.Field mode;final int before;
        java.lang.reflect.Field f=null;int value=-999;
        try{Class<?> c=barClass(bar);if(c!=null){f=c.getDeclaredField("currentMode");f.setAccessible(true);value=f.getInt(bar);}}
        catch(NoSuchFieldException | IllegalAccessException | RuntimeException failure){f=null;}
        mode=f;before=value;barDrawn=false;final Object[] route=routeOf(bar);
        bar.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            @Override public void onViewDetachedFromWindow(View v){}
            @Override public void onViewAttachedToWindow(final View v){
                v.removeOnAttachStateChangeListener(this);
                if(mode!=null && before!=-999)try{
                    mode.setInt(v,before);
                    java.lang.reflect.Method ask=barClass(v).getDeclaredMethod("requestStock");ask.setAccessible(true);ask.invoke(v);
                }catch(ReflectiveOperationException | RuntimeException ignored){}
                giveRoute(v,route);
                if(voice)clearDim(v);
                final ViewTreeObserver drawing=v.getViewTreeObserver();
                drawing.addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){@Override public boolean onPreDraw(){
                    barDrawn=true;ViewTreeObserver now=v.getViewTreeObserver();if(now.isAlive())now.removeOnPreDrawListener(this);return true;
                }});
            }
        });
    }
    /** The route part forgets destination, distance and arrival too when it is taken off; the next answer is up to a second away. */
    private static final String[] ROUTE={"guiding","destination","distance","arrival","location","started","progressAt"};
    private static java.lang.reflect.Field field(Class<?> type,String name) throws NoSuchFieldException {
        java.lang.reflect.Field f=type.getDeclaredField(name);f.setAccessible(true);return f;
    }
    private static Object routeFeed(View bar) throws ReflectiveOperationException {Class<?> c=barClass(bar);return c==null?null:field(c,"routeFeed").get(bar);}
    private static Object[] routeOf(View bar){
        try{
            Object feed=routeFeed(bar);if(feed==null)return null;
            Object[] all=new Object[ROUTE.length];
            for(int i=0;i<all.length;i++)all[i]=field(feed.getClass(),ROUTE[i]).get(feed);
            return all;
        }catch(ReflectiveOperationException | RuntimeException failure){return null;}
    }
    private static void giveRoute(View bar,Object[] before){
        if(before==null)return;
        try{
            Object feed=routeFeed(bar);
            // Guidance began or ended in between: what the bar asked for just now is right.
            if(feed==null || !before[0].equals(field(feed.getClass(),ROUTE[0]).get(feed)))return;
            for(int i=1;i<before.length;i++)field(feed.getClass(),ROUTE[i]).set(feed,before[i]);
            java.lang.reflect.Method render=feed.getClass().getDeclaredMethod("render");render.setAccessible(true);render.invoke(feed);
        }catch(ReflectiveOperationException | RuntimeException ignored){}
    }
    private static Class<?> barClass(View bar){
        for(Class<?> c=bar.getClass();c!=null && c!=View.class;c=c.getSuperclass())if(c.getName().equals(BAR_PREFIX))return c;
        return null;
    }

    private static void applyHidden(View bar,android.view.WindowManager.LayoutParams lp){
        boolean hide=voice && barHidden;
        boolean now=lp.alpha==0f;
        if(hide==now)return;
        lp.alpha=hide?0f:1f;
        if(hide)lp.flags|=android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;else lp.flags&=~android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        try{plainWm(bar).updateViewLayout(bar,lp);android.util.Log.i("CustomSplitVoice",hide?"theme bar hidden for the stock voice screen":"theme bar shown again");}
        catch(RuntimeException failure){android.util.Log.w("CustomSplitVoice","theme bar alpha failed: "+failure);}
    }
    private static final Runnable unhide=new Runnable(){public void run(){
        barHidden=false;
        try{Object[] found=findBar();if(found!=null)applyHidden((View)found[0],(android.view.WindowManager.LayoutParams)found[1]);}
        catch(Exception | LinkageError ignored){}
    }};
    /**
     * Voice over: the bar is shown again at once and goes back into the map's windows, exactly as the theme added it, a
     * moment later: the voice screen has left and the split is open again by then, so the bar moves once and keeps its size.
     */
    private static void settle(){
        ui.removeCallbacks(unhide);barHidden=false;
        if(swap.busy())swap.abandon();
        try{
            Object[] found=findBar();
            if(found!=null)applyHidden((View)found[0],(android.view.WindowManager.LayoutParams)found[1]);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar settle failed: "+failure);}
        ui.removeCallbacks(goBack);ui.postDelayed(goBack,GO_BACK_MS);
        goBackBy=android.os.SystemClock.uptimeMillis()+HELD_MAX_MS;
    }
    private static long goBackBy;
    private static final Runnable goBack=new Runnable(){public void run(){
        if(voice)return;
        try{
            Object[] found=findBar();
            if(found==null || ((android.view.WindowManager.LayoutParams)found[1]).token!=null){liftedBar=null;liftedToken=null;return;}
            // Taking the bar off now would end the theme's picture too and the map would show: wait until the map has the bar
            // again. The bar's window is see-through until then, so it covers nothing.
            if(((View)found[0]).getAlpha()!=1f && android.os.SystemClock.uptimeMillis()<goBackBy){ui.postDelayed(this,HELD_LOOK_MS);return;}
            swapNow();
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitVoice","bar settle failed: "+failure);}
    }};
    private static void putBack(View bar,android.view.WindowManager.LayoutParams lp){
        View lifted=liftedBar;android.os.IBinder token=liftedToken;liftedBar=null;liftedToken=null;
        if(bar!=lifted || token==null){
            Activity a=map.get();
            token=a==null||a.getWindow()==null?null:a.getWindow().getAttributes().token;
        }
        if(token==null)return;
        android.view.WindowManager wm=plainWm(bar);
        keepContent(bar);
        wm.removeViewImmediate(bar);
        lp.token=token;
        try{wm.addView(bar,lp);android.util.Log.i("CustomSplitVoice","theme bar back in the map's windows");}
        catch(RuntimeException failure){
            lp.token=null;
            try{wm.addView(bar,lp);}catch(RuntimeException again){android.util.Log.w("CustomSplitVoice","theme bar lost: "+again);}
            android.util.Log.w("CustomSplitVoice","theme bar stays above apps: "+failure);
        }
    }
    /** The re-attached bar dims itself because the map has no focus under voice; voice is not a modal. */
    static void undim(final View bar){
        final Runnable clear=new Runnable(){public void run(){if(voice)clearDim(bar);}};
        ui.post(clear);ui.postDelayed(clear,150);ui.postDelayed(clear,600);
    }
    static int clearDim(View v){
        int n=0;
        if(v==null)return 0;
        for(Class<?> c=v.getClass();c!=null && c!=View.class;c=c.getSuperclass()){
            if(!c.getName().startsWith(BAR_PREFIX))continue;
            try{java.lang.reflect.Field f=c.getDeclaredField("modalDimmed");f.setAccessible(true);
                if(f.getBoolean(v)){f.setBoolean(v,false);v.invalidate();}n++;}
            catch(NoSuchFieldException | IllegalAccessException | RuntimeException ignored){}
            break;
        }
        if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)n+=clearDim(g.getChildAt(i));}
        return n;
    }
    private static boolean enabled(){try{return mod!=null&&mod.enabled();}catch(RuntimeException | LinkageError e){return false;}}

    /** Voice over: tell each held bar the map's real focus. */
    private static void releaseAll(){
        Activity a=map.get();final boolean focused=a==null||a.hasWindowFocus();
        Gate[] all;synchronized(gates){all=gates.values().toArray(new Gate[0]);}
        for(Gate g:all)g.deliver(focused);
    }

    private static void showShade(){

        if(true)return;
        Activity a=map.get();
        if(a==null||a.isFinishing()||a.getWindow()==null)return;
        View decor=a.getWindow().getDecorView();
        if(!(decor instanceof ViewGroup))return;
        if(shade!=null&&shade.getParent()==decor){shade.setVisibility(View.VISIBLE);return;}
        hideShade();
        View v=new View(a);
        GradientDrawable d=new GradientDrawable();d.setColor(0x99000000);d.setCornerRadius(18);v.setBackground(d);
        v.setClickable(false);v.setFocusable(false);
        FrameLayout.LayoutParams lp=new FrameLayout.LayoutParams(SEARCH_RIGHT-SEARCH_LEFT,SEARCH_BOTTOM-SEARCH_TOP);
        lp.leftMargin=SEARCH_LEFT;lp.topMargin=SEARCH_TOP;lp.gravity=android.view.Gravity.TOP|android.view.Gravity.LEFT;
        try{((ViewGroup)decor).addView(v,lp);shade=v;}catch(RuntimeException ignored){}
    }
    private static void hideShade(){
        View v=shade;shade=null;
        if(v!=null&&v.getParent() instanceof ViewGroup)try{((ViewGroup)v.getParent()).removeView(v);}catch(RuntimeException ignored){}
    }

    static final class Gate implements ViewTreeObserver.OnWindowFocusChangeListener{
        final ViewTreeObserver.OnWindowFocusChangeListener original;
        Gate(ViewTreeObserver.OnWindowFocusChangeListener original){this.original=original;}
        @Override public void onWindowFocusChanged(final boolean focused){
            if(focused){deliver(true);hideShade();return;}
            if(voice)return;
            // The voice window can take focus before VR_START reaches this process: decide a moment later.
            ui.postDelayed(new Runnable(){public void run(){
                Activity a=map.get();
                if(!voice&&(a==null||!a.hasWindowFocus()))deliver(false);
            }},450);
        }
        void deliver(boolean focused){try{original.onWindowFocusChanged(focused);}catch(RuntimeException ignored){}}
    }
}
