/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Canvas;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.SystemClock;
import android.util.Log;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import kr.blackr.split.core.Fonts;
import kr.blackr.split.core.NaviCardRule;
import kr.blackr.split.hook.HomeTurns.Turn;

/**
 * The page "내비 안내" of the split widget: the navigation's guidance while another program or the home is in front
 * (what it shows and when: {@link NaviCardRule}). It asks the navigation only while it is seen, the same questions the home's
 * map card asks: where the car is and the way's end (the stock answers of Request_Info_CurrentLoc / _Destination), and the
 * turns it tells the instrument cluster (HomeTurnRelay, NaviCardRelay). Nothing is reckoned here: a value the navigation does
 * not give is not shown. The signs are drawn (the home card's: CcncHomeArt); a touch brings the navigation to the front.
 * The picture itself: {@link NaviCardArt}. UI thread.
 */
final class NaviCard extends View {
    static final String TAG="CustomSplitNavi";
    private static final String NAVI=HomeTurnRelay.NAVI,INFO="com.hkmc.intent.action.Request_Info_",ANSWER="com.hkmc.intent.action.Response_Info_";
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final NaviCardArt art;
    private int color;
    private boolean seen,front,guiding;
    private String address="",destination="",rest="",arrival="",crossing="";
    private Turn now,next;
    private long nowAt,nextAt,crossingAt;
    private Runnable open;

    NaviCard(Context context,int color){
        super(context);this.color=color;
        Typeface r,b;
        try{r=Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf");}catch(RuntimeException missing){r=Typeface.DEFAULT;}
        try{b=Typeface.createFromFile("/system/fonts/Mobis-Bold.ttf");}catch(RuntimeException missing){b=Typeface.DEFAULT_BOLD;}
        art=new NaviCardArt(Fonts.regular(r),Fonts.semibold(b));
    }
    void colors(int color){this.color=color;invalidate();}
    void opens(Runnable open){this.open=open;}
    /** The navigation's own map is in front: its turn boxes stand beside the card. */
    void front(boolean yes){if(front!=yes){front=yes;invalidate();}}

    // ---- seen or not: asking only while seen ----
    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();look();}
    @Override protected void onDetachedFromWindow(){look(false);super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);look();}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);look();}
    private void look(){look(getWindowToken()!=null && getWindowVisibility()==VISIBLE && isShown());}
    private void look(boolean yes){
        if(yes==seen)return;
        seen=yes;ui.removeCallbacks(ask);
        try{
            if(yes){
                IntentFilter f=new IntentFilter(ANSWER+"CurrentLoc");f.addAction(ANSWER+"Destination");
                getContext().registerReceiver(answers,f,null,ui);ui.post(ask);
            }else getContext().unregisterReceiver(answers);
        }catch(RuntimeException e){Log.w(TAG,"answers: "+e);}
    }
    private final Runnable ask=new Runnable(){@Override public void run(){
        if(!seen)return;
        try{
            Context c=getContext();
            for(String what:new String[]{"CurrentLoc","Destination"})c.sendBroadcast(new Intent(INFO+what).setPackage(NAVI).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY));
            Bundle to=new Bundle();to.putBinder(HomeTurnRelay.TO,turns.getBinder());
            c.sendBroadcast(new Intent(HomeTurnRelay.ASK).setPackage(NAVI).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY).putExtras(to));
        }catch(RuntimeException e){Log.w(TAG,"ask: "+e);}
        invalidate();   // a turn that is told no more grows old
        ui.postDelayed(this,HomeTurnRelay.ASK_MS);
    }};
    private final BroadcastReceiver answers=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        try{
            if(i.getAction().endsWith("CurrentLoc")){
                String s=string(i,"address");if(!s.isEmpty()&&!s.equals(address)){address=s;invalidate();}
                return;
            }
            Bundle b=i.getExtras();boolean on=b!=null&&b.getInt("has_dest",0)!=0;
            String d="",r="",a="";
            if(on){d=string(i,"poi");if(d.isEmpty())d=string(i,"address");r=NaviCardRule.rest(string(i,"remain_dist"));a=CcncHomePage.hour(string(i,"arrival_time"));}
            if(on==guiding&&d.equals(destination)&&r.equals(rest)&&a.equals(arrival))return;
            if(on!=guiding)Log.i(TAG,on?"a way is led":"no way");
            if(!on){now=null;next=null;crossing="";nowAt=nextAt=crossingAt=0;}
            guiding=on;destination=d;rest=r;arrival=a;invalidate();
        }catch(RuntimeException e){Log.w(TAG,"answer: "+e);}
    }};
    private static String string(Intent i,String key){Object v=i.getExtras()==null?null:i.getExtras().get(key);return v==null?"":v.toString().trim();}
    private final Messenger turns=new Messenger(new Handler(Looper.getMainLooper()){@Override public void handleMessage(Message m){
        try{
            Bundle d=m.getData();long at=d.getLong("at");
            if(m.what==NaviCardRelay.NAME){crossing=NaviCardRule.crossing(d.getString("name"));crossingAt=at;invalidate();return;}
            String n=d.getString("number"),u=d.getString("unit");
            Turn t=n==null||u==null?null:new Turn(d.getFloat("direction"),n,u);
            if(m.what==HomeTurns.NOW){now=t;nowAt=at;}else if(m.what==HomeTurns.NEXT){next=t;nextAt=at;}else return;
            invalidate();
        }catch(RuntimeException e){Log.w(TAG,"turn: "+e);}
    }});

    // ---- a touch: the navigation ----
    private float downX,downY;private boolean tapping;
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();tapping=true;return true;
            case MotionEvent.ACTION_MOVE:if(tapping && Math.hypot(e.getX()-downX,e.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())tapping=false;return true;
            case MotionEvent.ACTION_UP:if(tapping){tapping=false;if(open!=null)open.run();}return true;
            default:tapping=false;return true;
        }
    }

    @Override protected void onDraw(Canvas c){
        int w=getWidth(),h=getHeight();if(w<=0||h<=0)return;
        long t=SystemClock.elapsedRealtime();
        Turn a=guiding&&NaviCardRule.fresh(nowAt,t)?now:null,b=a!=null&&NaviCardRule.fresh(nextAt,t)?next:null;
        art.draw(c,w,h,color,NaviCardRule.view(guiding,a!=null,front),a,b,NaviCardRule.fresh(crossingAt,t)?crossing:"",address,destination,rest,arrival);
    }
}
