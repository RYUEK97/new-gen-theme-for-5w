/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.app.Application;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.util.Calendar;
import java.util.List;
import kr.blackr.split.core.MediaHomeSide;
import kr.blackr.split.core.NaviLook;

/**
 * 테마 설정 > 화면 > MEDIA 길게 누르기: the media home in the look of ccNC, in the stock's own media window (MEDIA pressed long).
 * The stock's activity goes on living below it with all it does: when it opens and closes, which sources there are and in which
 * order, what can be started, the notices, the start itself. Nothing of it is hooked. Its page is only made invisible, its window as
 * large as the screen, and our one view laid over it; a press on a tile is a press on the stock's cell. Whatever goes wrong: all of
 * that back, at the same moment, and the stock's window for the rest of this life of the program; CcncHomeGuard is for one that dies of it.
 */
final class MediaHome implements Application.ActivityLifecycleCallbacks {
    static final String PACKAGE=MediaHomeSide.GATE,SCREEN=PACKAGE+".MediaGateActivity",TAG="MediaHome";
    /** Asks the settings app; heard when the answer has changed (app MediaGateLook). */
    static final String METHOD="media_gate_look";
    static final Uri LOOK=Uri.withAppendedPath(ConfigLink.CONFIG,"media-gate-look");
    /** In this program's own data: that the look was wanted last time and what the tiles were (their pictures are begun before the stock's page is there), and the guard's word. */
    static final String LAST="new-gen-theme-media-home",GUARD="new-gen-theme-media-home-try";
    private static final String CHANGED="com.hkmc.intent.action.MODE_CHANGED";
    /** The stock fills its cells before its window is drawn for the first time. */
    static final long EMPTY_MS=2000;
    private static final int WIDTH=MediaHomePlaces.FULL,HEIGHT=720;
    private static MediaHome only;private static Typeface regular,strong;

    private final ModContext mod;private final Application app;private final Handler ui=new Handler(Looper.getMainLooper());private Handler worker;
    private final File last,tried;private final String boot;private volatile CcncHomeGuard guard;
    private boolean wanted,failed;private Object modes;
    private Activity activity;private boolean resumed,said;private Cover cover;private MediaHomePictures early;

    static synchronized void install(ModContext mod,LoadedApp app){
        if(only!=null||app==null||!PACKAGE.equals(app.packageName)||!(app.context instanceof Application))return;
        try{only=new MediaHome(mod,(Application)app.context,CcncHomeGuard.thisBoot());}
        catch(RuntimeException | LinkageError e){mod.log("media home off: "+e);}
    }
    /** This program is also started for bluetooth and USB, without a window: then only this much is done. */
    MediaHome(ModContext mod,Application app,String boot){
        this.mod=mod;this.app=app;this.boot=boot;
        File data=app.getFilesDir();last=new File(data,LAST);tried=new File(data,GUARD);
        app.registerActivityLifecycleCallbacks(this);
    }
    private static boolean screen(Activity a){return a!=null&&SCREEN.equals(a.getClass().getName());}
    private boolean wanted(){return wanted&&!failed&&guard!=null&&guard.allowed()&&mod.enabled();}

    // ---- the setting ----
    private void begin(){
        if(worker!=null)return;
        HandlerThread thread=new HandlerThread("media-home",Process.THREAD_PRIORITY_DEFAULT);thread.start();worker=new Handler(thread.getLooper());
        wanted=last.exists();guard=new CcncHomeGuard(tried,boot);
        if(!guard.allowed())mod.log("media home: "+guard.deaths()+" quick ends of the media window, the stock's own until the next start of the car");
        app.getContentResolver().registerContentObserver(LOOK,false,new ContentObserver(worker){@Override public void onChange(boolean self){question.run();}});
    }
    /** On the worker, at every opening. No answer (the settings app is being put in, or is not up yet): the last one stays. */
    private final Runnable question=new Runnable(){@Override public void run(){
        ConfigLink link=new ConfigLink(app);
        try{
            Bundle b=link.call(METHOD,null);
            if(b==null||!b.containsKey("look"))return;
            final boolean yes="ccnc".equals(b.getString("look"));
            if(yes!=last.exists()){if(yes)new FileOutputStream(last).close();else last.delete();}
            ui.post(new Runnable(){@Override public void run(){if(yes!=wanted){wanted=yes;Log.i(TAG,"look "+(yes?"ccNC":"stock"));apply();}}});
        }catch(Exception e){Log.i(TAG,"no answer: "+e);}
        finally{link.close();}
    }};

    // ---- the stock's window comes and goes ----
    @Override public void onActivityCreated(Activity a,Bundle b){
        if(!screen(a))return;
        try{
            begin();activity=a;worker.post(question);
            if(!wanted())return;
            worker.post(new Runnable(){@Override public void run(){tries();}});
            tell(true);
            early=pictures(a);remembered(early);
        }catch(Throwable t){failed(t);}
    }
    @Override public void onActivityStarted(Activity a){}
    /** Inside the stock's onResume, before it builds its page and before its window is put on the screen. */
    @Override public void onActivityResumed(Activity a){
        if(!screen(a)||worker==null)return;
        if(cover!=null&&cover.activity!=a)cover.off(null);
        activity=a;resumed=true;apply();
        if(cover!=null)cover.show(true);
    }
    @Override public void onActivityPaused(Activity a){
        if(a!=activity)return;
        resumed=false;if(cover!=null)cover.show(false);
        tell(false);lived();
    }
    @Override public void onActivityStopped(Activity a){}
    @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
    @Override public void onActivityDestroyed(Activity a){
        if(cover!=null&&cover.activity==a)cover.off(null);
        if(a!=activity)return;
        activity=null;resumed=false;if(early!=null){early.close();early=null;}
        tell(false);lived();   // one that ends before it was on the screen is never paused
    }
    private void apply(){
        try{
            if(!wanted()){if(cover!=null)cover.off("the setting");tell(false);return;}
            if(cover!=null||activity==null||!resumed)return;
            if(activity.isFinishing()){tell(false);return;}
            if(!tries()){failed(new IllegalStateException("nothing can be written down"));return;}
            tell(true);
            Cover next=new Cover(activity);
            if(next.on())cover=next;else{failed=true;tell(false);}
        }catch(Throwable t){failed(t);}
    }
    void failed(Throwable why){
        if(failed)return;
        failed=true;mod.log("media home off: "+why);Log.w(TAG,"off",why);
        if(cover!=null)cover.off("a failure");
        tell(false);
    }
    /** Written down before the stock's window is touched, and taken away when it has closed: what stays was an end in between. */
    private synchronized boolean tries(){return guard.begin();}
    private void lived(){
        if(worker!=null)worker.post(new Runnable(){@Override public void run(){synchronized(MediaHome.this){guard.alive();guard=new CcncHomeGuard(tried,boot);}}});
    }
    /** To the split process: this window does not count as leaving the map as long as our page is on it. */
    private void tell(boolean up){
        if(!up&&!said)return;
        said=up;
        try{app.sendBroadcast(new Intent(MediaHomeSide.UP).setPackage(MediaHomeSide.SPLIT).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY|Intent.FLAG_RECEIVER_FOREGROUND).putExtra("up",up));}
        catch(RuntimeException e){Log.w(TAG,"split not told: "+e);}
    }

    // ---- pictures ----
    private static Typeface face(String file,Typeface other){try{return Typeface.createFromFile("/system/fonts/"+file);}catch(RuntimeException missing){return other;}}
    private MediaHomePictures pictures(final Activity a){
        if(regular==null){regular=kr.blackr.split.core.Fonts.regular(face("Mobis-Regular.ttf",Typeface.DEFAULT));strong=kr.blackr.split.core.Fonts.semibold(face("Mobis-Bold.ttf",Typeface.DEFAULT_BOLD));}
        return new MediaHomePictures(ui,worker,new MediaHomePictures.Icons(){@Override public Bitmap icon(int number){return stock(a,number);}},
                new Runnable(){@Override public void run(){if(cover!=null)cover.page.invalidate();}});
    }
    /** The stock's own icon, as large as we show it. */
    private static Bitmap stock(Context c,int number){
        Drawable d=c.getResources().getDrawable(number);if(d==null)return null;
        Bitmap b=Bitmap.createBitmap(110,110,Bitmap.Config.ARGB_8888);d.setBounds(0,0,110,110);d.draw(new Canvas(b));return b;
    }
    /** What the tiles were when the window was open last. */
    private void remembered(MediaHomePictures to){
        BufferedReader in=null;
        try{
            in=new BufferedReader(new FileReader(last));String line=in.readLine();
            if(line!=null)for(String s:line.split(",")){String[] n=s.split(" ");if(n.length==3)to.want(Integer.parseInt(n[0]),"1".equals(n[1]),Integer.parseInt(n[2]));}
        }catch(Exception ignored){}
        finally{if(in!=null)try{in.close();}catch(Exception ignored){}}
    }
    private String kept;
    private void remember(List<MediaHomeGrid.Entry> all){
        StringBuilder s=new StringBuilder();
        for(MediaHomeGrid.Entry e:all)s.append(s.length()>0?",":"").append(e.mode).append(e.on?" 1 ":" 0 ").append(e.icon);
        final String line=s.toString();if(line.equals(kept))return;
        kept=line;
        worker.post(new Runnable(){@Override public void run(){
            if(!last.exists())return;   // the setting has just been taken back
            try{FileOutputStream out=new FileOutputStream(last);out.write(line.getBytes("US-ASCII"));out.close();}catch(Exception ignored){}
        }});
    }

    /** Our page over one window of the stock's, and everything that has to be undone for it. */
    private final class Cover implements MediaHomePage.Host,ViewTreeObserver.OnPreDrawListener,CcncHomeMedia.Seen {
        final Activity activity;MediaHomePage page;
        private final MediaHomePictures pictures;private CcncHomeMedia media;private MediaHomeGrid grid;
        private Window window;private ViewGroup decor;private View content;
        private int contentWas,widthWas,heightWas,gravityWas,yWas,flagsWas;private float dimWas;private Drawable groundWas;private boolean changed;
        private boolean gone,shown,seen,told;private int wrong,strip,left,margin,mode=-1;private int[] stack=new int[0];private final int[] at=new int[2];
        private final Runnable empty=new Runnable(){@Override public void run(){if(!gone&&!seen)failed(new IllegalStateException("no sources in the stock's window"));}};
        private final BroadcastReceiver news=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
            if(gone||i==null)return;
            try{
                if(MediaHomeSide.SIDE.equals(i.getAction())){told=true;strip=i.getIntExtra("strip",0);left=i.getIntExtra("left",WIDTH);margin=i.getIntExtra("margin",0)==NaviLook.STRIP?NaviLook.STRIP:0;room();}
                else if(CHANGED.equals(i.getAction()))worker.post(modes);
                else clock();
            }catch(RuntimeException e){failed(e);}
        }};
        Cover(Activity a){activity=a;pictures=early!=null?early:pictures(a);early=null;}

        /** False, with nothing touched, when this is not the window we know. */
        boolean on(){
            int cells=id("main_gridview"),text=id("grid_item_text");Point size=new Point();activity.getWindowManager().getDefaultDisplay().getRealSize(size);
            if(cells==0||text==0||size.x!=WIDTH||size.y!=HEIGHT){mod.log("media home: not on, screen "+size.x+"x"+size.y+", names "+cells+" "+text);pictures.close();return false;}
            grid=new MediaHomeGrid(cells,text);
            window=activity.getWindow();View d=window.getDecorView();content=d.findViewById(android.R.id.content);
            if(!(d instanceof FrameLayout)||content==null||content==d){mod.log("media home: not on, window "+d+", content "+content);pictures.close();return false;}
            decor=(ViewGroup)d;
            page=new MediaHomePage(activity,ui,pictures,regular,strong,this);
            media=new CcncHomeMedia(activity,ui,worker,this);
            try{
                WindowManager.LayoutParams p=window.getAttributes();
                widthWas=p.width;heightWas=p.height;gravityWas=p.gravity;yWas=p.y;flagsWas=p.flags;dimWas=p.dimAmount;groundWas=decor.getBackground();contentWas=content.getVisibility();
                changed=true;
                content.setVisibility(View.INVISIBLE);
                window.setBackgroundDrawable(new ColorDrawable(0xff000000));   // the stock's may have a rim
                // The stock moves its window by x when the split opens; one as wide as the screen stays where it is.
                p.width=WIDTH;p.height=HEIGHT;p.gravity=Gravity.TOP|Gravity.LEFT;p.y=0;p.dimAmount=0;
                p.flags=p.flags&~WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
                window.setAttributes(p);
                room();clock();
                decor.addView(page,new FrameLayout.LayoutParams(WIDTH,HEIGHT));
                decor.getViewTreeObserver().addOnPreDrawListener(this);
                ui.postDelayed(empty,EMPTY_MS);
            }catch(RuntimeException | LinkageError e){off("a failure");throw e;}
            Log.i(TAG,"on");
            return true;
        }
        private int id(String name){return activity.getResources().getIdentifier(name,"id",PACKAGE);}
        /** why: null when the stock's window ends anyway. Each step also when the one before it failed. */
        void off(String why){
            if(gone)return;
            show(false);gone=true;if(cover==this)cover=null;ui.removeCallbacks(empty);
            try{decor.getViewTreeObserver().removeOnPreDrawListener(this);}catch(RuntimeException ignored){}
            try{decor.removeView(page);}catch(RuntimeException ignored){}
            pictures.close();
            if(why==null||!changed)return;
            try{content.setVisibility(contentWas);}catch(RuntimeException ignored){}
            try{window.setBackgroundDrawable(groundWas);}catch(RuntimeException ignored){}
            try{
                WindowManager.LayoutParams p=window.getAttributes();
                int ours=WindowManager.LayoutParams.FLAG_DIM_BEHIND|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN;
                p.width=widthWas;p.height=heightWas;p.gravity=gravityWas;p.y=yWas;p.dimAmount=dimWas;p.flags=p.flags&~ours|flagsWas&ours;
                window.setAttributes(p);
            }catch(RuntimeException ignored){}
            Log.i(TAG,"off: "+why);
        }
        void show(boolean yes){
            if(gone||yes==shown)return;
            shown=yes;
            try{
                if(yes){
                    IntentFilter f=new IntentFilter(MediaHomeSide.SIDE);f.addAction(CHANGED);f.addAction(Intent.ACTION_TIME_TICK);f.addAction(Intent.ACTION_TIME_CHANGED);f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
                    activity.registerReceiver(news,f);tell(true);clock();worker.post(modes);
                }else activity.unregisterReceiver(news);
            }catch(RuntimeException e){Log.w(TAG,"news",e);}
            media.watch(yes);
        }

        // ---- before every drawing ----
        /** The stock's cells may be new, its window moved or dimmed again (after the rear camera). False: nothing is drawn, all is measured anew. */
        @Override public boolean onPreDraw(){
            if(gone)return true;
            try{
                page.getLocationOnScreen(at);
                if(page.getWidth()!=WIDTH||page.getHeight()!=HEIGHT||at[0]!=0||at[1]!=0){
                    if(++wrong>3)throw new IllegalStateException("page "+page.getWidth()+"x"+page.getHeight()+" at "+at[0]+","+at[1]);
                    page.requestLayout();return false;
                }
                wrong=0;
                ViewGroup cells=grid.cells(content);if(cells==null)throw new IllegalStateException("not the stock's window we know");
                if(!MediaHomeGrid.same(cells,page.entries())){
                    List<MediaHomeGrid.Entry> now=grid.read(cells);
                    if(!now.isEmpty()){seen=true;remember(now);}
                    page.entries(now);recent();media(media);
                }
                room();
                WindowManager.LayoutParams p=window.getAttributes();
                if((p.flags&WindowManager.LayoutParams.FLAG_DIM_BEHIND)!=0){p.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND;p.dimAmount=0;window.setAttributes(p);}
                return true;
            }catch(Throwable t){MediaHome.this.failed(t);return false;}   // the stock's page is drawn instead, in this same turn
        }
        /** Before the split process has said it: the stock moves its window by x < 0 while the split is open. */
        private void room(){
            int s=told?strip:0,l=told?left:window.getAttributes().x<0?NaviLook.CARD_LEFT:WIDTH;
            int m=told?margin:0;
            page.room(Math.max(1200,Math.min(WIDTH-s,l))-m,s,m);
        }
        private void clock(){
            boolean all=DateFormat.is24HourFormat(activity);Calendar c=Calendar.getInstance();int h=c.get(Calendar.HOUR_OF_DAY),m=c.get(Calendar.MINUTE);
            page.clock((all?h:h%12==0?12:h%12)+(m<10?":0":":")+m,all?"":h<12?"AM":"PM");
        }

        // ---- what plays ----
        /** On the worker: what sounds now, and what was heard before it. */
        private final Runnable modes=new Runnable(){@Override public void run(){
            int now=-1;int[] before=new int[0];
            try{
                Class<?> c=Class.forName("com.hkmc.mode.ModeManager",false,app.getClassLoader());
                if(MediaHome.this.modes==null)MediaHome.this.modes=c.getConstructor(Context.class).newInstance(app);
                now=(Integer)c.getMethod("getCurrentMode").invoke(MediaHome.this.modes);
                int[] s=(int[])c.getMethod("getModeChangeStack").invoke(MediaHome.this.modes);if(s!=null)before=s;
            }catch(Exception | LinkageError e){Log.w(TAG,"modes "+e);}
            final int m=now;final int[] all=before;
            ui.post(new Runnable(){@Override public void run(){if(gone)return;mode=m;stack=all;try{recent();}catch(RuntimeException e){failed(e);return;}media(media);}});
        }};
        private void recent(){
            List<MediaHomeGrid.Entry> all=page.entries();int n=0;int[] can=new int[all.size()];
            for(MediaHomeGrid.Entry e:all)if(e.on&&e.mode>=0)can[n++]=e.mode;
            page.recent(MediaHomePlaces.recent(stack,java.util.Arrays.copyOf(can,n)));
        }
        @Override public void media(CcncHomeMedia m){
            if(gone||page==null)return;
            try{plays(m);}catch(RuntimeException e){failed(e);}
        }
        private void plays(CcncHomeMedia m){
            MediaHomePage.Playing p=new MediaHomePage.Playing();p.mode=mode;String first=m.first();
            if(m.off()){p.off=!first.isEmpty();}   // no word at all: not read yet
            else{
                String name="";for(MediaHomeGrid.Entry e:page.entries())if(e.mode==mode)name=e.name;
                p.title=m.radio()?(m.name()+" "+first).trim():first.isEmpty()?name:first;p.second=m.then();p.art=m.art;p.part=m.part();
                // Under the tile's name: only what the stock has said already for the bar. Nothing is asked for it.
                p.first=first;p.then=m.then();
            }
            page.playing(p);
        }

        // ---- presses ----
        private boolean here(MediaHomeGrid.Entry e){return !gone&&!activity.isFinishing()&&e.cell.getParent()!=null&&e.cell.getParent()==grid.cells(content);}
        /** The stock's own press: its sound, its checks, its notices, its start. */
        @Override public void open(MediaHomeGrid.Entry e){if(here(e)&&e.cell.hasOnClickListeners()){Log.i(TAG,"open "+e.mode);e.cell.performClick();}}
        @Override public void arrange(MediaHomeGrid.Entry e){if(here(e)){Log.i(TAG,"arrange");e.cell.performLongClick();}}
        @Override public void back(){if(!gone)activity.onBackPressed();}
        /** The stock closes itself when another screen comes to the front. */
        @Override public void home(){if(!gone)activity.startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
        @Override public void failed(Throwable why){MediaHome.this.failed(why);}
    }
}
