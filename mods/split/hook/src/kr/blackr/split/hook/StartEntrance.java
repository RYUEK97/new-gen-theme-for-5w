/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * How the ccNC's consent screen comes (USERPROFILE_MainConsent.qml, idUserBtnStartAni and idUserBtnFrameAni): the one who drove
 * last grows alone in the middle of the screen, moves to its place while the others and the words appear, and its ring swells
 * once while its name comes. Only what is seen of the stock's own views changes for these 2.6 s (place, size, how clear), and
 * every one of them is as it was afterwards; nothing is chosen, pressed, hidden for good or held up. A touch, reverse, a call
 * or anything that fails ends it at once with the whole screen there; that one touch presses nothing, so that nobody agrees to
 * words that were not shown yet.
 */
final class StartEntrance {
    /** The QML's own times. */
    static final int GROW_MS=1000,MOVE_MS=1000,WORDS_AFTER_MS=500,WORDS_MS=1000,RING_OUT_MS=250,RING_BACK_MS=333,NAME_MS=333,
            TOTAL_MS=GROW_MS+MOVE_MS+RING_OUT_MS+RING_BACK_MS;
    /** The middle of the lone picture on the screen: the row at 633,215 with the chosen one 225 in, 220 wide in a row of 234. Then 572,297. */
    static final int MIDDLE_X=633+225+110,MIDDLE_Y=215+117;
    /** How far the ring swells. The QML names it profileFrameWidthMax and the number is not in the files that were read: an estimate. */
    static final float RING_MAX=250/234f;
    static final int SIZE=0,CLEAR=1,AWAY=2,OTHERS=3,WORDS=4,RING=5,RING_CLEAR=6,NAME=7;

    /** Qt's InOutQuint and InOutCubic. */
    static float quint(float t){return t<=0?0:t>=1?1:t<.5f?16*t*t*t*t*t:1-(float)Math.pow(-2*t+2,5)/2;}
    static float cubic(float t){return t<=0?0:t>=1?1:t<.5f?4*t*t*t:1-(float)Math.pow(-2*t+2,3)/2;}
    /** What is seen so many ms after the beginning: SIZE and CLEAR of the chosen one, how far AWAY from its place it is (1: in the
     *  middle of the screen), how clear the OTHERS and the WORDS are, the RING's size and whether it is there, how clear the NAME is. */
    static float[] at(int ms){float[] a=new float[8];at(ms,a);return a;}
    private static void at(int ms,float[] a){
        a[SIZE]=a[CLEAR]=quint(ms/(float)GROW_MS);
        int moved=ms-GROW_MS;
        a[AWAY]=1-quint(moved/(float)MOVE_MS);a[OTHERS]=quint(moved/(float)MOVE_MS);a[WORDS]=quint((moved-WORDS_AFTER_MS)/(float)WORDS_MS);
        int there=moved-MOVE_MS;
        a[RING_CLEAR]=there>=0?1:0;
        a[RING]=there<=0?1:there<RING_OUT_MS?1+(RING_MAX-1)*cubic(there/(float)RING_OUT_MS):RING_MAX-(RING_MAX-1)*cubic((there-RING_OUT_MS)/(float)RING_BACK_MS);
        a[NAME]=cubic(there/(float)NAME_MS);
    }

    /** The stock's views that are moved; none of them is taken out of its place. */
    static final class Parts{
        View chosen,ring,name;View[] others,words;
        /** Where the middle of the chosen one's picture lies inside its view. */
        int pictureX,pictureY;
    }
    private final Parts parts;private final ViewGroup window;private final View guard;private final Context context;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final float homeX,homeY,awayX,awayY;private final long since;private boolean running,receiving;private int late,pictures,longest;private long last;private final float[] now=new float[8];
    private final Choreographer.FrameCallback frame=new Choreographer.FrameCallback(){@Override public void doFrame(long nanos){
        if(!running)return;
        try{
            long time=SystemClock.uptimeMillis();pictures++;longest=Math.max(longest,(int)(time-last));
            // A main thread that has other work to do twice in a row: the stock's work comes first.
            if(time-last>150){if(++late>=2){end("slow");return;}}else late=0;
            last=time;
            int ms=(int)(time-since);if(ms>=TOTAL_MS){end("over");return;}
            at(ms,now);show(now);Choreographer.getInstance().postFrameCallback(this);
        }catch(RuntimeException | LinkageError failed){end("failed: "+failed);}
    }};
    private final BroadcastReceiver stop=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){end(String.valueOf(i.getAction()));}};

    private StartEntrance(ViewGroup window,Parts parts,float awayX,float awayY){
        this.window=window;this.parts=parts;this.awayX=awayX;this.awayY=awayY;context=window.getContext();
        homeX=parts.chosen.getTranslationX();homeY=parts.chosen.getTranslationY();
        guard=new View(context);guard.setClickable(true);
        guard.setOnTouchListener(new View.OnTouchListener(){@Override public boolean onTouch(View v,MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN)end("touched");return true;}});
        since=last=SystemClock.uptimeMillis();
    }
    /**
     * Null when it cannot be done here: the window is not the frame that was read, or nothing has its size yet. Then the
     * consent is simply there, as it always was.
     */
    static StartEntrance begin(ViewGroup window,Parts parts){
        if(!(window instanceof FrameLayout)||parts==null||parts.chosen.getWidth()<=0||window.getWidth()<=0||!parts.chosen.isShown())return null;
        int[] at=new int[2],frame=new int[2];parts.chosen.getLocationInWindow(at);window.getLocationInWindow(frame);
        float x=MIDDLE_X-(at[0]-frame[0]+parts.pictureX),y=MIDDLE_Y-StartConsent.TOP-(at[1]-frame[1]+parts.pictureY);
        StartEntrance e=new StartEntrance(window,parts,x,y);
        try{
            window.addView(e.guard,new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT));
            e.running=true;
            parts.chosen.setPivotX(parts.pictureX);parts.chosen.setPivotY(parts.pictureY);
            parts.ring.setPivotX(parts.ring.getWidth()/2f);parts.ring.setPivotY(parts.ring.getHeight()/2f);
            IntentFilter f=new IntentFilter();
            for(String a:new String[]{"com.hkmc.intent.action.REVERSE_ON","com.hkmc.intent.action.CAMERA_APP_START","com.daudio.app.dipo.callstatus","android.intent.action.PHONE_STATE",
                    "com.broadcom.bt.hfdevice.profile.action.MOBIS_BT_CALL_STATUS","com.hkmc.telematics.safety.action.EMERGENCY","android.mobis.regulation.ACTION_ENTER_REGULATION",
                    "com.hkmc.intent.action.VALET_ON","com.hkmc.intent.action.SYSTEM_POWEROFF"})f.addAction(a);
            e.context.registerReceiver(e.stop,f);e.receiving=true;
            e.show(at(0));Choreographer.getInstance().postFrameCallback(e.frame);
            return e;
        }catch(RuntimeException | LinkageError failed){e.end("not begun: "+failed);return null;}
    }
    private void show(float[] a){
        Parts p=parts;
        p.chosen.setScaleX(a[SIZE]);p.chosen.setScaleY(a[SIZE]);p.chosen.setAlpha(a[CLEAR]);
        p.chosen.setTranslationX(homeX+awayX*a[AWAY]);p.chosen.setTranslationY(homeY+awayY*a[AWAY]);
        for(View v:p.others)v.setAlpha(a[OTHERS]);
        for(View v:p.words)v.setAlpha(a[WORDS]);
        p.ring.setScaleX(a[RING]);p.ring.setScaleY(a[RING]);p.ring.setAlpha(a[RING_CLEAR]);
        p.name.setAlpha(a[NAME]);
    }
    boolean running(){return running;}
    /** At once, and everything is whole: also when it was never begun or is over already. */
    void end(String why){
        if(!running)return;
        running=false;ui.removeCallbacksAndMessages(null);
        if(receiving)try{receiving=false;context.unregisterReceiver(stop);}catch(RuntimeException ignored){}
        try{window.removeView(guard);}catch(RuntimeException failed){guard.setClickable(false);guard.setOnTouchListener(null);StartScreens.say("entrance guard not taken away: "+failed);}
        try{
            Parts p=parts;
            p.chosen.setScaleX(1);p.chosen.setScaleY(1);p.chosen.setAlpha(1);p.chosen.setTranslationX(homeX);p.chosen.setTranslationY(homeY);
            p.chosen.setPivotX(p.chosen.getWidth()/2f);p.chosen.setPivotY(p.chosen.getHeight()/2f);
            for(View v:p.others)v.setAlpha(1);
            for(View v:p.words)v.setAlpha(1);
            p.ring.setScaleX(1);p.ring.setScaleY(1);p.ring.setAlpha(1);p.name.setAlpha(1);
        }catch(RuntimeException | LinkageError failed){StartScreens.say("entrance not put back: "+failed);}
        StartScreens.say("entrance ended after "+(SystemClock.uptimeMillis()-since)+" ms: "+why+"; pictures "+pictures+", longest wait "+longest+" ms");
    }
}
