/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

/**
 * The climate screen as a view that covers the stock page (ClimatePage draws and decides). It takes every touch.
 * Where the window does not begin at the top of the screen, the status bar is there and the page is drawn below it.
 */
public final class ClimatePageView extends FrameLayout implements ClimatePage.Host {
    public interface Owner { void back(); void menu(); void giveUp(String why); }
    private static final int WIDTH=1920,HEIGHT=720,STATUS=90,TURN_MS=1000,FRAME_MS=40;
    /** The arrows of the air cleaning turn here, 25 pictures a second, without the rest being drawn again. */
    private final class Air extends View {
        Air(Context c){super(c);}
        @Override protected void onDraw(Canvas c){
            if(page==null)return;
            try{
                int save=c.save();c.translate(-1607,-244);page.drawAir(c,SystemClock.uptimeMillis()%TURN_MS*360f/TURN_MS);c.restoreToCount(save);
                main.removeCallbacks(turn);if(page.turning()&&shown)main.postDelayed(turn,FRAME_MS);
            }catch(Throwable failure){broken("draw");}
        }
    }
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Runnable turn=new Runnable(){public void run(){air.invalidate();}};
    private final ClimatePage.Car car;private final Owner owner;private final boolean forced,rounded;private final Air air;
    private ClimatePage page;private boolean strip,shown=true;private int top;
    /** strip: leave the place of the status bar free even where it could be ours. */
    public ClimatePageView(Context context,ClimatePage.Car car,Owner owner,boolean strip,boolean rounded){
        super(context);this.car=car;this.owner=owner;forced=strip;this.strip=strip;this.rounded=rounded;
        setWillNotDraw(false);setClickable(true);setSoundEffectsEnabled(true);
        air=new Air(context);LayoutParams at=new LayoutParams(120,85);at.leftMargin=1607;at.topMargin=244;addView(air,at);
        page=new ClimatePage(this,car,strip,rounded);
    }
    /** The car has something new, or may have. False when the stock page has to take over. */
    public boolean refresh(){
        ClimatePage p=page;boolean ok=p!=null&&p.refresh();
        // Another reading while the arrows stand or turn: that button is drawn by itself.
        if(ok)air.invalidate();
        return ok;
    }
    /** In front or not: nothing is held and nothing turns behind another screen. */
    public void show(boolean on){shown=on;if(page!=null)page.pause();if(on)refresh();}
    public void pause(){if(page!=null)page.pause();}
    public void stop(){shown=false;main.removeCallbacks(turn);ClimatePage p=page;page=null;if(p!=null)p.stop();}
    public boolean belowStatusBar(){return strip;}

    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){
        super.onLayout(changed,l,t,r,b);
        if(page==null)return;
        int[] at=new int[2];getLocationOnScreen(at);
        if(at[0]!=0||r-l<WIDTH||at[1]<0||at[1]>STATUS||at[1]+(b-t)<HEIGHT){broken("size");return;}
        boolean below=forced||at[1]>0;top=at[1];
        LayoutParams p=(LayoutParams)air.getLayoutParams();
        if(p.topMargin!=244-top){p.topMargin=244-top;main.post(new Runnable(){public void run(){air.requestLayout();}});}
        if(below!=strip){strip=below;ClimatePage old=page;page=new ClimatePage(this,car,strip,rounded);old.stop();main.post(new Runnable(){public void run(){refresh();}});}
    }
    /** Not from the middle of a drawing or a layout. The climate program itself must never end because of this page. */
    private void broken(final String why){main.post(new Runnable(){public void run(){if(page!=null)giveUp(why);}});}
    @Override protected void onDraw(Canvas c){
        if(page==null)return;
        try{int save=c.save();c.translate(0,-top);page.draw(c);c.restoreToCount(save);}catch(Throwable failure){broken("draw");}
    }
    @Override protected void dispatchDraw(Canvas c){
        super.dispatchDraw(c);
        if(page==null)return;
        try{int save=c.save();c.translate(0,-top);page.drawChooser(c);c.restoreToCount(save);}catch(Throwable failure){broken("draw");}
    }
    @Override public boolean onInterceptTouchEvent(MotionEvent e){return true;}
    @Override public boolean onTouchEvent(MotionEvent e){
        ClimatePage p=page;if(p==null)return true;
        float x=e.getX(),y=e.getY()+top;
        try{switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:p.down(x,y);break;
            case MotionEvent.ACTION_MOVE:p.move(x,y);break;
            case MotionEvent.ACTION_UP:p.up(x,y);break;
            case MotionEvent.ACTION_CANCEL:p.cancel();break;
            // A second finger means nothing here, and the first one going away before it ends what it held.
            case MotionEvent.ACTION_POINTER_UP:if(e.getActionIndex()==0)p.cancel();break;
            default:
        }}catch(Throwable failure){broken("touch");}
        return true;
    }
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(!focus)pause();}
    @Override protected void onDetachedFromWindow(){pause();super.onDetachedFromWindow();}

    @Override public void redraw(){invalidate();air.invalidate();}
    @Override public void redrawAir(){air.invalidate();}
    @Override public void later(Runnable work,long ms){main.postDelayed(work,ms);}
    @Override public void never(Runnable work){main.removeCallbacks(work);}
    @Override public long now(){return SystemClock.elapsedRealtime();}
    @Override public void click(){playSoundEffect(SoundEffectConstants.CLICK);}
    @Override public void back(){owner.back();}
    @Override public void menu(){owner.menu();}
    @Override public void giveUp(String why){owner.giveUp(why);}
    /** The whole of the stock page's place. */
    public static ViewGroup.LayoutParams whole(){return new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.MATCH_PARENT);}
}
