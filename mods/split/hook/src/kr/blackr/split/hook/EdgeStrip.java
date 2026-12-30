/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Handler;
import android.os.SystemClock;
import android.view.Gravity;
import android.view.InputEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewTreeObserver;
import android.view.WindowManager;
import java.lang.reflect.Method;

/**
 * The strip at an edge of the screen from which something is pulled in: the quick control at the top, the app drawer at the bottom.
 * It takes the touch, and what turns out to be no pull goes on to what lies below as the same touch (hand). At rest it is a clear
 * window that nobody draws: no timer, no thread that wakes up.
 */
abstract class EdgeStrip extends View{
    static final int CLEAR=WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS;
    static final int WAIT=0,PULL=1,OTHER=2;
    private static final int PATIENCE_MS=1200;

    // --- what is pulled in
    /** It stands there already, or is on its way. */
    abstract boolean there();
    /** What a finger that has come this far from its start is doing: WAIT, PULL, OTHER. */
    abstract int way(float dx,float dy);
    /** A look at the screen, on the worker, asked for when the finger comes down. */
    abstract Object look();
    abstract Handler worker();
    /** With that look: null, and it has come; or why it does not. */
    abstract String open(Object look);
    abstract void follow(MotionEvent e);
    /** The finger is gone, so long after it came. */
    abstract void settle(long ms,MotionEvent last);
    /** The touch was taken away. */
    abstract void lost();
    abstract void failed(Throwable why);
    /** After this long without a move the finger belongs to what lies below (a long press there). */
    abstract int hold();
    /** A finger that rests here stays ours. */
    boolean shared(float x){return false;}
    /** A new finger on the strip. */
    void touched(MotionEvent e){}
    /** It went on to what lies below. */
    void handed(){}
    /** A touch anywhere else (only with FLAG_WATCH_OUTSIDE_TOUCH). */
    void outside(){}
    /** How long the strip steps aside for what lies below. */
    int aside(Object look){return 120;}

    protected final WindowManager windows;protected final WindowManager.LayoutParams p;
    private final String tag;
    private boolean added;protected boolean shown;
    private static final int IDLE=0,WAITS=1,ASKED=2,PULLS=3,GIVEN=4;
    private int doing=IDLE;
    private MotionEvent first,last;private boolean up;private long asked;
    private Object answer;

    EdgeStrip(Context context,String tag,int left,int top,int width,int height,int type,int more,String title){
        super(context);this.tag=tag;
        windows=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        p=new WindowManager.LayoutParams(width,height,type,CLEAR|more,PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.x=left;p.y=top;p.setTitle(title);
    }
    void show(boolean on){
        if(on==shown)return;
        shown=on;
        if(on && !added){added=true;windows.addView(this,p);return;}
        if(!added)return;
        if(!on)let();else rest.run();
        setVisibility(on?VISIBLE:GONE);
    }
    void drop(){let();removeCallbacks(rest);if(added){added=false;shown=false;windows.removeViewImmediate(this);}}

    /** What runs later, outside the calls that are guarded already. */
    private abstract class Safe implements Runnable{
        abstract void go();
        @Override public final void run(){try{go();}catch(RuntimeException | LinkageError failure){failed(failure);}}
    }
    @Override public boolean onTouchEvent(MotionEvent e){
        try{return touch(e);}catch(RuntimeException | LinkageError failure){failed(failure);return true;}
    }
    private void let(){doing=IDLE;removeCallbacks(tired);removeCallbacks(late);removeCallbacks(lift);first=last=null;answer=null;}
    private boolean touch(MotionEvent e){
        int action=e.getActionMasked();
        if(action==MotionEvent.ACTION_OUTSIDE){outside();return false;}
        if(action==MotionEvent.ACTION_DOWN){
            removeCallbacks(lift);if(up)lift.run();   // two presses in a row: the first one gets its end
            let();first=last=MotionEvent.obtain(e);up=false;
            if(there())return true;
            touched(e);doing=WAITS;ask();postDelayed(tired,hold());return true;
        }
        if(first==null || doing==IDLE)return true;
        // A cancel here only says that the new start below has taken the finger over.
        if(doing==GIVEN){if(!up && action==MotionEvent.ACTION_UP)ended(e);return true;}
        if(action==MotionEvent.ACTION_CANCEL){if(doing==PULLS && there())lost();else handed();let();return true;}
        if(doing==PULLS){
            if(!there()){let();return true;}
            if(action==MotionEvent.ACTION_UP){long ms=e.getEventTime()-first.getEventTime();let();settle(ms,e);}
            else if(action==MotionEvent.ACTION_MOVE)follow(e);
            return true;
        }
        last=MotionEvent.obtain(e);
        if(action==MotionEvent.ACTION_POINTER_DOWN){hand("two fingers");return true;}
        up=action==MotionEvent.ACTION_UP;
        if(doing==WAITS){
            int way=way(e.getRawX()-first.getRawX(),e.getRawY()-first.getRawY());
            if(way==PULL){doing=ASKED;removeCallbacks(tired);postDelayed(late,PATIENCE_MS);pull();}
            else if(way==OTHER)hand("another way");
            else if(up)hand("a press");
        }
        return true;
    }
    /** The finger rests: what lies below may have something for a long press. */
    private final Runnable tired=new Safe(){void go(){if(doing==WAITS && first!=null && !shared(first.getRawX()))hand("a long press");}};
    private final Runnable late=new Safe(){void go(){if(doing==ASKED)hand("no answer about the screen");}};
    private void ask(){
        final long mine=++asked;
        worker().post(new Runnable(){public void run(){
            final Object l=look();
            post(new Safe(){void go(){if(mine!=asked || first==null)return;answer=l;if(doing==ASKED)pull();}});
        }});
    }
    private void pull(){
        if(answer==null)return;
        removeCallbacks(late);
        String no=open(answer);
        if(no!=null){hand(no);return;}
        doing=PULLS;
        follow(last);
        android.util.Log.i(tag,"on the finger "+(SystemClock.uptimeMillis()-first.getEventTime())+" ms after it came, "+(SystemClock.uptimeMillis()-last.getEventTime())+" ms after its last move");
        if(up){long ms=last.getEventTime()-first.getEventTime();MotionEvent end=last;let();settle(ms,end);}
    }
    /**
     * It was no pull: the strip steps aside and the touch starts once more, now for the window below. With the same device in it
     * the rest of the finger's way goes there by itself; a finger that is gone already gets its end, too.
     */
    private void hand(String reason){
        removeCallbacks(tired);removeCallbacks(late);doing=GIVEN;given=false;handed();
        final MotionEvent from=first;
        android.util.Log.i(tag,"goes on below at "+Math.round(from.getRawX())+","+Math.round(from.getRawY())+": "+reason);
        aside(true);removeCallbacks(rest);postDelayed(rest,500);   // back in any case, also when the new start does not come about
        final Runnable go=new Runnable(){public void run(){
            if(doing!=GIVEN || first!=from || given)return;
            given=true;
            try{
                long now=down=SystemClock.uptimeMillis();
                inject(from,MotionEvent.ACTION_DOWN,now,now);
                if(Math.abs(last.getRawX()-from.getRawX())>1 || Math.abs(last.getRawY()-from.getRawY())>1)inject(last,MotionEvent.ACTION_MOVE,now,now+8);
                if(up)postDelayed(lift,40);
            }catch(RuntimeException | LinkageError failure){failed(failure);}
            removeCallbacks(rest);postDelayed(rest,aside(answer));
        }};
        // The window manager knows of the change once the strip has been laid out again.
        getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){public boolean onPreDraw(){getViewTreeObserver().removeOnPreDrawListener(this);post(go);return true;}});
        postDelayed(go,80);
    }
    private boolean given;private long down;
    private final Runnable lift=new Runnable(){public void run(){
        if(doing!=GIVEN || !given || last==null)return;
        doing=IDLE;
        try{inject(last,MotionEvent.ACTION_UP,down,SystemClock.uptimeMillis());}catch(RuntimeException | LinkageError failure){failed(failure);}
    }};
    /** The finger's end still came here: before the new start it is kept for later, after it it has to follow at once. */
    private void ended(MotionEvent e){last=MotionEvent.obtain(e);up=true;if(given)lift.run();}
    private final Runnable rest=new Safe(){void go(){aside(false);}};
    private void aside(boolean on){
        int flags=on?p.flags|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE:p.flags&~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
        if(flags==p.flags || !added)return;
        p.flags=flags;windows.updateViewLayout(this,p);invalidate();
    }
    private static Object input;private static Method inject;
    private static void inject(MotionEvent like,int action,long down,long at){
        MotionEvent e=MotionEvent.obtain(down,at,action,like.getRawX(),like.getRawY(),like.getPressure(),like.getSize(),like.getMetaState(),
                like.getXPrecision(),like.getYPrecision(),like.getDeviceId(),0);
        e.setSource(like.getSource());
        try{
            if(inject==null){
                Class<?> c=Class.forName("android.hardware.input.InputManager");input=c.getMethod("getInstance").invoke(null);
                inject=c.getMethod("injectInputEvent",InputEvent.class,int.class);
            }
            inject.invoke(input,e,0);   // 0: does not wait
        }catch(ReflectiveOperationException failure){throw new IllegalStateException(failure);}
        finally{e.recycle();}
    }
}
