/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.PixelFormat;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.TypedValue;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

/**
 * The greeting of the ccNC after the consent. Its window lies one layer below the stock's consent window and is drawn while
 * that covers it: when the stock takes the consent away the greeting is there already and the home never flashes between the
 * two. It holds up nothing: the stock goes on behind it, a touch ends it at once, and so do reverse, a call and driving; the
 * camera's window lies above it. What moves is drawn once behind the consent and only laid elsewhere by the graphics chip in
 * each picture: no layout, no new drawing and no new object while it runs.
 */
final class StartGreeting {
    static final int REST_MS=300,MOVE_MS=600,WORDS_MS=300,SHOWN_MS=1800,OUT_MS=250,LIMIT_MS=5000,LOOK_MS=200;
    /** Something that forbids the greeting, asked again while it is shown; null: nothing does. */
    interface Look{String against();}
    /** The two lines, asked again whenever the clock is set. */
    interface Words{String first();String second();}
    private final Context context;private final WindowManager windows;private final FrameLayout root,stage;private final WindowManager.LayoutParams at;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private boolean added,drawn,shown,receiving;private Words said;private Runnable after;private long since;private Look look;
    private final Runnable end=new Runnable(){@Override public void run(){leave("over");}},limit=new Runnable(){@Override public void run(){gone("time limit");}};
    private final Runnable watch=new Runnable(){@Override public void run(){
        String no;try{no=look==null?null:look.against();}catch(RuntimeException | LinkageError unknown){no="not known: "+unknown;}
        if(no!=null)gone(no);else if(added)ui.postDelayed(this,LOOK_MS);
    }};
    private final BroadcastReceiver stop=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){if(TIME.contains(String.valueOf(i.getAction())))speak();else if(shown&&ends(i))gone(i.getAction());}};
    /** The stock's clock listens to the same ones. */
    private static final java.util.List<String> TIME=java.util.Arrays.asList(Intent.ACTION_TIME_CHANGED,Intent.ACTION_TIMEZONE_CHANGED,"com.hkmc.intent.action.TIMEZONE_RELOAD");
    /** The same news the stock's consent screen listens to; the end of a call or its idle state ends nothing. */
    private static boolean ends(Intent i){
        String a=String.valueOf(i.getAction());
        if(a.equals(DIPO))return i.getIntExtra("status",0)!=0;
        if(a.equals(HANDS_FREE))return i.getIntExtra("STATUS",0)>0;
        if(a.equals(EMERGENCY))return i.getBooleanExtra("com.hkmc.telematics.safety.extra.EMERGENCY_ON",false);
        if(a.equals(PHONE))return !"IDLE".equals(i.getStringExtra("state"));
        return true;
    }
    private static final String DIPO="com.daudio.app.dipo.callstatus",HANDS_FREE="com.broadcom.bt.hfdevice.profile.action.MOBIS_BT_CALL_STATUS",
            EMERGENCY="com.hkmc.telematics.safety.action.EMERGENCY",PHONE="android.intent.action.PHONE_STATE";

    private StartGreeting(Context context,WindowManager windows){
        this.context=context;this.windows=windows;root=new FrameLayout(context);stage=new FrameLayout(context);root.addView(stage,new FrameLayout.LayoutParams(-1,-1));
        // Like the stock's consent window (2033), but it never takes the keys. Without the flag Android 4.4 draws a window of a service by the processor, all of it anew in every picture.
        at=new WindowManager.LayoutParams(StartArt.WIDTH,StartArt.HEIGHT-StartConsent.TOP,0,0,WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,2560|32|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,PixelFormat.TRANSLUCENT);
        at.setTitle("StartGreeting");at.gravity=Gravity.CENTER;
        stage.setBackground(new StartArt.Backdrop(stage,StartConsent.TOP));
        root.setOnTouchListener(new View.OnTouchListener(){@Override public boolean onTouch(View v,MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN)gone("touched");return true;}});
        root.setSystemUiVisibility(24576);
    }
    /**
     * Its picture gets ready while the consent still covers everything. Should that ever go away in a way we were not told of,
     * our dark window must not stay on the home: lost puts everything back then.
     */
    static StartGreeting under(Context context,WindowManager windows,final View consent,final Runnable lost){
        final StartGreeting g=new StartGreeting(context,windows);
        g.root.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){@Override public boolean onPreDraw(){
            g.root.getViewTreeObserver().removeOnPreDrawListener(this);
            // The picture is on the screen a little after it was drawn.
            g.ui.postDelayed(new Runnable(){@Override public void run(){g.drawn=true;}},50);return true;
        }});
        windows.addView(g.root,g.at);g.added=true;
        IntentFilter f=new IntentFilter();
        for(String a:new String[]{DIPO,HANDS_FREE,EMERGENCY,PHONE,
                "com.hkmc.intent.action.REVERSE_ON","android.mobis.regulation.ACTION_ENTER_REGULATION","com.hkmc.intent.action.VALET_ON","com.hkmc.intent.action.SYSTEM_POWEROFF"})f.addAction(a);
        for(String a:TIME)f.addAction(a);
        context.registerReceiver(g.stop,f);g.receiving=true;
        g.ui.postDelayed(new Runnable(){@Override public void run(){
            if(!g.added||g.shown)return;
            if(consent.isAttachedToWindow())g.ui.postDelayed(this,1000);else{g.gone("the consent is gone");lost.run();}
        }},1000);
        return g;
    }
    boolean hasRest(){return left!=null;}
    boolean isReady(){return added&&drawn;}

    /** Who would be greeted now. Drawn while the consent covers it, so that it needs no time of its own when that goes. */
    void fill(Words words,Drawable face,int from){
        if(!added||shown)return;
        said=words;this.from=from;
        if(lines==null||!same(face,this.face)){
            this.face=face;stage.removeAllViews();if(left!=null)stage.addView(left);
            if(face!=null){
                // As big as on the consent, and smaller in the middle: sharp in every size.
                who=new FrameLayout(context);stage.addView(who,place(BIG,BIG,247));
                ImageView p=new ImageView(context);p.setScaleType(ImageView.ScaleType.FIT_XY);p.setImageDrawable(face);who.addView(p,new FrameLayout.LayoutParams(220,220,Gravity.CENTER));
                View ring=new View(context);ring.setBackground(new StartArt.Ring(2*BIG/187f));who.addView(ring,new FrameLayout.LayoutParams(BIG,BIG));
                who.setLayerType(View.LAYER_TYPE_HARDWARE,null);
            }else who=null;
            lines=new TextView[]{line(StartArt.INK),line(0xff7a828b)};
            stage.addView(lines[0],place(-1,80,419));stage.addView(lines[1],place(-1,80,501));
        }
        at(0);speak();
    }
    private Drawable face;private static final int BIG=234;
    private static boolean same(Drawable a,Drawable b){
        return a==b||a!=null&&b!=null&&a.getClass()==b.getClass()&&(!(a instanceof StartArt.Photo)||((StartArt.Photo)a).picture==((StartArt.Photo)b).picture);
    }
    void speak(){
        if(said==null||lines==null)return;
        try{say(lines[0],said.first());say(lines[1],said.second());}catch(RuntimeException | LinkageError failed){StartScreens.say("words not chosen anew: "+failed);}
        if(!shown){ui.removeCallbacks(beforehand);ui.postDelayed(beforehand,50);}
    }
    private static void say(TextView t,String s){if(!s.contentEquals(t.getText()))t.setText(s);}
    /** The words are not to be seen yet and Android would draw them only with the first picture that shows them. */
    private final Runnable beforehand=new Runnable(){@Override public void run(){
        if(!added||shown)return;
        if(root.isLayoutRequested()){ui.postDelayed(this,50);return;}
        try{if(who!=null)who.buildLayer();for(View w:lines)w.buildLayer();}catch(RuntimeException later){StartScreens.say("not drawn beforehand: "+later);}
    }};
    /** The one who was chosen comes from its place on the consent to the middle, then the words. */
    private FrameLayout who;private TextView[] lines;private int from=572;
    private Bitmap rest;private ImageView left;
    /** Everything of the consent but the chosen one, to fade away behind it. */
    void rest(Bitmap b){
        if(b==null||!added||shown)return;
        if(left!=null){left.setImageBitmap(b);rest=b;return;}
        rest=b;left=new ImageView(context);left.setScaleType(ImageView.ScaleType.FIT_XY);left.setImageBitmap(b);
        stage.addView(left,0,new FrameLayout.LayoutParams(b.getWidth(),b.getHeight(),Gravity.TOP|Gravity.START));
    }
    private void at(int ms){
        if(left!=null)left.setAlpha(1-Math.min(1,ms/(float)REST_MS));
        float away=1-StartEntrance.cubic(ms/(float)MOVE_MS),there=StartEntrance.cubic((ms-MOVE_MS)/(float)WORDS_MS);
        if(who!=null){
            float size=(187+(BIG-187)*away)/BIG;who.setScaleX(size);who.setScaleY(size);
            who.setTranslationX((from-StartArt.WIDTH/2)*away);who.setTranslationY((297-247)*away);
        }
        if(lines!=null)for(TextView w:lines)w.setAlpha(there);
    }
    private int moved;private long last;
    /** For the log: how many pictures the motion and the way out had, and the longest wait between two. */
    private int pictures,longest,fadePictures,fadeLongest;
    private final Choreographer.FrameCallback motion=new Choreographer.FrameCallback(){@Override public void doFrame(long nanos){
        if(!added)return;
        // The home starts behind it and takes the time: a late picture goes on from the last one instead of leaving the way out.
        long now=SystemClock.uptimeMillis();int gap=last==0?0:(int)(now-last);last=now;moved+=Math.min(80,gap);pictures++;longest=Math.max(longest,gap);at(moved);
        if(moved<MOVE_MS+WORDS_MS)Choreographer.getInstance().postFrameCallback(this);else ui.postDelayed(end,SHOWN_MS);
    }};
    /** The consent is gone: from now on the greeting is seen, and ends by itself. */
    void show(Look look,Runnable after){
        this.after=after;this.look=look;shown=true;since=last=SystemClock.uptimeMillis();ui.removeCallbacks(beforehand);
        Choreographer.getInstance().postFrameCallback(motion);ui.postDelayed(watch,LOOK_MS);ui.postDelayed(limit,LIMIT_MS);
    }
    private FrameLayout.LayoutParams place(int width,int height,int middle){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(width,height,Gravity.TOP|Gravity.CENTER_HORIZONTAL);p.topMargin=middle-StartConsent.TOP-height/2;return p;
    }
    private TextView line(int color){
        TextView t=new TextView(context);t.setTypeface(kr.blackr.split.core.Fonts.regular(null));t.setTextSize(TypedValue.COMPLEX_UNIT_PX,48);t.setTextColor(color);t.setGravity(Gravity.CENTER);t.setSingleLine(true);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);t.setLayerType(View.LAYER_TYPE_HARDWARE,null);return t;
    }
    private void leave(final String why){
        if(!added)return;
        // Everything fades as one picture. The window itself stays as it is: another alpha of that would be a new layout of all windows each time.
        stage.setLayerType(View.LAYER_TYPE_HARDWARE,null);
        final long from=SystemClock.uptimeMillis();last=from;
        Choreographer.getInstance().postFrameCallback(new Choreographer.FrameCallback(){@Override public void doFrame(long nanos){
            if(!added)return;
            long now=SystemClock.uptimeMillis();fadePictures++;fadeLongest=Math.max(fadeLongest,(int)(now-last));last=now;
            float left=1-(now-from)/(float)OUT_MS;
            if(left<=0){gone(why);return;}
            stage.setAlpha(left);Choreographer.getInstance().postFrameCallback(this);
        }});
    }
    /** At once and for good. */
    void gone(String why){
        if(!added)return;
        added=false;ui.removeCallbacksAndMessages(null);boolean chip=root.isHardwareAccelerated();
        if(receiving)try{receiving=false;context.unregisterReceiver(stop);}catch(RuntimeException ignored){}
        try{windows.removeViewImmediate(root);}catch(RuntimeException failed){android.util.Log.w(StartScreens.TAG,"greeting not removed: "+failed);}
        StartScreens.say("greeting gone"+(shown?" after "+(SystemClock.uptimeMillis()-since)+" ms":"")+": "+why);
        if(shown)StartScreens.say("greeting pictures: "+pictures+", longest wait "+longest+" ms; way out: "+fadePictures+", longest wait "+fadeLongest+" ms; hardware "+(chip?"yes":"no"));
        if(after!=null){Runnable a=after;after=null;a.run();}
    }
}
