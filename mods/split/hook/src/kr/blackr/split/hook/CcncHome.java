/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.app.Application;
import android.database.ContentObserver;
import android.graphics.Rect;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.os.SystemClock;
import android.util.Log;
import android.view.TextureView;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.FrameLayout;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import java.io.File;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * 테마 설정 > 화면 > 홈 화면 스타일: the first page of the stock home app in the look of ccNC. The stock's page stays as it is under
 * ours: its other widgets are only hidden, its live map only gets another place, so that taking ours away gives the stock's page
 * back at once. Swiping, the home key and the way to the map stay the stock's own; over the stock's pages of icons lie our pages
 * of tiles (CcncHomeTiles), unless the settings say the stock's icons. Whatever goes wrong: the whole
 * stock page, for the rest of this life of the home app; CcncHomeGuard is for a home app that dies of it.
 */
final class CcncHome implements Application.ActivityLifecycleCallbacks,CcncHomePage.Host,CcncHomeTiles.Host,ViewTreeObserver.OnPreDrawListener {
    static final String PACKAGE="com.android.launcher3",SCREEN="com.android.launcher3.view.Launcher",TAG="CcncHome";
    /** Asks the settings app; heard when the answer has changed (app HomeLook). */
    static final String METHOD="home_look";
    static final Uri LOOK=Uri.withAppendedPath(ConfigLink.CONFIG,"home-look");
    /** In the home app's own data: the last answer (the first page comes up before the settings app does), and the guard's word. */
    static final String LAST="new-gen-theme-home-look",GUARD="new-gen-theme-home-try";
    private static CcncHome only;
    private final ModContext mod;private final Application app;
    private final Handler ui=new Handler(Looper.getMainLooper()),worker;
    private final ConfigLink link;private final CcncHomeGuard guard;private final File last;
    private boolean wanted,failed;private long answered;
    /** The later pages: tiles wanted, and what decides which (HomeTiles.tiles). */
    private boolean tiled,quick,nPage,mediaHome,tilesFailed;private CcncHomeTiles tiles;private ViewGroup pages;
    private Activity activity;private boolean resumed;
    private CcncHomePage page;private ViewGroup room,widget,cells;private TextureView map;private View wait,picture,dots;
    private ViewGroup.LayoutParams mapPlace;private boolean dotsOff;
    /** The navigation says its engine looks straight down at the home map (CcncHomePage.flat); when it stops saying so the map is laid back here again. */
    private static long flatAt;private static CcncHome flatFor;private boolean flatHeard;
    /** The word to the navigation; an empty one: the home look is gone, the stock's map is to be the stock's again, with its own mark of the car. */
    private static void flatAsk(String word){
        try{Class.forName("android.os.SystemProperties").getMethod("set",String.class,String.class).invoke(null,CcncHomePage.FLAT_ASKED,word);}
        catch(Exception | LinkageError e){Log.w(TAG,"the navigation is not asked for a map seen from above",e);}
    }
    private void flat(boolean yes){
        if(CcncHomePage.flat==yes||map==null||page==null)return;
        CcncHomePage.flat=yes;CcncHomePage.lay(map);page.relaid();Log.i(TAG,yes?"home map: the engine looks straight down, shown as it is":"home map: laid back here");
    }
    private final android.content.BroadcastReceiver flatSaid=new android.content.BroadcastReceiver(){@Override public void onReceive(android.content.Context c,android.content.Intent i){
        if(!i.getBooleanExtra("flat",false))return;
        flatAt=SystemClock.elapsedRealtime();flat(true);
    }};
    private final Runnable flatGone=new Runnable(){@Override public void run(){
        if(map==null)return;
        if(SystemClock.elapsedRealtime()-flatAt>CcncHomePage.FLAT_MS)flat(false);
        ui.postDelayed(this,1000);
    }};
    /** The stock's other widgets and what the stock last wanted of each. */
    private final Map<View,Integer> hidden=new IdentityHashMap<View,Integer>();
    private ViewTreeObserver watched;

    static synchronized void install(ModContext mod,LoadedApp app){
        if(only!=null||app==null||!PACKAGE.equals(app.packageName)||!(app.context instanceof Application))return;
        try{only=new CcncHome(mod,(Application)app.context);}
        catch(RuntimeException | LinkageError e){mod.log("home look off: "+e);}
    }
    private CcncHome(ModContext mod,Application app){
        this.mod=mod;this.app=app;
        HandlerThread thread=new HandlerThread("ccnc-home",Process.THREAD_PRIORITY_BACKGROUND);thread.start();worker=new Handler(thread.getLooper());
        link=new ConfigLink(app);
        File data=app.getFilesDir();last=new File(data,LAST);
        guard=new CcncHomeGuard(new File(data,GUARD),CcncHomeGuard.thisBoot());
        orderFile=new File(data,"ccnc-home-order");tileOrder=word(orderFile,HomeOrder.LONGEST+8);
        wanted=last.exists();read(word(last));
        if(!guard.allowed())mod.log("home look: "+guard.deaths()+" quick ends of the home app, the stock's own until the next start of the car");
        app.registerActivityLifecycleCallbacks(this);homeKey(mod);
        app.getContentResolver().registerContentObserver(LOOK,false,new ContentObserver(worker){@Override public void onChange(boolean self){question.run();}});
        worker.postDelayed(question,wanted?4000:1500);
    }
    /** On the worker. No answer (the settings app is being put in, or is not up yet): the last one stays, asked again later. */
    private final Runnable question=new Runnable(){@Override public void run(){
        worker.removeCallbacks(this);
        try{
            Bundle b=link.call(METHOD,null);
            if(b==null||!b.containsKey("look")){worker.postDelayed(this,15000);return;}
            final boolean yes="ccnc".equals(b.getString("look"));
            // an older settings app says nothing of the later pages: the stock's icons then
            final String order=b.getString("order","");
            if(!order.equals(word(orderFile,HomeOrder.LONGEST+8)))write(orderFile,order);
            final String word=(b.getBoolean("tiles",false)?"t":"")+(b.getBoolean("quick",false)?"q":"")+(b.getBoolean("n",false)?"n":"")+(b.getBoolean("media_home",false)?"m":"");
            answered=SystemClock.elapsedRealtime();
            if(!yes)last.delete();
            else if(!last.exists()||!word.equals(word(last))){java.io.FileOutputStream o=new java.io.FileOutputStream(last);try{o.write(word.getBytes("UTF-8"));}finally{o.close();}}
            ui.post(new Runnable(){@Override public void run(){
                read(word);tileOrder=order;if(tiles!=null){tiles.order(order);tiles.set(tiled&&!tilesFailed,quick,nPage,mediaHome);if(tiles.pages()==0)narrow();else whole();}
                if(yes!=wanted){wanted=yes;Log.i(TAG,"look "+(yes?"ccNC":"stock"));tick.run();}
            }});
        }catch(Exception e){worker.postDelayed(this,15000);}
    }};

    private static void write(File f,String s){
        try{java.io.FileOutputStream o=new java.io.FileOutputStream(f);try{o.write(s.getBytes("UTF-8"));}finally{o.close();}}catch(java.io.IOException e){Log.w(TAG,"order not kept here",e);}
    }

    private File orderFile;private String tileOrder="";
    @Override public void tilesOrdered(final String order){
        tileOrder=order;
        worker.post(new Runnable(){@Override public void run(){
            write(orderFile,order);
            try{Bundle b=new Bundle();b.putString("order",order);link.call("home_order",b);}catch(Exception e){Log.w(TAG,"order not told",e);}
        }});
    }
    private static String word(File f){return word(f,16);}
    private static String word(File f,int most){
        try{java.io.FileInputStream in=new java.io.FileInputStream(f);try{byte[] b=new byte[most];int n=in.read(b);return n<=0?"":new String(b,0,n,"UTF-8");}finally{in.close();}}
        catch(java.io.IOException e){return "";}
    }
    private void read(String word){tiled=word.indexOf('t')>=0;quick=word.indexOf('q')>=0;nPage=word.indexOf('n')>=0;mediaHome=word.indexOf('m')>=0;}

    // ---- the home screen comes and goes ----
    @Override public void onActivityCreated(Activity a,Bundle b){if(SCREEN.equals(a.getClass().getName()))activity=a;}
    @Override public void onActivityStarted(Activity a){}
    @Override public void onActivityResumed(Activity a){
        if(!SCREEN.equals(a.getClass().getName()))return;
        if(activity!=a){if(page!=null)undress();activity=a;}
        resumed=true;away=false;ui.removeCallbacks(tick);tick.run();whole();
    }
    /** The home was not on the screen at all (another program covered it). */
    private boolean away;
    /** The home key starts the home anew where it stands; coming back from a program does not: then the page one had is there again. */
    private void homeKey(ModContext mod){
        try{
            hmgapi.hook.Bridge.hookMethod(android.app.Instrumentation.class.getDeclaredMethod("callActivityOnNewIntent",Activity.class,android.content.Intent.class),new hmgapi.hook.MethodHook(){
                @Override protected void afterHookedMethod(Param p){
                    try{
                        if(p.args==null||p.args[0]!=activity||activity==null||tiles==null)return;
                        android.content.Intent i=(android.content.Intent)p.args[1];
                        if(i==null||!android.content.Intent.ACTION_MAIN.equals(i.getAction())||!i.hasCategory(android.content.Intent.CATEGORY_HOME))return;
                        Log.i(TAG,"home key: first page"+(away?"":" (glides)"));tiles.home(away);
                    }catch(Throwable t){Log.w(TAG,"home key",t);}
                }
            });
        }catch(Exception | LinkageError e){mod.log("home key not heard: "+e);}
        // The back key on a later page: the first one, as the stock does it with its own pages.
        try{
            hmgapi.hook.Bridge.hookMethod(Class.forName(SCREEN,false,app.getClassLoader()).getMethod("onBackPressed"),new hmgapi.hook.MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{if(p.thisObject==activity&&tiles!=null&&tiles.later()){p.setResult(null);tiles.home(false);}}catch(Throwable t){Log.w(TAG,"back key",t);}
                }
            });
        }catch(Exception | LinkageError e){mod.log("back key not heard: "+e);}
    }
    @Override public void onActivityPaused(Activity a){if(a==activity){resumed=false;ui.removeCallbacks(tick);if(page!=null)page.show(false);}}
    @Override public void onActivityStopped(Activity a){if(a==activity)away=true;}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
    @Override public void onActivityDestroyed(Activity a){if(a==activity){undress();activity=null;resumed=false;ui.removeCallbacks(tick);}}
    private final Runnable tick=new Runnable(){@Override public void run(){
        ui.removeCallbacks(this);
        apply();
        if(!resumed||page==null&&!wanted())return;
        ui.postDelayed(this,page==null&&soon-->0?60:1000);   // the stock's page is made a moment after the start
    }};
    private int soon=50;
    private boolean wanted(){return wanted&&!failed&&guard.allowed()&&mod.enabled();}
    private void apply(){
        if(activity==null)return;
        try{
            if(!wanted()){if(wanted)why("failed "+failed+", quick ends "+guard.deaths()+", mod "+mod.enabled());undress();return;}
            View m=find("navi_texture");
            if(page!=null&&(m!=map||widget.getParent()!=cells||page.getParent()!=room))undress();   // the stock has made its first page anew
            if(page==null&&!dress(m))return;
            if(page.getWidth()>0&&!whole(page)&&++small>3){failed(new IllegalStateException("only "+page.getWidth()+"x"+page.getHeight()));return;}
            boolean seen=resumed&&(onScreen()||tiles!=null&&tiles.shown());   // the top line of the pages of tiles is this page's
            page.show(seen);
            if(seen)page.tick();
            if(resumed&&tiles!=null){tiles.tick();count();full();}
        }catch(Throwable t){failed(t);}
    }
    private View find(String id){int n=app.getResources().getIdentifier(id,"id",PACKAGE);return n==0?null:activity.findViewById(n);}
    private boolean onScreen(){Rect r=new Rect();return page!=null&&page.getGlobalVisibleRect(r)&&r.width()>0;}

    // ---- on and off ----

    private void why(String s){if(!s.equals(said)){said=s;Log.i(TAG,"not on: "+s);}}
    private String said;
    /** False: this is not the page we know (another kind of home, or not made yet); then nothing is touched. */
    private boolean dress(View m){
        View space=find("workspace");
        if(!(m instanceof TextureView)||!(space instanceof ViewGroup)||((ViewGroup)space).getChildCount()==0){why("map "+m+", pages "+space);return false;}
        View first=((ViewGroup)space).getChildAt(0),w=m;
        while(w!=null&&w.getParent()!=first)w=w.getParent() instanceof View?(View)w.getParent():null;
        ViewGroup in=m.getParent() instanceof FrameLayout?(ViewGroup)m.getParent():null;
        if(!(w instanceof ViewGroup)||in==null||!(first instanceof ViewGroup)){why("map part "+w+", its frame "+m.getParent()+", page "+first);return false;}
        if(!size(first,w,in))return false;
        if(!guard.begin()){failed=true;mod.log("home look off: nothing can be written down");return false;}
        CcncHomePage made=new CcncHomePage(activity,(TextureView)m,ui,worker,this);
        map=(TextureView)m;room=in;widget=(ViewGroup)w;cells=(ViewGroup)first;wait=find("default_frame");picture=find("wallpaper_image");dots=find("page_mark");
        page=made;mapPlace=map.getLayoutParams();
        made.ownMark=CcncHomePage.upright();
        flatFor=this;flatAsk(made.ownMark?CcncHomePage.FLAT_WORD:"");
        if(CcncHomePage.flat&&SystemClock.elapsedRealtime()-flatAt>CcncHomePage.FLAT_MS)CcncHomePage.flat=false;
        CcncHomePage.lay(map);
        try{activity.registerReceiver(flatSaid,new android.content.IntentFilter(CcncHomePage.FLAT));flatHeard=true;}catch(RuntimeException e){Log.w(TAG,"the navigation's word on the home map is not heard",e);}
        ui.removeCallbacks(flatGone);ui.postDelayed(flatGone,CcncHomePage.FLAT_MS);
        if(wait!=null)wait.setAlpha(0);if(picture!=null)picture.setAlpha(0);
        room.addView(page,new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,FrameLayout.LayoutParams.MATCH_PARENT));
        View root=activity.getWindow().getDecorView();
        if(root instanceof ViewGroup){rim=page.rim();((ViewGroup)root).addView(rim,new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));}
        if(root instanceof ViewGroup&&!tilesFailed)try{
            pages=(ViewGroup)space;tiles=new CcncHomeTiles(activity,page,pages,this);
            ((ViewGroup)root).addView(tiles,new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
            tiles.order(tileOrder);tiles.set(tiled,quick,nPage,mediaHome);count();
        }catch(RuntimeException | LinkageError e){tilesFailed(e);}
        others();
        watched=widget.getViewTreeObserver();watched.addOnPreDrawListener(this);
        Log.i(TAG,"on");
        ui.removeCallbacks(alive);ui.postDelayed(alive,CcncHomeGuard.ALIVE_MS);
        return true;
    }
    /** The screen we have drawn for; not laid out yet: the page of the home will be as large as it. (The map's own frame is smaller, until our page is in it.) */
    private boolean size(View first,View widget,View in){
        android.util.DisplayMetrics d=activity.getResources().getDisplayMetrics();
        boolean fits=d.widthPixels==WIDTH&&(first.getWidth()==0||whole(first));
        if(!sized){sized=true;String s="home look: screen "+d.widthPixels+"x"+d.heightPixels+", page "+first.getWidth()+"x"+first.getHeight()+", map part "+widget.getWidth()+"x"+widget.getHeight()+", its frame "+in.getWidth()+"x"+in.getHeight();Log.i(TAG,s);if(!fits)mod.log(s);}
        return fits;
    }
    private static final int WIDTH=1920,HEIGHT=720;
    /** The stock's cells end a pixel before the screen does. */
    private static boolean whole(View v){return v.getWidth()>=WIDTH-8&&v.getWidth()<=WIDTH&&v.getHeight()>=HEIGHT-8&&v.getHeight()<=HEIGHT;}
    private boolean sized;private int small;
    private final Runnable alive=new Runnable(){@Override public void run(){worker.post(new Runnable(){@Override public void run(){guard.alive();}});}};
    /** The stock shows one of its widgets again (a new song, the weather): noted for later, and hidden before anything is drawn. */
    private void others(){
        for(int i=0;i<cells.getChildCount();i++){
            View v=cells.getChildAt(i);if(v==widget)continue;
            int now=v.getVisibility();
            if(!hidden.containsKey(v)||now!=View.INVISIBLE)hidden.put(v,now);
            if(now==View.VISIBLE)v.setVisibility(View.INVISIBLE);
        }
    }
    @Override public boolean onPreDraw(){
        if(page!=null)try{
            others();
            // The stock's own page dots are for the other pages: the first one has ours.
            if(tiles!=null&&tiles.sync())whole();
            boolean off=tiles!=null&&tiles.pages()>0||cells.getGlobalVisibleRect(seen)&&seen.left==0&&seen.width()>=1900;
            if(off!=dotsOff){dotsOff=off;if(dots!=null)dots.setAlpha(off?0:1);if(rim!=null)rim.setAlpha(off?1:0);}
        }catch(final Throwable t){ui.post(new Runnable(){@Override public void run(){failed(t);}});}
        return true;
    }
    private final Rect seen=new Rect();
    private View rim;
    private void undress(){
        if(page==null)return;
        CcncHomePage was=page;page=null;
        try{ViewTreeObserver o=watched!=null&&watched.isAlive()?watched:widget.getViewTreeObserver();o.removeOnPreDrawListener(this);}catch(RuntimeException ignored){}
        watched=null;
        try{was.end();}catch(RuntimeException ignored){}
        try{if(rim!=null)((ViewGroup)rim.getParent()).removeView(rim);}catch(RuntimeException ignored){}
        rim=null;
        try{if(tiles!=null)((ViewGroup)tiles.getParent()).removeView(tiles);}catch(RuntimeException ignored){}
        was.third=null;tiles=null;narrow();pages=null;
        try{room.removeView(was);}catch(RuntimeException ignored){}
        if(flatFor==this){flatFor=null;flatAsk("");}   // not when the next home screen has asked already
        ui.removeCallbacks(flatGone);if(flatHeard){flatHeard=false;try{activity.unregisterReceiver(flatSaid);}catch(RuntimeException ignored){}}
        try{map.setLayerType(View.LAYER_TYPE_HARDWARE,null);map.setTranslationX(0);map.setRotationX(0);map.setScaleX(1);map.setScaleY(1);map.setLayoutParams(mapPlace);}catch(RuntimeException ignored){}
        if(wait!=null)wait.setAlpha(1);if(picture!=null)picture.setAlpha(1);if(dots!=null)dots.setAlpha(1);dotsOff=false;
        for(Map.Entry<View,Integer> e:hidden.entrySet())e.getKey().setVisibility(e.getValue());
        hidden.clear();room=widget=cells=null;map=null;wait=picture=dots=null;mapPlace=null;
        Log.i(TAG,"off");
    }
    // ---- the whole screen for the pages of tiles, too ----
    /**
     * The stock gives the first page the whole screen and, half a second after a swipe, puts the status bar over its pages of
     * icons. Over the pages of tiles there is none, as on the real ccNC: for a while after every swipe and every return, the
     * window is asked back before each picture is laid out (so the bar never comes up), with the stock's own three calls.
     */
    private void whole(){
        if(tiles==null||tiles.pages()==0||!resumed)return;
        until=SystemClock.uptimeMillis()+1500;
        if(!framing){framing=true;android.view.Choreographer.getInstance().postFrameCallback(frame);}
    }
    private long until;private boolean framing,widened;
    private final android.view.Choreographer.FrameCallback frame=new android.view.Choreographer.FrameCallback(){@Override public void doFrame(long at){
        framing=false;
        if(full()&&SystemClock.uptimeMillis()<until){framing=true;android.view.Choreographer.getInstance().postFrameCallback(this);}
    }};
    private boolean full(){
        try{
            if(activity==null||tiles==null||tiles.pages()==0||!resumed)return false;
            android.view.Window w=activity.getWindow();int flags=w.getAttributes().flags;
            if((flags&android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN)==0||(flags&android.view.WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN)!=0){
                w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN);
                w.clearFlags(android.view.WindowManager.LayoutParams.FLAG_FORCE_NOT_FULLSCREEN);
                w.setFlags(android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN,android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);
                widened=true;
            }
            return true;
        }catch(Throwable t){tilesFailed(t);return false;}
    }
    /** The pages of tiles are gone: the stock decides again, by its own way, whether the page it stands on has the status bar. */
    private void narrow(){
        if(!widened)return;
        widened=false;
        try{
            if(activity==null||pages==null)return;
            activity.getClass().getMethod("setFullscreen",boolean.class).invoke(activity,pages.getScrollX()<WIDTH/2);
        }catch(Exception | LinkageError e){Log.w(TAG,"status bar "+e);}
    }
    /** The page marks of the first page: ours and the pages of tiles, or the stock's pages. */
    private void count(){if(page!=null)page.pages(tiles!=null&&tiles.pages()>0?tiles.pages():pages!=null?pages.getChildCount():3);}
    /** Only the pages of tiles go: the stock's icons again, the first page stays. */
    @Override public void tilesFailed(Throwable why){
        if(tilesFailed)return;
        tilesFailed=true;mod.log("home tiles off: "+why);Log.w(TAG,"tiles off",why);
        try{if(tiles!=null)((ViewGroup)tiles.getParent()).removeView(tiles);}catch(RuntimeException ignored){}
        tiles=null;if(page!=null){page.third=null;page.mapTo(0);page.invalidate();}narrow();count();
    }
    @Override public void failed(Throwable why){
        if(failed)return;
        failed=true;mod.log("home look off: "+why);Log.w(TAG,"off",why);
        try{undress();}catch(RuntimeException e){Log.w(TAG,"undress",e);}
    }
}
