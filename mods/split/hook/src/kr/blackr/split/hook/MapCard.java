/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.SurfaceTexture;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.SystemClock;
import android.util.Log;
import android.view.InputDevice;
import android.view.MotionEvent;
import android.view.Surface;
import android.view.TextureView;
import android.view.View;
import android.view.ViewConfiguration;
import android.widget.FrameLayout;
import kr.blackr.split.core.Fonts;
import kr.blackr.split.core.MapCardRule;
import kr.blackr.split.core.NaviCardRule;


















final class MapCard extends FrameLayout implements TextureView.SurfaceTextureListener {
    static final String TAG="CustomSplitMap";
    private static final String NAVI="com.mnsoft.navi",SERVICE="com.mnsoft.navi.InterfaceService",NAME="com.mnsoft.navi.IInterfaceService";
    private static final int GIVE=22,TAKE_BACK=16,TOUCH=17,STOCK_MAP_VIEW=3;

    // ---- the one surface -------------------------------------------------------------------------------------------------
    private static MapCard owner,waiting;
    private static IBinder navi;
    private static ServiceConnection link;
    private static boolean bound;
    private static int viewBefore=-1;
    private static final Handler ui=new Handler(Looper.getMainLooper());
    /** Counts for the log and for the checks: pictures since the surface was given. */
    static int frames;

    private static void bind(Context c){
        if(bound)return;
        final Context app=c.getApplicationContext()!=null?c.getApplicationContext():c;
        link=new ServiceConnection(){
            public void onServiceConnected(ComponentName n,IBinder b){navi=b;Log.i(TAG,"navigation service connected");if(owner!=null)owner.give();}
            public void onServiceDisconnected(ComponentName n){navi=null;Log.i(TAG,"navigation service gone");if(owner!=null)owner.plain(true);}
        };
        try{

            bound=app.bindService(new Intent().setClassName(NAVI,SERVICE),link,Context.BIND_AUTO_CREATE);
            Log.i(TAG,"bind="+bound);
            if(!bound)link=null;
        }catch(RuntimeException failure){Log.w(TAG,"bind failed: "+failure);link=null;}
    }
    private static void unbind(Context c){
        if(!bound)return;
        Context app=c.getApplicationContext()!=null?c.getApplicationContext():c;
        try{app.unbindService(link);}catch(RuntimeException ignored){}
        bound=false;link=null;navi=null;
    }
    private static Object split(Context c)throws ReflectiveOperationException{
        Class<?> k=Class.forName("com.hkmc.split.manager.SplitScreenManager");
        return k.getMethod("getInstance",Context.class).invoke(null,c);
    }
    /** The stock sign "the split shows the map": the engine draws its second map only then. The value of before is kept. */
    private static boolean mapView(Context c,boolean on){
        try{
            Object m=split(c);int now=(Integer)m.getClass().getMethod("getCurrentView").invoke(m);
            if(on){
                if(now==STOCK_MAP_VIEW)return false;
                viewBefore=now;m.getClass().getMethod("setCurrentView",int.class,boolean.class).invoke(m,STOCK_MAP_VIEW,false);return true;
            }else{
                int back=viewBefore;viewBefore=-1;
                // Only our own sign is taken back: if the stock has chosen another view meanwhile, it stays.
                if(back>=0 && back!=STOCK_MAP_VIEW && now==STOCK_MAP_VIEW)m.getClass().getMethod("setCurrentView",int.class,boolean.class).invoke(m,back,false);
            }
        }catch(ReflectiveOperationException | RuntimeException | LinkageError unavailable){Log.w(TAG,"split view: "+unavailable);}
        return false;
    }
    private static boolean call(int code,Surface s){
        IBinder b=navi;if(b==null || !b.isBinderAlive())return false;
        Parcel in=Parcel.obtain(),out=Parcel.obtain();
        try{
            in.writeInterfaceToken(NAME);
            if(code==GIVE){in.writeInt(1);s.writeToParcel(in,0);in.writeInt(MapCardRule.BUFFER_W);in.writeInt(MapCardRule.BUFFER_H);}
            else in.writeString("neevc5g.theme");
            b.transact(code,in,out,0);out.readException();return true;
        }catch(Exception | LinkageError failure){Log.w(TAG,"call "+code+": "+failure);return false;}
        finally{in.recycle();out.recycle();}
    }

    // ---- one card --------------------------------------------------------------------------------------------------------
    private final TextureView map;
    private final Row row;
    private boolean light;private int color;
    private SurfaceTexture texture;private Surface surface;
    private boolean wanted,given,plain;
    private long givenAt,lastFrame;private int again;
    private Runnable open;
    private final RectF box=new RectF();
    private final Paint line=new Paint(Paint.ANTI_ALIAS_FLAG);

    /** A page of the card, or over one: the card's own frame cuts the corners. */
    MapCard(Context context,boolean light,int color){
        super(context);this.light=light;this.color=color;
        setWillNotDraw(false);
        map=new TextureView(context);map.setOpaque(true);map.setSurfaceTextureListener(this);
        addView(map,new LayoutParams(-1,-1));
        row=new Row(context);addView(row,new LayoutParams(-1,-1));
        line.setStyle(Paint.Style.STROKE);
        setBackgroundColor(0);
    }
    void colors(boolean light,int color){this.light=light;this.color=color;row.invalidate();invalidate();}
    /** What a touch does when there is no live map, or on the map itself: the navigation comes to the front. */
    void opens(Runnable open){this.open=open;}
    private boolean moved,front;
    /** The navigation's map is in front: a touch on the small map goes to the engine, else it opens the navigation. */
    void front(boolean now){front=now;}
    /** The big map is moved by hand: the engine writes the name of the car's place into the small one then. */
    void moved(boolean now){if(moved==now)return;moved=now;if(!now)row.clear();else if(live())row.read();}
    boolean live(){return owner==this && given && !plain && frames>0;}

    @Override protected void onAttachedToWindow(){super.onAttachedToWindow();look();}
    @Override protected void onDetachedFromWindow(){wanted=false;asking(false);drop();super.onDetachedFromWindow();}
    @Override protected void onWindowVisibilityChanged(int visibility){super.onWindowVisibilityChanged(visibility);look();}
    @Override protected void onVisibilityChanged(View changed,int visibility){super.onVisibilityChanged(changed,visibility);look();}
    private void look(){
        boolean seen=getWindowToken()!=null && getWindowVisibility()==VISIBLE && isShown();
        if(seen==wanted)return;
        wanted=seen;asking(seen);
        if(seen)take();else drop();
    }

    // ---- the name of the car's place --------------------------------------------------------------------------------------
    // The engine writes it into its small map only while the big one is moved, and a moment late, so the row stood empty after
    // opening. The navigation says it when asked, as the page "내비 안내" and the home's map card ask it; asked only while seen.
    private static final String INFO="com.hkmc.intent.action.Request_Info_CurrentLoc",ANSWER="com.hkmc.intent.action.Response_Info_CurrentLoc";
    private static final long ASK_MS=5000;
    /** The last one said, so that a card opened again has it at once. */
    private static String place="";
    private boolean asks;
    private void asking(boolean yes){
        if(yes==asks)return;asks=yes;ui.removeCallbacks(ask);
        try{
            if(yes){getContext().registerReceiver(said,new IntentFilter(ANSWER),null,ui);ui.post(ask);}
            else getContext().unregisterReceiver(said);
        }catch(RuntimeException e){Log.w(TAG,"place: "+e);}
    }
    private final Runnable ask=new Runnable(){public void run(){
        if(!asks)return;
        try{getContext().sendBroadcast(new Intent(INFO).setPackage(NAVI).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY));}catch(RuntimeException e){Log.w(TAG,"place: "+e);}
        ui.postDelayed(this,ASK_MS);
    }};
    private final BroadcastReceiver said=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        try{
            Object v=i.getExtras()==null?null:i.getExtras().get("address");String s=NaviCardRule.place(v==null?"":v.toString());
            if(!s.isEmpty() && !s.equals(place)){place=s;row.invalidate();}
        }catch(RuntimeException e){Log.w(TAG,"place: "+e);}
    }};
    private void take(){
        if(!isHardwareAccelerated()){Log.w(TAG,"no hardware drawing in this window: plain card");plain(false);return;}
        if(owner!=this){
            MapCard before=owner;owner=this;
            if(before!=null){Log.i(TAG,"the surface goes to the card shown last");before.lost();}
        }
        plain=false;again=0;map.setVisibility(VISIBLE);
        bind(getContext());give();
        ui.removeCallbacks(tick);ui.postDelayed(tick,1000);
    }
    /** Another card has the map now. */
    private void lost(){given=false;release();plain(false);waiting=this;}
    private void drop(){
        ui.removeCallbacks(tick);ui.removeCallbacks(later);if(waiting==this)waiting=null;
        if(owner!=this){release();return;}
        owner=null;
        if(given){call(TAKE_BACK,null);Log.i(TAG,"surface taken back, pictures "+frames);}
        given=false;release();
        final MapCard next=waiting;waiting=null;
        if(next!=null && next!=this && next.wanted){ui.post(new Runnable(){public void run(){if(next.wanted && owner==null)next.take();}});return;}
        mapView(getContext(),false);unbind(getContext());
    }
    private void release(){Surface s=surface;surface=null;if(s!=null)try{s.release();}catch(RuntimeException ignored){}}
    private void give(){
        if(owner!=this || !wanted || plain || texture==null || navi==null || given)return;

        if(mapView(getContext(),true)){ui.removeCallbacks(later);ui.postDelayed(later,MapCardRule.SIGN_MS);givenAt=SystemClock.uptimeMillis();return;}
        try{
            texture.setDefaultBufferSize(MapCardRule.BUFFER_W,MapCardRule.BUFFER_H);
            release();surface=new Surface(texture);
            given=call(GIVE,surface);
        }catch(RuntimeException | LinkageError failure){Log.w(TAG,"surface: "+failure);given=false;}
        frames=0;givenAt=lastFrame=SystemClock.uptimeMillis();
        Log.i(TAG,"surface given="+given);
        if(!given)plain(true);
    }
    private final Runnable later=new Runnable(){public void run(){give();}};
    /** The plain card: the row over the card's own colour. end: the surface is given up for good until the card is shown anew. */
    private void plain(boolean end){
        plain=true;map.setVisibility(INVISIBLE);row.clear();invalidate();
        if(end && owner==this){
            if(given)call(TAKE_BACK,null);
            given=false;release();owner=null;mapView(getContext(),false);unbind(getContext());ui.removeCallbacks(tick);
        }
    }
    /** Once a second: the engine's writing for the row; and a map that stands still for too long is asked for again, then given up. */
    private final Runnable tick=new Runnable(){public void run(){
        ui.removeCallbacks(this);
        if(owner!=MapCard.this || !wanted || plain)return;
        long now=SystemClock.uptimeMillis();
        int todo=MapCardRule.watch(given,frames,now-givenAt,now-lastFrame,again);
        if(todo==MapCardRule.AGAIN){again++;given=false;Log.i(TAG,"no picture: given again ("+again+")");give();}
        else if(todo==MapCardRule.GIVE_UP){Log.w(TAG,"no picture from the navigation: plain card, the stock is left alone");plain(true);return;}
        else if(given && frames>0)row.read();
        ui.postDelayed(this,1000);
    }};

    @Override public void onSurfaceTextureAvailable(SurfaceTexture s,int w,int h){texture=s;give();}
    @Override public void onSurfaceTextureSizeChanged(SurfaceTexture s,int w,int h){}
    @Override public boolean onSurfaceTextureDestroyed(SurfaceTexture s){
        texture=null;
        if(owner==this && given){call(TAKE_BACK,null);given=false;}
        release();return true;
    }
    private long logAt;private int logFrames;
    @Override public void onSurfaceTextureUpdated(SurfaceTexture s){
        frames++;lastFrame=SystemClock.uptimeMillis();
        if(frames==1){row.read();Log.i(TAG,"first picture after "+(lastFrame-givenAt)+" ms");}
        if(lastFrame-logAt>=5000){if(logAt!=0)Log.d(TAG,"pictures in 5 s: "+(frames-logFrames));logAt=lastFrame;logFrames=frames;}
    }

    @Override public void draw(Canvas c){
        int w=getWidth(),h=getHeight();
        if(plain || !live())c.drawColor(color);
        super.draw(c);
        // The thin dark frame of ccNC's map widget.
        if(UiColors.widgetCcnc()){
            float corner=UiColors.widgetCorner(w<500);
            line.setColor(color);line.setStrokeWidth(2);box.set(1,1,w-1,h-1);
            c.drawRoundRect(box,Math.max(0,corner-1),Math.max(0,corner-1),line);
        }
    }

    // ---- touches: a tap only, so that the card can still be pushed up and down to the next one -----------------------------
    private float downX,downY;private boolean tapping;
    @Override public boolean onTouchEvent(MotionEvent e){
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();tapping=true;return true;
            case MotionEvent.ACTION_MOVE:
                if(tapping && Math.hypot(e.getX()-downX,e.getY()-downY)>ViewConfiguration.get(getContext()).getScaledTouchSlop())tapping=false;
                return true;
            case MotionEvent.ACTION_UP:if(tapping){tapping=false;tap(e.getX(),e.getY());}return true;
            default:tapping=false;return true;
        }
    }
    private void tap(float x,float y){
        int w=getWidth(),h=getHeight();if(w<=0 || h<=0)return;
        int[] at=MapCardRule.tap(x,y,w,h,live(),front);
        if(at==null){if(open!=null)open.run();return;}
        if(!press(at[0],at[1]) && open!=null)open.run();
    }
    /** A press on the engine's own picture, where its button is (call 17). */
    private boolean press(int x,int y){
        IBinder b=navi;if(b==null)return false;
        long t=SystemClock.uptimeMillis();
        return touch(b,t,t,MotionEvent.ACTION_DOWN,x,y) && touch(b,t,t+60,MotionEvent.ACTION_UP,x,y);
    }
    private static boolean touch(IBinder b,long down,long at,int action,float x,float y){
        MotionEvent m=MotionEvent.obtain(down,at,action,x,y,0);m.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        Parcel in=Parcel.obtain(),out=Parcel.obtain();
        try{in.writeInterfaceToken(NAME);in.writeInt(1);m.writeToParcel(in,0);b.transact(TOUCH,in,out,0);out.readException();return true;}
        catch(Exception | LinkageError failure){Log.w(TAG,"touch: "+failure);return false;}
        finally{in.recycle();out.recycle();m.recycle();}
    }

    // ---- ccNC's row and the engine's writing -------------------------------------------------------------------------------
    private final class Row extends View {
        private final Paint fill=new Paint(Paint.ANTI_ALIAS_FLAG),ink=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
        private final Path shape=new Path();private final RectF r=new RectF();
        private Bitmap shot,name;
        Row(Context c){
            super(c);
            Typeface f;try{f=Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf");}catch(RuntimeException missing){f=Typeface.DEFAULT;}
            ink.setTypeface(Fonts.regular(f));ink.setTextAlign(Paint.Align.CENTER);
        }
        void clear(){name=null;invalidate();}
        /** The engine's picture, read once: the tile with the name, which is there only while the big map is moved. */
        void read(){
            if(!moved || !live()){if(name!=null)clear();return;}
            try{
                if(shot==null)shot=Bitmap.createBitmap(MapCardRule.BUFFER_W,MapCardRule.BUFFER_H,Bitmap.Config.ARGB_8888);
                map.getBitmap(shot);
                int[] n=MapCardRule.NAME;
                int[] px=new int[(n[2]-n[0])*(n[3]-n[1])];
                shot.getPixels(px,0,n[2]-n[0],n[0],n[1],n[2]-n[0],n[3]-n[1]);
                MapCardRule.Writing a=MapCardRule.writing(px,n[2]-n[0],n[3]-n[1]);
                name=a==null?null:mask(a);
                invalidate();
            }catch(RuntimeException | OutOfMemoryError failure){Log.w(TAG,"row: "+failure);}
        }
        private Bitmap mask(MapCardRule.Writing w){
            int[] argb=new int[w.alpha.length];
            for(int i=0;i<argb.length;i++)argb[i]=(w.alpha[i]&255)<<24;
            return Bitmap.createBitmap(argb,w.width,w.height,Bitmap.Config.ARGB_8888).extractAlpha();
        }
        @Override protected void onDraw(Canvas c){
            int w=getWidth(),h=getHeight();float k=h/(float)MapCardRule.CARD_H;
            float top=h-MapCardRule.ROW*k;
            fill.setColor(color);c.drawRect(0,top,w,h,fill);
            int text=UiColors.ink(color);

            float ax=35*k,ay=top+MapCardRule.ROW*k/2;
            shape.reset();shape.moveTo(ax,ay-14*k);shape.lineTo(ax+13*k,ay+13*k);shape.lineTo(ax,ay+6.5f*k);shape.lineTo(ax-13*k,ay+13*k);shape.close();
            fill.setColor(text);c.drawPath(shape,fill);
            // The charger search: a lighter square with round corners, 50 x 50, 8 from the right end.
            float bx=w-MapCardRule.BUTTON_RIGHT*k,by=ay;
            r.set(bx-MapCardRule.BUTTON*k,by-MapCardRule.BUTTON*k/2,bx,by+MapCardRule.BUTTON*k/2);
            fill.setColor(lighter(color));c.drawRoundRect(r,8*k,8*k,fill);
            plug(c,r.centerX(),r.centerY(),k,text,lighter(color));
            // The name, in the middle of what is left.
            if(!place.isEmpty()){
                float left=58*k,right=r.left-8*k,size=MapCardRule.PLACE_SIZE*k;ink.setTextSize(size);
                float wide=ink.measureText(place);if(wide>right-left)ink.setTextSize(size*(right-left)/wide);
                ink.setColor(text);c.drawText(place,(left+right)/2,ay-(ink.ascent()+ink.descent())/2,ink);
            }else if(name!=null && !plain){
                float z=MapCardRule.NAME_ZOOM*k,nw=name.getWidth()*z,nh=name.getHeight()*z;
                float left=58*k,right=r.left-8*k,room=right-left;
                if(nw>room){nh*=room/nw;nw=room;}
                float cx=(left+right)/2;
                ink.setColor(text);r.set(cx-nw/2,ay-nh/2,cx+nw/2,ay+nh/2);c.drawBitmap(name,null,r,ink);
            }
        }
        private int lighter(int base){
            int a=UiColors.ink(base)==0xffffffff?38:-26;
            return 0xff000000|clamp(((base>>16)&255)+a)<<16|clamp(((base>>8)&255)+a)<<8|clamp((base&255)+a);
        }
        private int clamp(int v){return v<0?0:v>255?255:v;}
        /** A plug with the lightning in it and a small magnifying glass at its lower right. */
        private void plug(Canvas c,float x,float y,float k,int text,int back){
            fill.setColor(text);
            // two pins
            c.drawRect(x-9*k,y-15*k,x-6*k,y-8*k,fill);c.drawRect(x+1*k,y-15*k,x+4*k,y-8*k,fill);
            // body
            shape.reset();shape.moveTo(x-13*k,y-8*k);shape.lineTo(x+8*k,y-8*k);shape.lineTo(x+8*k,y+1*k);
            shape.quadTo(x+8*k,y+8*k,x+1*k,y+9*k);shape.lineTo(x+1*k,y+15*k);shape.lineTo(x-6*k,y+15*k);shape.lineTo(x-6*k,y+9*k);
            shape.quadTo(x-13*k,y+8*k,x-13*k,y+1*k);shape.close();c.drawPath(shape,fill);
            // lightning, in the button's colour
            fill.setColor(back);
            shape.reset();shape.moveTo(x-1*k,y-6*k);shape.lineTo(x-7*k,y+2*k);shape.lineTo(x-3.5f*k,y+2*k);shape.lineTo(x-5*k,y+8*k);
            shape.lineTo(x+2*k,y-0.5f*k);shape.lineTo(x-1.5f*k,y-0.5f*k);shape.close();c.drawPath(shape,fill);
            // magnifying glass
            c.drawCircle(x+9*k,y+8*k,7.5f*k,fill);
            Paint p=line;int was=p.getColor();float sw=p.getStrokeWidth();
            p.setColor(text);p.setStrokeWidth(2.2f*k);c.drawCircle(x+9*k,y+8*k,4.2f*k,p);
            p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x+12.2f*k,y+11.2f*k,x+15.5f*k,y+14.5f*k,p);p.setStrokeCap(Paint.Cap.BUTT);
            p.setColor(was);p.setStrokeWidth(sw);
        }
    }
}
