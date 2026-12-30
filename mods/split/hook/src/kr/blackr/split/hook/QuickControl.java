/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.List;
import kr.blackr.split.core.QuickGate;







final class QuickControl {
    interface Port{
        /** Why it must not be there now (camera, reverse, call, voice, phone projection …), or null. */
        String blocked();
        boolean call();
        boolean light();
        /** What lies under the top edge is light now: the day map. The status band of the ccNC style is dark by day too, as are the ccNC screens. */
        boolean lightTop();
        /** The stock's own handle of the split, null on screens without one. */
        View handle();
        boolean splitOpen();
        void pressHandle();
    }
    private static final String TAG="CcncQuick";
    /** TYPE_VOLUME_OVERLAY: over the NEMESIS drawer (2003), under the camera (2035). The sheet has to cover the split's own windows (2026). */
    private static final int STRIP=2020,OVER_CARD=2026,SHEET=2026;
    private static final int LOOK_MS=100,WATCH_MS=700;

    private final Context context;private final Handler ui;private final Port port;
    private final WindowManager windows;private final SharedPreferences kept;private final StartGuard starts;
    private HandlerThread thread;private Handler worker;private QuickCar car;
    private Strip strip,over;private QuickPanel panel;private boolean broken,agreed,consent;private long agreedAt;private static final long GREETING_MS=3200;
    private QuickCar.State state=new QuickCar.State();
    private String why="",front="";

    QuickControl(Context context,Handler ui,Port port){
        this.context=context;this.ui=ui;this.port=port;
        windows=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        kept=context.getSharedPreferences("quick-control",Context.MODE_PRIVATE);starts=new StartGuard(kept,ui,TAG);
    }

    // --- on and off, UI thread; called with every look of the split (a quarter second)
    void look(){
        if(broken)return;
        try{
            if(thread==null){
                if(!starts.begin()){broken=true;return;}
                thread=new HandlerThread("quick-control",Process.THREAD_PRIORITY_DISPLAY);thread.start();worker=new Handler(thread.getLooper());
                car=new QuickCar(context,thread.getLooper());
                strip=new Strip(QuickGate.LEFT,QuickGate.RIGHT,STRIP);over=new Strip(QuickGate.CARD,QuickGate.RIGHT,OVER_CARD);
            }
            String now=port.blocked();
            if(now==null && cameraSaid!=0 && SystemClock.uptimeMillis()-cameraSaid<CAMERA_MS)now="camera";   // until the split knows it, too
            if(now==null && !agreed){
                if(!"true".equals(property("sys.boot.confirm_screen"))){consent=true;now="start";}   // the consent of this start is not given yet
                else if(consent){consent=false;agreedAt=SystemClock.uptimeMillis();}
                // New windows would make the greeting after it stumble.
                if(now==null && !(agreed=agreedAt==0 || SystemClock.uptimeMillis()-agreedAt>=GREETING_MS))now="start";
            }
            if(!same(now,why)){why=now;android.util.Log.i(TAG,now==null?"may come":"away: "+now);}
            strip.show(now==null);over.show(now==null && port.splitOpen());
            if(now!=null && panel!=null)vanish(now);
        }catch(Exception | LinkageError failure){fail(failure);}
    }
    void off(){
        if(thread==null)return;
        vanish("switched off");strip.drop();over.drop();thread.quit();thread=null;worker=null;strip=over=null;why="";
        starts.off();
    }
    private static boolean same(String a,String b){return a==null?b==null:a.equals(b);}
    /** What runs later, outside the calls that are guarded already. */
    private abstract class Safe implements Runnable{
        abstract void go();
        @Override public final void run(){try{go();}catch(RuntimeException | LinkageError failure){fail(failure);}}
    }
    /** Anything unforeseen: all of it away, the stock screen as it was, until this process starts again. */
    private void fail(Throwable why){
        if(broken)return;
        broken=true;android.util.Log.e(TAG,"off after a failure",why);
        try{vanish("failure");}catch(RuntimeException | LinkageError ignored){}
        for(Strip s:new Strip[]{strip,over})if(s!=null)try{s.drop();}catch(RuntimeException | LinkageError ignored){}
        if(thread!=null)thread.quit();
    }

    // --- the strip
    private final class Strip extends EdgeStrip{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);private final RectF line=new RectF();private boolean cue;
        private final boolean first;
        Strip(int left,int right,int type){
            super(context,TAG,left,0,right-left,QuickGate.DEEP,type,type==STRIP?WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH:0,type==STRIP?"CcncQuickStrip":"CcncQuickStripCard");
            first=type==STRIP;
        }
        @Override void show(boolean on){if(!on && shown)hideCue.run();super.show(on);}
        @Override void drop(){removeCallbacks(hideCue);super.drop();}

        // The mark that ccNC shows at the edge for five seconds after a touch.
        private final Runnable hideCue=new Runnable(){public void run(){removeCallbacks(this);if(cue){cue=false;invalidate();}}};
        void cue(){if(!first || !shown)return;removeCallbacks(hideCue);postDelayed(hideCue,5000);if(!cue){cue=true;invalidate();}}
        @Override protected void onDraw(Canvas c){
            if(!cue)return;
            line.set(870-p.x,10,1050-p.x,16);paint.setColor(port.lightTop()?0x59000000:0x4dffffff);   // on dark: ccNC's own #4D4D4D over black
            c.drawRoundRect(line,3,3,paint);
        }

        boolean there(){return panel!=null;}
        int way(float dx,float dy){return QuickGate.way(dx,dy);}
        int hold(){return QuickGate.HOLD_MS;}
        @Override boolean shared(float x){return QuickGate.shared(x);}   // the middle, where only the NEMESIS drawer would get it
        @Override void touched(MotionEvent e){strip.cue();}
        @Override void outside(){if(strip!=null)strip.cue();}
        Handler worker(){return worker;}
        Object look(){return QuickControl.this.look(true);}
        String open(Object look){
            Look l=(Look)look;String no=l.blocked!=null?l.blocked:port.blocked();
            if(no==null)QuickControl.this.open(l);
            return no;
        }
        void follow(MotionEvent e){panel.follow(e.getRawY());}
        void settle(long ms,MotionEvent last){panel.settle(QuickGate.opens(ms,last.getRawY()),false);}
        void lost(){panel.settle(false,false);}
        void failed(Throwable why){fail(why);}
    }

    // --- the sheet
    private void open(Look l){
        if(l.drawer)context.sendBroadcast(new Intent(Intent.ACTION_CLOSE_SYSTEM_DIALOGS));   // the drawer shuts itself on this word
        final QuickPanel made=new QuickPanel(context,car,state,l.ground,kept,new QuickPanel.Host(){
            public void at(int end){if(end==0)vanish(null);else fresh();}
            public void screenOff(){
                // First the sheet away, so that the stock finds the screen as it is without us.
                final QuickCar c=car;vanish("screen off");ui.postDelayed(new Safe(){void go(){if(port.blocked()==null && !port.call())c.screenOff();}},150);
            }
            public void failed(final Throwable why){ui.post(new Runnable(){public void run(){fail(why);}});}
            public void split(){if(port.handle()!=null){port.pressHandle();panel.close();}}
        });
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(QuickGate.WIDTH,QuickGate.HEIGHT,SHEET,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                        |WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.setTitle("CcncQuickControl");
        front=l.front;
        windows.addView(made,p);panel=made;
        made.split(port.handle()!=null,port.splitOpen());made.screenMay(!port.call());
        android.util.Log.i(TAG,"comes over "+l.front+(l.drawer?", the drawer goes":""));
        watching=true;worker.removeCallbacks(watch);ui.postDelayed(guard,LOOK_MS);worker.postDelayed(watch,WATCH_MS);fresh();
        IntentFilter news=new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);for(String a:CAMERA)news.addAction(a);
        registered=true;context.registerReceiver(keys,news);openedAt=SystemClock.uptimeMillis();
    }
    private boolean registered;private long openedAt;private volatile boolean watching;




    static final String[] CAMERA={"com.hkmc.intent.action.REVERSE_ON","com.hkmc.intent.action.CAMERA_APP_START"};
    private static final int CAMERA_MS=3000;private long cameraSaid;
    /** The stock's home key and its like. */
    private final BroadcastReceiver keys=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(i.getAction())){cameraSaid=SystemClock.uptimeMillis();vanish("camera, "+i.getAction());return;}
        if(panel!=null && SystemClock.uptimeMillis()-openedAt>1000)panel.close();}};
    /** At once, without a way up. */
    private void vanish(String reason){
        watching=false;ui.removeCallbacks(guard);if(worker!=null)worker.removeCallbacks(watch);
        if(registered){registered=false;try{context.unregisterReceiver(keys);}catch(RuntimeException gone){}}
        QuickPanel gone=panel;panel=null;
        if(gone==null)return;
        android.util.Log.i(TAG,reason==null?"closed":"closed at once: "+reason);
        windows.removeViewImmediate(gone);if(strip!=null)strip.cue();
    }
    /** While it is there it is looked after ten times a second: the camera, a call and the like send it away. */
    private final Runnable guard=new Runnable(){public void run(){
        if(panel==null)return;
        try{
            String no=port.blocked();if(no!=null){vanish(no);return;}
            panel.split(port.handle()!=null,port.splitOpen());panel.screenMay(!port.call());
        }catch(RuntimeException | LinkageError failure){fail(failure);return;}
        ui.postDelayed(this,LOOK_MS);
    }};
    /** What only the window manager knows: a warning, a keyboard, another screen in front. */
    private final Runnable watch=new Runnable(){public void run(){
        final Look l=look(false);final QuickCar.State s=car.read();
        ui.post(new Safe(){void go(){
            if(panel==null)return;
            if(l.blocked!=null){vanish(l.blocked);return;}
            if(!l.front.isEmpty() && !l.front.equals(front)){android.util.Log.i(TAG,"another screen: "+l.front);panel.close();return;}
            tell(s);
        }});
        Handler w=worker;if(w!=null && watching)w.postDelayed(this,WATCH_MS);
    }};
    private void fresh(){worker.post(new Runnable(){public void run(){final QuickCar.State s=car.read();ui.post(new Safe(){void go(){tell(s);}});}});}
    private void tell(QuickCar.State s){state=s;if(panel!=null)panel.state(s);}

    // --- a look at the screen, on the worker
    static final class Look{String blocked,over,front="";boolean drawer;Bitmap ground;}
    private Look look(boolean picture){return look(context,picture,port.light());}
    static Look look(Context context,boolean picture,boolean light){
        Look l=new Look();
        try{
            long at=SystemClock.uptimeMillis();
            if(picture)l.ground=ground(light);
            ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningTaskInfo> tasks=am.getRunningTasks(1);
            ComponentName top=tasks==null || tasks.isEmpty()?null:tasks.get(0).topActivity;
            if(top!=null){l.front=top.flattenToShortString();l.blocked=QuickGate.front(top.getPackageName(),top.getClassName());}
            if(l.blocked==null && !"true".equals(property("sys.boot.confirm_screen")))l.blocked="start";
            QuickGate.Windows w=QuickGate.windows(windowList());l.drawer=w.drawer;l.over=w.blocked;
            if(l.blocked==null)l.blocked=w.blocked;
            if(picture)android.util.Log.i(TAG,"looked in "+(SystemClock.uptimeMillis()-at)+" ms: "+(l.blocked==null?"free":l.blocked));
        }catch(Exception | LinkageError failure){l.blocked="unknown";android.util.Log.w(TAG,"look: "+failure);}
        return l;
    }
    private static String property(String name) throws ReflectiveOperationException{
        return (String)Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,name);
    }

    private static String windowList() throws Exception{
        IBinder wm=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class).invoke(null,"window");
        ParcelFileDescriptor[] pipe=ParcelFileDescriptor.createPipe();
        InputStream in=new ParcelFileDescriptor.AutoCloseInputStream(pipe[0]);
        try{
            try{wm.dumpAsync(pipe[1].getFileDescriptor(),new String[]{"visible"});}finally{pipe[1].close();}
            ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[8192];int n;
            while((n=in.read(b))>0 && out.size()<400000)out.write(b,0,n);
            return out.toString("UTF-8");
        }finally{in.close();}
    }
    /** The screen as it is, 160x60, softened and covered. */
    private static Bitmap ground(boolean light){
        try{
            Bitmap small=(Bitmap)Class.forName("android.view.SurfaceControl").getMethod("screenshot",int.class,int.class).invoke(null,160,60);
            if(small==null)return null;
            int w=small.getWidth(),h=small.getHeight();int[] p=new int[w*h];small.getPixels(p,0,w,0,0,w,h);small.recycle();
            QuickGate.blur(p,w,h,5);QuickGate.cover(p,light);
            return Bitmap.createBitmap(p,w,h,Bitmap.Config.ARGB_8888);
        }catch(Exception | LinkageError failure){android.util.Log.w(TAG,"picture: "+failure);return null;}
    }
}
