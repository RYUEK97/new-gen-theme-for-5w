/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;
import android.util.Log;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.SoundEffectConstants;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.Scroller;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;










final class CcncHomeTiles extends View {
    interface Host {void tilesFailed(Throwable why);void tilesOrdered(String order);}
    /** Our N page, as the app drawer starts it (the settings app turns this name on with the N page). */
    static final String N_PACKAGE="kr.blackr.customsplit",N_SCREEN="kr.blackr.split.perf.Launcher";
    private static final int WIDE=1920,FIRST=44,STEP=308,TILE=292,TOP=CcncHomePage.TOP,SPLIT=CcncHomePage.SPLIT,BOTTOM=CcncHomePage.BOTTOM,ROUND=CcncHomePage.ROUND;
    private static final int OWN=1;
    /** The page last shown, for a home screen that is made anew while one is away. */
    private static int kept;

    private final Activity activity;private final CcncHomePage page;private final ViewGroup space;private final Host host;
    private final Scroller glide;private final Paint pen=CcncHomeArt.fill(0xff000000);
    private boolean on,quick,n,mediaHome,broken;
    /** The cards in their order, and the place of each (page * 6 + column). */
    private int[] at=new int[0];
    private List<HomeTiles.Tile> tiles=Collections.<HomeTiles.Tile>emptyList();private List<View> icons=new ArrayList<View>();private String seen="";
    private final SparseArray<Bitmap> signs=new SparseArray<Bitmap>();private final Map<View,Bitmap> pictures=new IdentityHashMap<View,Bitmap>();
    private Bitmap[] corners;private Bitmap cornersOf;
    /** How far the row of pages is moved to the left. */
    private float sx=kept*WIDE,startSx;
    /** The stock's pages have been drawn once: where they stand is where the home screen is. */
    private boolean laidOut;
    private long backAt;
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){super.onLayout(changed,l,t,r,b);post(new Runnable(){@Override public void run(){laidOut=true;}});}

    /** Lifted: 320 x 626 where a tile is 292 x 570, half clear while it is carried, whole again when it is let go. */
    private static final float LIFT=320f/292;private static final int CARRIED=150,HOLD=500,SETTLE=220,EDGE=90,FINGER=70,TURN=600;
    private String order="";private List<HomeTiles.Tile> plain=Collections.<HomeTiles.Tile>emptyList();private List<HomeTiles.Icon> known=new ArrayList<HomeTiles.Icon>();
    /** The lifted tile and the place it would take now; -1: none. */
    private int lift=-1,goal;private Bitmap lifted;private float liftX,grab,fromX;private int liftWide=TILE;private int[] then;private long letGo;private float[] shown=new float[0];private long drawn;
    private final Runnable press=new Runnable(){@Override public void run(){try{lift();}catch(Throwable t){fail(t);}}};
    private final Runnable turn=new Runnable(){@Override public void run(){
        if(lift<0||letGo!=0)return;
        try{
            int to=leaf()+rim;
            if(rim==0||to<0||to>=pages())return;
            kept=to;glide.startScroll(Math.round(sx),0,kept*WIDE-Math.round(sx),0,300);
            invalidate();postDelayed(this,TURN+300);
        }catch(Throwable t){fail(t);}
    }};
    /** At which side the lifted tile is held against the screen's end: -1, 0, 1. moved: it has been carried at all. */
    private int rim;private boolean moved;
    /** The order the settings keep; empty: none. */
    void order(String saved){
        if(saved==null)saved="";
        if(saved.equals(order))return;
        order=saved;if(lift<0){put(HomeOrder.apply(plain,known,order));pictures.clear();invalidate();page.invalidate();}
    }
    private void put(List<HomeTiles.Tile> cards){tiles=cards;at=HomeOrder.places(cards);}
    /** Where a place begins along the whole row of pages. */
    private static int spot(int place){return FIRST+HomeOrder.column(place)*STEP+HomeOrder.leaf(place)*WIDE;}
    private int wide(int i){return CcncHomePage.width(tiles.get(i).kind);}
    private static boolean isWide(int kind){return kind==HomeTiles.MAP||kind==HomeTiles.MEDIA;}
    private int moved(){return Math.round(sx);}
    private int leaf(){return Math.max(0,Math.min(pages()-1,Math.round(sx/WIDE)));}
    private boolean stands(){return Math.abs(moved()-leaf()*WIDE)<=1;}
    private void lift(){
        if(down==0||mode!=0||lift>=0||!stands())return;
        int i=down-1,w=i<tiles.size()?wide(i):0;down=0;page.finger(0);if(w==0)return;
        Bitmap b=Bitmap.createBitmap(w,BOTTOM-TOP,Bitmap.Config.ARGB_8888);Canvas c=new Canvas(b);
        int l=spot(at[i])-moved();c.translate(-l,-TOP);tile(c,i,l,null,0,2);c.translate(l,TOP);
        // round corners, with the line along them
        Paint cut=CcncHomeArt.fill(0);cut.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
        android.graphics.Path out=new android.graphics.Path();out.setFillType(android.graphics.Path.FillType.EVEN_ODD);
        android.graphics.RectF all=new android.graphics.RectF(0,0,w,BOTTOM-TOP);out.addRect(all,android.graphics.Path.Direction.CW);out.addRoundRect(all,ROUND,ROUND,android.graphics.Path.Direction.CW);
        c.drawPath(out,cut);Paint line=CcncHomeArt.line(CcncHomeArt.EDGE,1);all.inset(.5f,.5f);
        for(int k=0;k<4;k++){
            int x=(k&1)==0?0:w-ROUND,y=(k&2)==0?0:BOTTOM-TOP-ROUND,save=c.save();
            c.clipRect(x,y,x+ROUND,y+ROUND);c.drawRoundRect(all,ROUND-.5f,ROUND-.5f,line);c.restoreToCount(save);
        }
        lifted=b;lift=i;goal=i;then=at;liftWide=w;letGo=0;grab=downX-l;liftX=l;rim=0;moved=false;
        shown=new float[tiles.size()];for(int k=0;k<shown.length;k++)shown[k]=spot(at[k]);
        drawn=SystemClock.uptimeMillis();
        Log.i(CcncHome.TAG,"tile lifted "+tiles.get(i));invalidate();
    }
    private void carry(float x){
        liftX=x-grab;aim();moved|=Math.abs(x-downX)>30;
        // The finger at the end of the screen is enough, wherever the tile was taken hold of; and it need not be quite still.
        float middle=liftX+liftWide/2f;int now=!moved?0:x>WIDE-FINGER||middle>WIDE-EDGE?1:x<FINGER||middle<EDGE?-1:0;
        if(now!=rim){rim=now;removeCallbacks(turn);if(rim!=0)postDelayed(turn,TURN);}
        invalidate();
    }
    /** The place under the lifted tile, once the page stands still. */
    private void aim(){
        if(!stands())return;
        int now=HomeOrder.goal(tiles,lift,leaf(),(liftX-FIRST)/STEP);if(now!=goal){goal=now;then=HomeOrder.places(tiles,lift,goal);}
    }
    /** The finger is gone: the tile sinks into its new place, then the order is the new one. */
    private void drop(){
        removeCallbacks(turn);glide.abortAnimation();
        kept=leaf();if(sx!=kept*WIDE)glide.startScroll(Math.round(sx),0,kept*WIDE-Math.round(sx),0,150);
        goal=HomeOrder.goal(tiles,lift,kept,(liftX-FIRST)/STEP);then=HomeOrder.places(tiles,lift,goal);rim=0;
        letGo=SystemClock.uptimeMillis();fromX=liftX;invalidate();
    }
    private void settle(){
        int from=lift,to=goal;lift=-1;lifted=null;letGo=0;page.invalidate();
        if(from==to||from<0||from>=tiles.size())return;
        String saved=HomeOrder.moved(tiles,known,from,to,order);
        List<HomeTiles.Tile> now=new ArrayList<HomeTiles.Tile>(tiles);now.add(to,now.remove(from));put(now);order=saved;pictures.clear();page.invalidate();
        Log.i(CcncHome.TAG,"tile "+from+" to "+to);host.tilesOrdered(saved);
    }
    /** Before every picture while a card is lifted: the others close up and make room. */
    private void make(){
        long now=SystemClock.uptimeMillis();float step=Math.min(1,(now-drawn)/90f);drawn=now;boolean moving=letGo!=0;
        if(letGo==0)aim();else if(now-letGo>=SETTLE){settle();invalidate();return;}
        for(int i=0;i<shown.length;i++){
            if(i==lift)continue;
            float want=spot(then[i]),d=want-shown[i];
            if(Math.abs(d)<1)shown[i]=want;else{shown[i]+=d*step;moving=true;}
        }
        if(moving)invalidate();
    }
    /** The lifted card above all the others, and the empty, darker place it would take. */
    private void lifting(Canvas c){
        int g=then[lift],gl=spot(g)-moved(),w=liftWide;
        if(gl<WIDE&&gl+w>0){
            boolean still=corners!=null&&stands();int left=HomeOrder.column(g)*4,right=(HomeOrder.column(g)+HomeOrder.span(tiles.get(lift).kind)-1)*4;
            page.empty(c,gl,gl+w,still?corners:null,left,right);
        }
        others(c);
        float x=liftX,k=LIFT;int alpha=CARRIED;
        if(letGo!=0){
            float t=Math.min(1,(SystemClock.uptimeMillis()-letGo)/(float)SETTLE),e=1-(1-t)*(1-t);
            x=fromX+(gl-fromX)*e;k=LIFT+(1-LIFT)*e;alpha=255;
        }
        if(lifted!=null){
            float h=(BOTTOM-TOP)*k,cx=x+w/2f,cy=(TOP+BOTTOM)/2f;
            pen.setAlpha(alpha);pen.setFilterBitmap(true);c.drawBitmap(lifted,null,new android.graphics.RectF(cx-w*k/2,cy-h/2,cx+w*k/2,cy+h/2),pen);pen.setAlpha(255);
        }
    }
    /** Where a card is drawn on the screen now. */
    private int left(int i){return Math.round(lift>=0&&i<shown.length?shown[i]:spot(at[i]))-moved();}
    private void others(Canvas c){
        for(int i=0;i<tiles.size();i++){
            if(i==lift)continue;
            int l=left(i);if(l>=WIDE||l+wide(i)<=0)continue;
            int place=lift>=0?then[i]:at[i];boolean still=l==FIRST+HomeOrder.column(place)*STEP;
            tile(c,i,l,still?corners:null,HomeOrder.column(place)*4,page.window()?1:0);
        }
    }

    private int down,part,top,mode;private float downX,downY;private long downAt;private VelocityTracker speed;

    CcncHomeTiles(Activity activity,CcncHomePage page,ViewGroup space,Host host){
        super(activity);
        this.activity=activity;this.page=page;this.space=space;this.host=host;glide=new Scroller(activity);page.third=this;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    private void fail(Throwable t){if(!broken){broken=true;host.tilesFailed(t);}}
    /** How many pages there are; 0: the plain first page and the stock's pages of icons are shown (tiles not wanted, or no icon known yet). */
    int pages(){return broken||!on||tiles.size()<=FIXED?0:HomeOrder.pages(at);}
    boolean shown(){return pages()>0;}
    /** Another page than the first one is on the screen. */
    boolean later(){return pages()>0&&sx>WIDE/2;}
    /** The map, the media and the phone: there without any icon of the stock's. */
    private static final int FIXED=3;
    void set(boolean on,boolean quick,boolean n,boolean mediaHome){
        if(on==this.on&&quick==this.quick&&n==this.n&&mediaHome==this.mediaHome)return;
        this.on=on;this.quick=quick;this.n=n;this.mediaHome=mediaHome;seen="";tick();sync();invalidate();
    }

    // ---- what the stock shows ----
    /** Once a second while the home is on the screen: the stock's icons may have changed (another order, a phone that came). */
    void tick(){
        if(broken||!on)return;
        try{
            scan();
            invalidate();   // the clock
        }catch(Throwable t){fail(t);}
    }
    private static final class Found {View view;int at;String pack,screen,name;int color;}
    private void scan(){
        List<Found> found=new ArrayList<Found>();
        for(int p=1;p<space.getChildCount();p++)collect(space.getChildAt(p),found,p,0,0);
        Collections.sort(found,new Comparator<Found>(){@Override public int compare(Found a,Found b){return a.at-b.at;}});
        int lightest=0;for(Found f:found)lightest=Math.max(lightest,light(f.color));
        StringBuilder word=new StringBuilder();List<HomeTiles.Icon> list=new ArrayList<HomeTiles.Icon>();List<View> views=new ArrayList<View>();
        for(Found f:found){
            boolean dim=light(f.color)*10<lightest*7;
            list.add(new HomeTiles.Icon(f.pack,f.screen,f.name,dim));views.add(f.view);
            word.append(f.pack).append('/').append(f.screen).append('/').append(f.name).append(dim?"-":"+").append(System.identityHashCode(f.view)).append('\n');
        }
        String now=word.toString();if(now.equals(seen))return;
        seen=now;icons=views;known=list;plain=new ArrayList<HomeTiles.Tile>();plain.add(new HomeTiles.Tile(HomeTiles.MAP,"지도",false,-1));plain.add(new HomeTiles.Tile(HomeTiles.MEDIA,"미디어",false,-1));plain.add(new HomeTiles.Tile(HomeTiles.PHONE,"전화",false,-1));plain.addAll(HomeTiles.tiles(list,quick,n,mediaHome));
        project();
        put(HomeOrder.apply(plain,list,order));pictures.clear();lift=-1;lifted=null;letGo=0;page.invalidate();removeCallbacks(press);removeCallbacks(turn);
        Log.i(CcncHome.TAG,"tiles "+tiles.size()+" of "+list.size()+" icons: "+tiles);
        float most=Math.max(0,(pages()-1)*WIDE);if(pages()>0&&sx>most){sx=most;kept=pages()-1;}
        invalidate();
    }
    /** The stock's own names for a phone that is projected (its icon then has one of them). */
    private String carplay,auto;
    private String stock(String id,String other){int n=activity.getResources().getIdentifier(id,"string",CcncHome.PACKAGE);return n==0?other:activity.getString(n).trim();}
    private void project(){
        if(carplay==null){carplay=stock("dipo_button","Apple CarPlay");auto=stock("gpm_button","Android Auto");}
        int what=HomeTiles.NONE;for(HomeTiles.Tile t:plain)what=Math.max(what,HomeTiles.projected(t,carplay,auto));
        page.projected(what);
    }
    private static int light(int color){return (color>>>24)*((color>>16&255)*299+(color>>8&255)*587+(color&255)*114)/255000;}
    /** An icon of the stock: a part that can be seen, with the stock's word about it and a name written in it. */
    private void collect(View v,List<Found> found,int page,int x,int y){
        if(v.getVisibility()!=VISIBLE||!(v instanceof ViewGroup))return;
        ViewGroup g=(ViewGroup)v;x+=v.getLeft();y+=v.getTop();
        TextView name=name(g);Object tag=name==null?null:v.getTag();   // (a page of the stock's answers getTag in its own way: never asked)
        if(tag!=null){
            String word=String.valueOf(tag);int cut=word.indexOf('/'),end=word.indexOf('[');
            if(cut>0){
                Found f=new Found();f.view=v;f.at=page*1000000+(y/60)*10000+x;f.name=name.getText().toString().trim();f.color=name.getCurrentTextColor();
                f.pack=word.substring(0,cut);f.screen=word.substring(cut+1,end>cut?end:word.length());
                found.add(f);return;
            }
        }
        for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),found,page,x,y);
    }
    private static TextView name(ViewGroup g){
        for(int i=0;i<g.getChildCount();i++){
            View c=g.getChildAt(i);
            if(c instanceof TextView&&((TextView)c).getText()!=null&&((TextView)c).getText().length()>0)return (TextView)c;
        }
        return null;
    }
    private static ImageView picture(View v){
        if(v instanceof ImageView)return (ImageView)v;
        if(v instanceof ViewGroup)for(int i=0;i<((ViewGroup)v).getChildCount();i++){ImageView p=picture(((ViewGroup)v).getChildAt(i));if(p!=null)return p;}
        return null;
    }

    // ---- with the stock's pages ----

    boolean sync(){
        if(broken)return false;
        if(pages()==0){page.mapTo(0);return false;}
        boolean put=false;
        // The stock opens its home at a later page of its own, or goes there: back to its first, where the live map is
        if(laidOut&&space.getScrollX()!=0&&SystemClock.uptimeMillis()-backAt>300){
            backAt=SystemClock.uptimeMillis();put=true;
            try{for(int i=0;i<8&&space.getScrollX()>0;i++){swipe();arrive();}}catch(IllegalAccessException e){throw new IllegalStateException(e);}
        }
        if(glide.computeScrollOffset()){sx=glide.getCurrX();invalidate();}
        page.moving=lift<0&&(mode==OWN||!glide.isFinished());
        if(lift>=0)make();
        for(int i=0;i<tiles.size();i++)if(tiles.get(i).kind==HomeTiles.MAP)page.mapTo((i==lift?spot(at[i])-moved():left(i))-CcncHomePage.CARDS[0][0]);
        return put;
    }
    private void stock(int action,float x,float y,long at){
        MotionEvent e=MotionEvent.obtain(downAt,at,action,x,y,0);
        try{space.onTouchEvent(e);}finally{e.recycle();}
    }
    /** A quick swipe to the right, given to the stock's pages alone (never to its icons): one page back. */
    private void swipe(){
        long was=downAt;downAt=SystemClock.uptimeMillis();
        stock(MotionEvent.ACTION_DOWN,600,400,downAt);stock(MotionEvent.ACTION_MOVE,700,400,downAt+10);stock(MotionEvent.ACTION_MOVE,800,400,downAt+20);stock(MotionEvent.ACTION_UP,800,400,downAt+30);
        downAt=was;
    }
    /** The home key: always the first page. hidden: the home was not on the screen, so there is nothing to see moving. */
    void home(boolean hidden){
        if(broken||pages()==0)return;
        removeCallbacks(press);removeCallbacks(turn);
        if(lift>=0){lift=-1;lifted=null;letGo=0;}
        page.finger(0);down=0;part=0;top=0;mode=0;glide.abortAnimation();kept=0;
        if(hidden)sx=0;else if(sx!=0){page.ready();glide.startScroll(Math.round(sx),0,-Math.round(sx),0,300);}
        invalidate();
    }
    /** The stock's glide to a page ends at once. */
    private void arrive() throws IllegalAccessException{
        for(Class<?> k=space.getClass();k!=null&&k!=ViewGroup.class;k=k.getSuperclass())for(java.lang.reflect.Field f:k.getDeclaredFields()){
            if(f.getType()!=Scroller.class&&f.getType()!=android.widget.OverScroller.class)continue;
            f.setAccessible(true);Object s=f.get(space);
            if(s instanceof Scroller)((Scroller)s).abortAnimation();else if(s instanceof android.widget.OverScroller)((android.widget.OverScroller)s).abortAnimation();
        }
        space.computeScroll();
    }

    // ---- drawing ----
    @Override protected void onDraw(Canvas c){
        if(broken||getWidth()==0||pages()==0)return;
        int save=c.save();
        try{
            page.top(c);page.ground(c,0,BOTTOM,WIDE,720);page.marks(c,pages(),leaf());
            // the ground, but for the window to the live map
            int l=WIDE,r=WIDE;
            if(page.window())for(int i=0;i<tiles.size();i++)if(i!=lift&&tiles.get(i).kind==HomeTiles.MAP){l=Math.max(0,Math.min(WIDE,left(i)));r=Math.max(0,Math.min(WIDE,left(i)+wide(i)));}
            if(l<r){
                if(l>0)page.ground(c,0,TOP,l,SPLIT);if(r<WIDE)page.ground(c,r,TOP,WIDE,SPLIT);page.ground(c,0,SPLIT,WIDE,BOTTOM);
            }else page.ground(c,0,TOP,WIDE,BOTTOM);
            corners();
            if(lift>=0)lifting(c);else{page.laid=true;try{others(c);}finally{page.laid=false;}}
        }catch(final Throwable t){post(new Runnable(){@Override public void run(){fail(t);}});}
        finally{c.restoreToCount(save);}
    }
    private void corners(){
        Bitmap g=page.ground();if(g==null||g==cornersOf)return;
        Bitmap[] made=new Bitmap[HomeTiles.PER_PAGE*4];
        for(int i=0;i<HomeTiles.PER_PAGE;i++)for(int k=0;k<4;k++){int l=FIRST+i*STEP;made[i*4+k]=CcncHomeArt.corner(g,(k&1)==0?l:l+TILE-ROUND-1,(k&2)==0?TOP:BOTTOM-ROUND-1,ROUND,k);}
        corners=made;cornersOf=g;
    }
    /** live: how the map's card shows the map (CcncHomePage.wideCard). */
    private void tile(Canvas c,int i,int l,Bitmap[] corners,int from,int live){
        HomeTiles.Tile t=tiles.get(i);
        if(isWide(t.kind)){page.wideCard(c,t.kind,l,corners,from,from+4*(HomeOrder.span(t.kind)-1),page.window()?live:0);return;}
        page.card(c,l,l+TILE,down==i+1&&part==0,corners,from);inside(c,t,l);
    }
    private void inside(Canvas c,HomeTiles.Tile t,int l){
        if(t.kind==HomeTiles.PHONE){page.phoneCard(c,l);return;}
        if(t.kind==HomeTiles.PROJECTION&&page.projected()!=HomeTiles.NONE){page.projectionCard(c,l,t.name);return;}
        boolean own=CcncHomeSigns.has(t.kind);Bitmap b=own?sign(t.kind):picture(t);
        if(b!=null){pen.setAlpha(own&&t.dim?90:255);c.drawBitmap(b,l+TILE/2f-b.getWidth()/2f,279.5f-b.getHeight()/2f,pen);pen.setAlpha(255);}
        page.name(c,word(t),l+30,t.dim?0x66d1d1d1:CcncHomeArt.INK);
    }
    /** The stock's name; the seats under the short name of the real ccNC. */
    private static String word(HomeTiles.Tile t){return t.kind==HomeTiles.SEAT&&"ko".equals(Locale.getDefault().getLanguage())?"시트":t.name;}
    private Bitmap sign(int kind){
        Bitmap b=signs.get(kind);if(b==null){b=CcncHomeSigns.bitmap(kind);signs.put(kind,b);}
        return b;
    }
    /** An icon the real ccNC has no sign for: the stock's own picture, as the stock shows it now. */
    private Bitmap picture(HomeTiles.Tile t){
        if(t.icon<0||t.icon>=icons.size())return null;
        View v=icons.get(t.icon);Bitmap b=pictures.get(v);
        if(b!=null||pictures.containsKey(v))return b;
        try{
            ImageView from=picture(v);Drawable d=from==null?null:from.getDrawable();
            Drawable.ConstantState state=d==null?null:d.getConstantState();
            if(state!=null)d=state.newDrawable(activity.getResources());   // a copy: the stock's own keeps its place
            int w=d==null?0:d.getIntrinsicWidth(),h=d==null?0:d.getIntrinsicHeight();
            if(state!=null&&w>0&&h>0&&w<=400&&h<=400){
                b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);d.setBounds(0,0,w,h);d.draw(new Canvas(b));
            }
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"picture of "+t,e);b=null;}
        pictures.put(v,b);return b;
    }
    // ---- fingers ----
    @Override public boolean onTouchEvent(MotionEvent e){
        if(broken||pages()==0)return false;
        try{return touch(e);}catch(Throwable t){fail(t);return false;}
    }
    private boolean touch(MotionEvent e){
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(lift>=0)return true;   // one is sinking into its place
                glide.abortAnimation();
                downX=x;downY=y;downAt=e.getDownTime();startSx=sx;mode=0;top=y<TOP?page.topAt(x,y):0;down=top!=0?0:at(x,y);part=part(x,y);page.finger(part);page.ready();
                if(speed!=null)speed.recycle();
                speed=VelocityTracker.obtain();speed.addMovement(e);invalidate();
                removeCallbacks(press);if(down!=0)postDelayed(press,HOLD);
                return true;
            case MotionEvent.ACTION_MOVE:
                if(lift>=0){if(letGo==0)carry(x);return true;}
                if(speed!=null)speed.addMovement(e);
                if(down==0||Math.abs(x-downX)>30||Math.abs(y-downY)>30)removeCallbacks(press);
                if(mode==0&&(Math.abs(x-downX)>30||Math.abs(y-downY)>30)){
                    down=0;top=0;part=0;page.finger(0);if(Math.abs(x-downX)>30)mode=OWN;
                }
                if(mode==OWN)sx=Math.max(0,Math.min((pages()-1)*WIDE,startSx-(x-downX)));
                invalidate();return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(press);page.finger(0);
                if(lift>=0){if(letGo==0)drop();down=0;top=0;mode=0;if(speed!=null){speed.recycle();speed=null;}return true;}   // no tap: nothing starts
                boolean up=e.getActionMasked()==MotionEvent.ACTION_UP;int was=down,line=top,how=mode;int same=part!=0&&was!=0&&was==at(x,y)?part(x,y):0,on=part;
                down=0;top=0;part=0;mode=0;invalidate();
                if(how==OWN){
                    float v=0;if(speed!=null){speed.computeCurrentVelocity(1000);v=speed.getXVelocity();}
                    int from=Math.round(startSx/WIDE),to=from;float moved=sx-startSx;
                    if(up&&(v<-1000||moved>WIDE/2))to++;else if(up&&(v>1000||moved<-WIDE/2))to--;
                    to=Math.max(0,Math.min(pages()-1,to));kept=to;
                    glide.startScroll(Math.round(sx),0,to*WIDE-Math.round(sx),0,300);
                }else if(up&&line!=0&&line==page.topAt(x,y)){playSoundEffect(SoundEffectConstants.CLICK);page.press(line);}
                else if(up&&on!=0){if(on==same){playSoundEffect(SoundEffectConstants.CLICK);page.press(on);}}
                else if(up&&was!=0&&was==at(x,y))press(was-1);
                if(speed!=null){speed.recycle();speed=null;}
                return true;
            default:return true;
        }
    }
    /** The card under a finger, counted from 1; 0: none, or the pages are moving. */
    private int at(float x,float y){
        if(y<TOP||y>=BOTTOM||!stands())return 0;
        for(int i=0;i<tiles.size();i++){int l=spot(at[i])-moved();if(x>=l&&x<l+wide(i))return i+1;}
        return 0;
    }
    /** What of the map's or the media's card is under it, or the gear of a projected phone's; 0 on every other card. */
    private int part(float x,float y){
        int i=at(x,y)-1;if(i<0)return 0;
        if(tiles.get(i).kind==HomeTiles.PROJECTION)return page.projectionPart(x-(spot(at[i])-moved()),y);
        if(!isWide(tiles.get(i).kind))return 0;
        return page.part(tiles.get(i).kind,x-(spot(at[i])-moved()),y);
    }
    private void press(int i){
        HomeTiles.Tile t=tiles.get(i);
        Log.i(CcncHome.TAG,"tile "+t);
        if(t.kind==HomeTiles.PHONE){playSoundEffect(SoundEffectConstants.CLICK);page.press(CcncHomePage.PHONE_CARD);return;}
        if(t.icon<0){
            playSoundEffect(SoundEffectConstants.CLICK);
            try{activity.startActivity(new Intent(Intent.ACTION_MAIN).setClassName(N_PACKAGE,N_SCREEN).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
            catch(RuntimeException e){Log.w(CcncHome.TAG,"N page",e);}
            return;
        }
        View v=t.icon<icons.size()?icons.get(t.icon):null;
        if(v==null||v.getWindowToken()==null){seen="";scan();return;}   // the stock has made its icons anew this moment
        v.performClick();   // the stock's own: its sound, its start, its refusal
    }
}
