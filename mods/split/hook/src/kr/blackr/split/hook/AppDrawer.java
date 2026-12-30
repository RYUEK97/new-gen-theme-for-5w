/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Process;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.WindowManager;
import dev.neev.ccnc_media.AppSlotSheet;
import java.util.ArrayList;
import java.util.List;
import kr.blackr.split.core.DrawerGate;







final class AppDrawer {
    interface Port{
        /** Why it must not be there now (camera, reverse, call, climate popup, voice …), or null. */
        String blocked();
    }
    private static final String TAG="CcncDrawer";
    /** The strip: over the bars, under the split's windows and the camera. The drawer: the stock split's own layer, over the card and the climate bar. */
    private static final int STRIP=2020,SHEET=2046,LOOK_MS=100,WATCH_MS=700,CAMERA_MS=3000;
    private static final int REST=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;

    private final Context context;private final Handler ui;private final Port port;
    private final WindowManager windows;private final StartGuard starts;
    private HandlerThread thread;private Handler worker;private Strip strip;private boolean broken;private String why="";
    AppDrawer(Context context,Handler ui,Port port){
        this.context=context;this.ui=ui;this.port=port;
        windows=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        starts=new StartGuard(context.getSharedPreferences("app-drawer",Context.MODE_PRIVATE),ui,TAG);
    }

    // --- on and off, UI thread; look: with every look of the split (a quarter second)
    void look(boolean pleos,boolean light,int tint){
        if(broken)return;
        try{
            if(thread==null){
                if(!starts.begin()){broken=true;return;}
                thread=new HandlerThread("app-drawer",Process.THREAD_PRIORITY_DISPLAY);thread.start();worker=new Handler(thread.getLooper());
                strip=new Strip();listen();
            }
            if(pleos!=this.pleos || light!=this.light || tint!=this.tint){this.pleos=pleos;this.light=light;this.tint=tint;stale=true;}
            if(stale && !loading && !up && SystemClock.uptimeMillis()>=loadAt)load();
            String now=blocked();
            if(now==null?why!=null:!now.equals(why)){why=now;android.util.Log.i(TAG,now==null?"may come":"away: "+now);}
            strip.show(now==null && sheet!=null);
            if(now!=null && up)vanish(now);
        }catch(RuntimeException | LinkageError failure){fail(failure);}
    }
    void off(){
        if(thread==null)return;
        vanish("switched off");strip.drop();drop();deaf();thread.quit();thread=null;worker=null;strip=null;starts.off();
    }
    private void fail(Throwable why){
        if(broken)return;
        broken=true;android.util.Log.e(TAG,"off after a failure",why);
        try{vanish("failure");}catch(RuntimeException | LinkageError ignored){}
        try{if(strip!=null)strip.drop();drop();deaf();}catch(RuntimeException | LinkageError ignored){}
        if(thread!=null)thread.quit();
    }
    private String blocked(){
        return cameraSaid!=0 && SystemClock.uptimeMillis()-cameraSaid<CAMERA_MS?"camera":port.blocked();
    }
    private abstract class Safe implements Runnable{
        abstract void go();
        @Override public final void run(){try{go();}catch(RuntimeException | LinkageError failure){fail(failure);}}
    }

    // --- made ready ahead: the list and the pictures on the worker, then the views and the window
    private boolean pleos=true,light,stale=true,loading;private int tint;private long loadAt;private int wanted;
    private AppSlotSheet.Sheet sheet;private WindowManager.LayoutParams p;private List<RailApps.Entry> entries;
    private void load(){
        loading=true;stale=false;
        final boolean pleos=this.pleos,light=this.light;final int tint=this.tint;final int mine=++wanted;
        worker.post(new Runnable(){public void run(){
            List<RailApps.Entry> found=new ArrayList<RailApps.Entry>();Bitmap[] pictures=null;
            final ArrayList<String> labels=new ArrayList<String>(),keys=new ArrayList<String>();
            try{
                found=RailApps.discover(context);
                for(RailApps.Entry e:found){labels.add(e.label);keys.add(e.key);}
                pictures=AppSlotSheet.icons(context,keys,pleos);
            }catch(RuntimeException | LinkageError failure){android.util.Log.w(TAG,"list: "+failure);found.clear();}
            final List<RailApps.Entry> list=found;final Bitmap[] icons=pictures;
            ui.post(new Safe(){void go(){
                loading=false;
                if(thread==null || mine!=wanted)return;
                if(up){stale=true;return;}
                if(list.isEmpty() || icons==null){stale=true;loadAt=SystemClock.uptimeMillis()+5000;return;}   // the packages are not known yet
                put(list,labels,keys,icons,pleos,light,tint);
            }});
        }});
    }
    private void put(List<RailApps.Entry> list,ArrayList<String> labels,ArrayList<String> keys,Bitmap[] icons,boolean pleos,boolean light,int tint){
        drop();entries=list;
        final AppSlotSheet.Sheet made=new AppSlotSheet.Sheet(context,1920,pleos,light,tint,labels,keys,icons,new AppSlotSheet.Moves(){
            public void picked(int index){
                RailApps.Entry e=index>=0 && index<entries.size()?entries.get(index):null;
                if(e==null)return;
                if(!RailApps.launch(context,e))android.widget.Toast.makeText(context,"앱을 열 수 없습니다",android.widget.Toast.LENGTH_SHORT).show();
                sheet.close();
            }
            public void at(boolean open){if(!open)vanish(null);}
        });
        p=new WindowManager.LayoutParams(1920,720,SHEET,WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                |WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED|WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM|REST,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.setTitle("CcncAppDrawer");
        made.setVisibility(View.GONE);windows.addView(made,p);sheet=made;
        android.util.Log.i(TAG,"ready: "+list.size()+" apps, "+(pleos?"pleos":"ccnc")+(light?", light":", dark"));
    }
    private void drop(){
        ui.removeCallbacks(rest);
        if(sheet!=null){View old=sheet;sheet=null;windows.removeViewImmediate(old);}
    }

    // --- there and away
    private boolean up;private String front="";private long upAt;
    /** The window is on the screen, but nothing of the drawer yet. */
    private void wake(){ui.removeCallbacks(rest);if(sheet.getVisibility()!=View.VISIBLE){sheet.fresh();sheet.follow(0);sheet.setVisibility(View.VISIBLE);}}
    private final Runnable rest=new Safe(){void go(){if(!up && sheet!=null && sheet.getVisibility()!=View.GONE)sheet.setVisibility(View.GONE);}};
    private void sleep(int ms){ui.removeCallbacks(rest);ui.postDelayed(rest,ms);}
    /** Touches and the back key: only once the finger has let go. */
    private void takes(boolean on){
        int flags=on?p.flags&~REST:p.flags|REST;
        if(flags!=p.flags){p.flags=flags;windows.updateViewLayout(sheet,p);if(on)sheet.requestFocus();}
    }
    private void begin(String front){
        this.front=front;up=true;upAt=SystemClock.uptimeMillis();wake();
        ui.postDelayed(guard,LOOK_MS);worker.postDelayed(watch,WATCH_MS);
        android.util.Log.i(TAG,"comes over "+front);
    }
    /** By itself, for a key. false: not ready, or something is against it. */
    boolean open(){
        if(broken || sheet==null || strip==null)return false;
        if(up)return true;
        if(blocked()!=null)return false;
        try{begin("");takes(true);sheet.rise();return true;}catch(RuntimeException | LinkageError failure){fail(failure);return false;}
    }
    /** null: it went below the edge by itself. */
    private void vanish(String reason){
        ui.removeCallbacks(guard);if(worker!=null)worker.removeCallbacks(watch);
        if(!up)return;
        up=false;android.util.Log.i(TAG,reason==null?"closed":"closed at once: "+reason);
        if(sheet==null)return;
        sheet.follow(0);takes(false);rest.run();
    }
    private final Runnable guard=new Safe(){void go(){
        if(!up)return;
        String no=blocked();if(no!=null){vanish(no);return;}
        ui.postDelayed(this,LOOK_MS);
    }};
    /** What only the window manager knows: a warning, another screen in front. */
    private final Runnable watch=new Runnable(){public void run(){
        final QuickControl.Look l=QuickControl.look(context,false,light);
        ui.post(new Safe(){void go(){
            if(!up)return;
            String no=DrawerGate.against(l.blocked!=null && !l.blocked.equals(l.over)?l.blocked:null,l.over);
            if(no!=null){vanish(no);return;}
            if(front.isEmpty())front=l.front;
            else if(!l.front.isEmpty() && !l.front.equals(front)){android.util.Log.i(TAG,"another screen: "+l.front);sheet.close();return;}
            Handler w=worker;if(w!=null)w.postDelayed(watch,WATCH_MS);
        }});
    }};

    // --- what the rest of the head unit says
    private long cameraSaid;
    private final BroadcastReceiver news=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        String a=i.getAction();
        if(Intent.ACTION_CLOSE_SYSTEM_DIALOGS.equals(a)){if(up && SystemClock.uptimeMillis()-upAt>1000)sheet.close();}   // the home key and its like
        else if(a!=null && a.startsWith("com.mobis.")){if(up)vanish("voice");}
        else{cameraSaid=SystemClock.uptimeMillis();if(up)vanish("camera, "+a);}
    }};
    private final BroadcastReceiver packages=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){stale=true;loadAt=SystemClock.uptimeMillis()+3000;}};
    private void listen(){
        IntentFilter f=new IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS);
        for(String a:QuickControl.CAMERA)f.addAction(a);
        for(String a:AppSlotSheet.VOICE_START)f.addAction(a);
        context.registerReceiver(news,f);
        IntentFilter apps=new IntentFilter(Intent.ACTION_PACKAGE_ADDED);apps.addAction(Intent.ACTION_PACKAGE_REMOVED);apps.addAction(Intent.ACTION_PACKAGE_CHANGED);apps.addDataScheme("package");
        context.registerReceiver(packages,apps);
    }
    private void deaf(){for(BroadcastReceiver r:new BroadcastReceiver[]{news,packages})try{context.unregisterReceiver(r);}catch(RuntimeException gone){}}

    // --- the strip
    private final class Strip extends EdgeStrip{
        private VelocityTracker speed;
        Strip(){super(context,TAG,DrawerGate.LEFT,DrawerGate.TOP,DrawerGate.WIDE,DrawerGate.DEEP,STRIP,0,"CcncDrawerStrip");}
        boolean there(){return up;}
        int way(float dx,float dy){return DrawerGate.way(dx,dy);}
        int hold(){return DrawerGate.HOLD_MS;}
        Handler worker(){return worker;}
        @Override public boolean onTouchEvent(MotionEvent e){
            if(e.getActionMasked()==MotionEvent.ACTION_DOWN){if(speed!=null)speed.recycle();speed=VelocityTracker.obtain();}
            if(speed!=null)speed.addMovement(e);
            return super.onTouchEvent(e);
        }
        @Override void touched(MotionEvent e){if(sheet!=null){wake();sleep(3000);}}
        @Override void handed(){sleep(200);}
        Object look(){return QuickControl.look(context,false,light);}
        String open(Object look){
            QuickControl.Look l=(QuickControl.Look)look;
            if(sheet==null)return "not ready";
            String no=DrawerGate.against(l.blocked!=null && !l.blocked.equals(l.over)?l.blocked:null,l.over);
            if(no==null)no=blocked();
            if(no==null)begin(l.front);
            return no;
        }
        void follow(MotionEvent e){sheet.follow(720-e.getRawY());}
        void settle(long ms,MotionEvent last){
            speed.computeCurrentVelocity(1);
            boolean open=AppSlotSheet.opens(ms,720-last.getRawY(),-speed.getYVelocity(),sheet.height);
            if(open)takes(true);
            sheet.settle(open);
        }
        void lost(){sheet.settle(false);}
        void failed(Throwable why){fail(why);}
        /** Over a keyboard every press here is meant for it: the strip stays away for a while. */
        @Override int aside(Object look){return look!=null && "keyboard".equals(((QuickControl.Look)look).over)?3000:120;}
    }
}
