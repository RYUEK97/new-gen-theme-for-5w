/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothProfile;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Message;
import android.os.Messenger;
import android.os.SystemClock;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.MotionEvent;
import android.view.TextureView;
import android.view.View;
import android.widget.FrameLayout;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import kr.blackr.split.hook.HomeTurns.Turn;

/**
 * The ccNC home page: the top line, the cards for the map, the media and the phone, the page dots. One view over the stock's map
 * widget; where the map card is, it leaves a window through which the stock's own live map is seen. Nothing runs while the page is
 * not on the screen (show).
 */
final class CcncHomePage extends View implements CcncHomeMedia.Seen {
    interface Host {void failed(Throwable why);}
    static final int TOP=94,SPLIT=465,BOTTOM=665,ROUND=16;
    static final int[][] CARDS={{44,952},{968,1568},{1584,1876}};
    private static final int MAP=0,MEDIA=1,PHONE=2;
    /** Where the stock's map lies under the window: the engine always draws its own 836 wide, at the lower left. */
    static final int MAP_WIDTH=836,MAP_HEIGHT=410;
    static final float MAP_SCALE=908f/MAP_WIDTH;
    /**
     * The engine looks at this map from behind and above, always; the real page looks straight down. With the navigation in the
     * ccNC look the picture is laid back as the ground lies: taller by as much as the slant makes it shorter (MAP_UPRIGHT, by the
     * engine's round plate under the car) and wider towards the far end by as much as the distance makes it narrower (MAP_FAR, for
     * each of the engine's pixels above the car; the engine's camera: 25 degrees high, 35 degrees above the ground). Streets side
     * by side stay side by side, a crossing is a right angle. MAP_CLOSER is the smallest that leaves no hole: the engine's
     * picture is 836 wide (and 720 high, of which the lower 410 are asked for), the card 908, and the near end grows narrower still.
     * The scale itself is the engine's: a larger surface gets the same 836 x 720 at the same scale (seen with 1672 x 820), and
     * its words for the widget's scale and view (vehicle setting 75..77) have no caller on the Java side.
     */
    static final float MAP_UPRIGHT=1.485f,MAP_FAR=7.6e-4f,MAP_CLOSER=1.14f,MAP_LEAN=-10;
    /** Where the engine has the car in its picture, from the left and the top of the map's own frame, and where the real page has it. */
    static final float CAR_IN_MAP=253.2f,CAR_ACROSS=MAP_WIDTH/2f,CAR_X=498,CAR_Y=367;
    /** The navigation's look says so itself (mod navi-ccnc, its word to the theme). */
    static boolean upright(){return "1".equals(property("neevc5g.navi.ccnc"));}
    static float mapScaleY(boolean upright){return upright?MAP_SCALE*MAP_UPRIGHT:MAP_SCALE;}
    static int mapTop(boolean upright){return Math.round(CAR_Y-CAR_IN_MAP*mapScaleY(upright));}
    /**
     * Lays the map back (upright): the view turns about the car, on a line across; scale, turn and the eye's distance together
     * give x = CLOSER * u / (1 + FAR * w), y = CLOSER * UPRIGHT * w / (1 + FAR * w) for the engine's pixel u right of and w below the car.
     */
    static void layBack(TextureView map,FrameLayout.LayoutParams p){
        float tall=MAP_CLOSER*MAP_UPRIGHT/(float)Math.cos(Math.toRadians(MAP_LEAN)),eye=(float)Math.sin(Math.toRadians(-MAP_LEAN))*tall/MAP_FAR;
        p.leftMargin=Math.round(CAR_X-CAR_ACROSS);p.topMargin=Math.round(CAR_Y-CAR_IN_MAP);map.setLayoutParams(p);
        map.setPivotX(CAR_ACROSS);map.setPivotY(CAR_IN_MAP);map.setScaleX(MAP_CLOSER);map.setScaleY(tall);
        map.setCameraDistance(eye*map.getResources().getDisplayMetrics().densityDpi/72f);map.setRotationX(MAP_LEAN);
    }
    /** The engine's pixel (from the car) that lies under a place of the page (from the car). */
    private static float below(float dy){return dy/(MAP_CLOSER*MAP_UPRIGHT-MAP_FAR*dy);}
    private static float right(float dx,float w){return dx*(1+MAP_FAR*w)/MAP_CLOSER;}
    /**
     * The navigation has asked its engine to look straight down at this map itself, and says so (HomeMap of neevc5g.navi-ccnc,
     * twice a second): the picture is then shown as it is, not laid back, only as much larger as the card is wider (MAP_SCALE; the
     * engine has made its picture for the home 836 wide and draws nothing beyond, even when it is given another size). The engine
     * leaves out its own mark of the car, so the way runs on, whole, under ours: there is nothing to cover.
     * The navigation does it only when we ask (FLAT_ASKED, the word FLAT_WORD left when the home page is made and taken back with it).
     * Not heard for FLAT_MS (an older navigation, an engine that does not take it, the navigation starting anew): laid back here.
     */
    static volatile boolean flat;static final String FLAT="neevc5g.navi.HOME_MAP",FLAT_ASKED="debug.neevc5g.home.flat",FLAT_WORD="2";static final long FLAT_MS=4000;
    /** The map's place and shape, for what the engine shows now. */
    static void lay(TextureView map){
        boolean back=upright()&&!flat;
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(MAP_WIDTH,MAP_HEIGHT);p.leftMargin=CARDS[0][0];p.topMargin=mapTop(back);
        if(back)layBack(map,p);
        else{map.setLayoutParams(p);map.setRotationX(0);map.setPivotX(0);map.setPivotY(0);map.setScaleX(MAP_SCALE);map.setScaleY(mapScaleY(back));}
    }
    /** The picture under our mark of the car is another one: the ring around it is looked at anew. */
    void relaid(){raysSeen=false;invalidate();}
    /** The map stands upright: the car's mark is drawn here, over the engine's (which the day's turned colours make dark). */
    boolean ownMark;
    private static final String NAVI=HomeTurnRelay.NAVI,INFO="com.hkmc.intent.action.Request_Info_",ANSWER="com.hkmc.intent.action.Response_Info_";
    private static final Uri PLACES=Uri.parse("content://com.mnsoft.navi/State_Table");
    /** What a finger can press: its number, and left, top, right, bottom. */
    static final int PHONE_CARD=9,GEAR=10;private static final int MENU=1,PROFILE=2,HOME=3,OFFICE=4,PLAY=5,SOURCES=6,MAP_CARD=7,MEDIA_CARD=8;
    private static final int[][] PARTS={{MENU,20,0,100,94},{PROFILE,100,0,560,94},{HOME,684,530,812,658},{OFFICE,812,530,940,658},
        {PLAY,1295,530,1424,658},{SOURCES,1424,530,1552,658},{MAP_CARD,44,SPLIT,952,BOTTOM},{MEDIA_CARD,968,TOP,1568,BOTTOM},{PHONE_CARD,1584,TOP,1876,BOTTOM}};
    private static final Pattern HOUR=Pattern.compile("(오전|오후)?\\s*(\\d{1,2})\\s*(?:시|:)\\s*(\\d{1,2})?");
    private static BluetoothProfile hands;private static boolean handsAsked;

    private final Activity activity;private final Handler ui,worker;private final Host host;
    private final TextureView map;private final CcncHomeMedia media;
    private final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG),pen=CcncHomeArt.fill(0);
    private final Typeface regular,strong;
    private final Rect ink=new Rect();
    private Bitmap ground,plain,plainBlur;private final Bitmap[] corners=new Bitmap[12];
    private boolean live,drawn,dark,broken;private int samples;private long sampledAt,waitedAt;
    private final Bitmap sample=Bitmap.createBitmap(24,12,Bitmap.Config.ARGB_8888);private final int[] pixels=new int[24*12];
    /**
     * Around our mark of the car: the engine's own mark is larger and lies under ours. A round patch hides it: every place in it
     * has the colour the map shows on the same spoke from the car, just outside the engine's mark; so the street the car is on,
     * and the way, go on to our mark. Its rim is soft: it fades into the map itself, nothing of it has an edge.
     */
    private static final int SPOKES=72,SMALL=4,PATCH=72;private static final float PLATE=60,COVER=60,RING=72;
    private final Bitmap around=Bitmap.createBitmap(MAP_WIDTH/SMALL,MAP_HEIGHT/SMALL,Bitmap.Config.ARGB_8888);
    private final Bitmap patch=Bitmap.createBitmap(PATCH,PATCH,Bitmap.Config.ARGB_8888);private final int[] patched=new int[PATCH*PATCH];
    private final RectF patchAt=new RectF(CAR_X-RING,CAR_Y-RING,CAR_X+RING,CAR_Y+RING);
    /** Of each place of the patch: its spoke (and how far on to the next one, of 256), and how much of it is seen (of 255). */
    private static final short[] SPOKE=new short[PATCH*PATCH];private static final int[] PART=new int[PATCH*PATCH],SEEN=new int[PATCH*PATCH];
    static{
        for(int i=0;i<PATCH*PATCH;i++){
            float x=(i%PATCH+.5f)*2*RING/PATCH-RING,y=(i/PATCH+.5f)*2*RING/PATCH-RING,r=(float)Math.sqrt(x*x+y*y);
            double turn=Math.atan2(x,-y)/(2*Math.PI);if(turn<0)turn+=1;
            double at=turn*SPOKES;int n=(int)at;SPOKE[i]=(short)(n%SPOKES);PART[i]=(int)((at-n)*256);
            float t=(RING-r)/(RING-COVER);t=Math.max(0,Math.min(1,t));SEEN[i]=Math.round(255*t*t*(3-2*t));
        }
    }
    private final int[] rays=new int[SPOKES];private boolean raysSeen;
    private String user="",phone="",address="",destination="",rest="",arrival="",clock="";
    private boolean guiding,homeSet,officeSet,wifi;
    private Turn now,next;private long since;private Turn first,second;private long firstAt,nowSince;private boolean passed;private int asks;
    private int down;private float downX,downY;

    CcncHomePage(Activity activity,TextureView map,Handler ui,Handler worker,Host host){
        super(activity);
        this.activity=activity;this.map=map;this.ui=ui;this.worker=worker;this.host=host;
        regular=kr.blackr.split.core.Fonts.regular(face("Mobis-Regular.ttf",Typeface.DEFAULT));strong=kr.blackr.split.core.Fonts.semibold(face("Mobis-Bold.ttf",Typeface.DEFAULT_BOLD));
        media=new CcncHomeMedia(activity,ui,worker,this);
        worker.post(new Runnable(){@Override public void run(){
            try{
                final Bitmap g=CcncHomeArt.ground(),p=CcncHomeArt.plain(),q=CcncHomeArt.blur(p);final Bitmap[] c=new Bitmap[12];
                for(int i=0;i<3;i++)for(int k=0;k<4;k++)c[i*4+k]=CcncHomeArt.corner(g,(k&1)==0?CARDS[i][0]:CARDS[i][1]-ROUND-1,(k&2)==0?TOP:BOTTOM-ROUND-1,ROUND,k);
                CcncHomePage.this.ui.post(new Runnable(){@Override public void run(){ground=g;plain=p;plainBlur=q;System.arraycopy(c,0,corners,0,12);invalidate();if(rim!=null)rim.invalidate();}});
            }catch(final Throwable t){CcncHomePage.this.ui.post(new Runnable(){@Override public void run(){fail(t);}});}
        }});
    }
    private static Typeface face(String file,Typeface other){try{return Typeface.createFromFile("/system/fonts/"+file);}catch(RuntimeException missing){return other;}}
    private void fail(Throwable t){if(!broken){broken=true;host.failed(t);}}

    // ---- on the screen or not ----
    void show(boolean yes){
        if(yes==live)return;
        live=yes;media.watch(yes);
        ui.removeCallbacks(ask);ui.removeCallbacks(peek);if(yes&&ownMark)ui.postDelayed(peek,PEEK_MS);
        try{
            if(yes){
                IntentFilter f=new IntentFilter(ANSWER+"CurrentLoc");f.addAction(ANSWER+"Destination");
                activity.registerReceiver(route,f);asks=0;samples=0;waitedAt=0;ui.post(ask);
            }else activity.unregisterReceiver(route);
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"route",e);}
        try{
            if(yes){
                IntentFilter f=new IntentFilter(PAD);f.addAction(HANDS_FREE);
                Intent last=activity.registerReceiver(null,new IntentFilter(PAD));   // the car leaves its last word about the pad standing
                int p=last==null?0:last.getIntExtra(PAD_STATUS,0);if(p!=pad){pad=p;invalidate();}
                activity.registerReceiver(signs,f);
            }else activity.unregisterReceiver(signs);
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"signs",e);}
    }
    /** The signs beside the clock, by the car's own words: the charging pad (2 charges, 3 full, 5 fails) and a call over the hands-free profile. */
    private static final String PAD="com.mobis.intent.action.WPC_STATUS_CHANGED",PAD_STATUS="com.mobis.intent.extra.WPC_STATUS",
            HANDS_FREE="com.broadcom.bt.hfdevice.profile.action.MOBIS_BT_CALL_STATUS";
    private int pad;private boolean calling;
    private final BroadcastReceiver signs=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        try{
            if(PAD.equals(i.getAction())){int p=i.getIntExtra(PAD_STATUS,0);if(p!=pad){pad=p;invalidate();}}
            else{boolean on=i.getIntExtra("STATUS",0)>0;if(on!=calling){calling=on;invalidate();}}
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"signs",e);}
    }};
    @Override protected void onDetachedFromWindow(){super.onDetachedFromWindow();show(false);}
    /** Every few seconds: where the car is, the destination, the turns; the rest less often. */
    private final Runnable ask=new Runnable(){@Override public void run(){
        if(!live)return;
        try{
            for(String what:new String[]{"CurrentLoc","Destination"})activity.sendBroadcast(new Intent(INFO+what).setPackage(NAVI).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY));
            Bundle to=new Bundle();to.putBinder(HomeTurnRelay.TO,turns.getBinder());
            activity.sendBroadcast(new Intent(HomeTurnRelay.ASK).setPackage(NAVI).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY).putExtras(to));
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"ask",e);}
        if(asks++%3==0)worker.post(facts);
        ui.postDelayed(this,HomeTurnRelay.ASK_MS);
    }};
    /** Driver, phone, saved places, Wi-Fi: on the worker. */
    private final Runnable facts=new Runnable(){@Override public void run(){
        final String driver=driver(),name=phoneName();final int what=projected;final String shown=what==HomeTiles.NONE?"":projectedName(what,name);final boolean net=wifi();boolean h=false,o=false;
        Cursor c=null;
        try{
            c=activity.getContentResolver().query(PLACES,new String[]{"State_Home","State_Office"},null,null,null);
            if(c!=null&&c.moveToFirst()){h=c.getInt(c.getColumnIndexOrThrow("State_Home"))!=0;o=c.getInt(c.getColumnIndexOrThrow("State_Office"))!=0;}
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"places "+e);}
        finally{if(c!=null)c.close();}
        final boolean hs=h,os=o;
        ui.post(new Runnable(){@Override public void run(){
            if(what==projected&&!shown.equals(projectedPhone)){projectedPhone=shown;invalidate();}
            if(driver.equals(user)&&name.equals(phone)&&net==wifi&&hs==homeSet&&os==officeSet)return;
            user=driver;phone=name;wifi=net;homeSet=hs;officeSet=os;invalidate();
        }});
    }};
    private String driver(){
        try{
            Class<?> c=Class.forName("com.hkmc.userprofile.UserProfileManager",false,activity.getClassLoader());Object m=c.getConstructor(Context.class).newInstance(activity);
            Object name=c.getMethod("getUserName",int.class).invoke(m,c.getMethod("getUserType").invoke(m));
            return name==null?"":name.toString().trim();
        }catch(Exception | LinkageError e){return "";}
    }
    /** The phone that is connected for calls, by the car's own hands-free profile. */
    private String phoneName(){
        BluetoothProfile p;
        synchronized(CcncHomePage.class){
            p=hands;
            if(!handsAsked)try{
                handsAsked=true;Context c=activity.getApplicationContext();
                Class.forName("com.broadcom.bt.hfdevice.BluetoothHfDevice",false,c.getClassLoader()).getMethod("getProxy",Context.class,BluetoothProfile.ServiceListener.class).invoke(null,c,new BluetoothProfile.ServiceListener(){
                    @Override public void onServiceConnected(int n,BluetoothProfile proxy){synchronized(CcncHomePage.class){hands=proxy;}if(live)worker.post(facts);}
                    @Override public void onServiceDisconnected(int n){synchronized(CcncHomePage.class){hands=null;}}
                });
            }catch(Exception | LinkageError e){Log.w(CcncHome.TAG,"hands-free "+e);}
        }
        try{
            List<BluetoothDevice> l=p==null?null:p.getConnectedDevices();
            String name=l==null||l.isEmpty()?"":l.get(0).getName();
            return name==null?"":name.trim();
        }catch(RuntimeException e){return "";}
    }
    // ---- a phone that is projected ----
    /** HomeTiles.CARPLAY, ANDROID_AUTO or NONE (CcncHomeTiles reads it off the stock's icon), and that phone's name. */
    private volatile int projected;private String projectedPhone="";
    int projected(){return projected;}
    void projected(int what){
        if(what==projected)return;
        projected=what;projectedPhone="";inks[PROJECTED]=null;invalidate();if(what!=HomeTiles.NONE)worker.post(facts);
    }
    /**
     * On the worker: the car keeps the Bluetooth address of the phone CarPlay or Android Auto runs with (the hands-free
     * profile is off during wireless CarPlay, so that one knows no phone then); its name is the one it was paired under.
     */
    private String projectedName(int what,String hands){
        Object pp=activity.getSystemService("phoneprojection");boolean cp=what==HomeTiles.CARPLAY;
        String name=paired(said(pp,cp?"getCPConnectedBTAddress":"getAAConnectedBTAddress"));
        if(name.isEmpty()&&cp){Object dipo=activity.getSystemService("dipo");if("false".equals(said(dipo,"isDiPOWireless")))name=paired(said(dipo,"getLastWiredCPAddress"));}
        if(name.isEmpty())name=hands;
        return name.isEmpty()?said(pp,"getConnectedDeviceName"):name;
    }
    private static String said(Object by,String what){
        try{Object v=by==null?null:by.getClass().getMethod(what).invoke(by);return v==null?"":v.toString().trim();}catch(Exception | LinkageError e){return "";}
    }
    private static String paired(String address){
        try{
            address=address.toUpperCase(Locale.US);android.bluetooth.BluetoothAdapter a=android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if(a==null||!android.bluetooth.BluetoothAdapter.checkBluetoothAddress(address))return "";
            String name=a.getRemoteDevice(address).getName();return name==null?"":name.trim();
        }catch(RuntimeException e){return "";}
    }
    private boolean wifi(){
        try{NetworkInfo n=((ConnectivityManager)activity.getSystemService(Context.CONNECTIVITY_SERVICE)).getNetworkInfo(ConnectivityManager.TYPE_WIFI);return n!=null&&n.isConnected();}
        catch(RuntimeException e){return false;}
    }
    private final BroadcastReceiver route=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        try{
            if(i.getAction().endsWith("CurrentLoc")){
                String s=string(i,"address");if(!s.isEmpty()&&!s.equals(address)){address=s;invalidate();}
                return;
            }
            Bundle b=i.getExtras();boolean on=b!=null&&b.getInt("has_dest",0)!=0;
            String d="",r="",a="";
            if(on){d=string(i,"poi");if(d.isEmpty())d=string(i,"address");r=string(i,"remain_dist").replace(" ","");a=hour(string(i,"arrival_time"));}
            if(on==guiding&&d.equals(destination)&&r.equals(rest)&&a.equals(arrival))return;
            if(on&&!guiding&&asks>1)since=SystemClock.elapsedRealtime()-7000;
            guiding=on;destination=d;rest=r;arrival=a;turns();invalidate();
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"route",e);}
    }};
    private static String string(Intent i,String key){Object v=i.getExtras()==null?null:i.getExtras().get(key);return v==null?"":v.toString().trim();}
    /** "오후 7 시 12 분" as the clock of this page writes it. */
    static String hour(String said){
        Matcher m=HOUR.matcher(said);
        if(!m.find())return said;
        String minute=m.group(3)==null?"00":m.group(3),t=Integer.parseInt(m.group(2))+":"+(minute.length()<2?"0":"")+minute;
        return m.group(1)==null?t:t+("오전".equals(m.group(1))?" AM":" PM");
    }
    private final Messenger turns=new Messenger(new Handler(){@Override public void handleMessage(Message m){
        try{
            Bundle d=m.getData();String n=d.getString("number"),u=d.getString("unit");
            Turn t=n==null||u==null?null:new Turn(d.getFloat("direction"),n,u);
            if(d.getLong("at")<since)t=null;   // of the way before this one
            if(m.what==HomeTurns.NOW){now=t;nowSince=d.getLong("since");}else if(m.what==HomeTurns.NEXT)next=t;else return;
            turns();
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"turn",e);}
    }});
    /** Boxes only while a way is led and the navigation goes on speaking of it. */
    private void turns(){
        Turn a=guiding?now:null,b=a==null?null:next;
        if(a==null?first==null&&second==null:a.equals(first)&&(b==null?second==null:b.equals(second)))return;
        if(a==null||!a.equals(first)){firstAt=nowSince;passed=stays(a);}
        first=a;second=b;invalidate(640,120,930,300);
    }
    private boolean stays(Turn t){return t!=null&&"0".equals(t.number)&&SystemClock.elapsedRealtime()-firstAt>6000;}
    @Override public void media(CcncHomeMedia m){invalidate(CARDS[MEDIA][0],TOP,CARDS[MEDIA][1],BOTTOM);}

    // ---- once a second, by CcncHome, while the page is on the screen ----
    void tick(){
        long t=SystemClock.elapsedRealtime();
        String c=time();if(!c.equals(clock)){clock=c;invalidate();}
        // "0 m" is a moment on the way round a corner; where it stays, the way has not begun, and the navigation shows no box either
        if(stays(first)!=passed){passed=!passed;invalidate(640,120,930,300);}
        boolean there=map.getVisibility()==VISIBLE&&map.isAvailable();
        if(!there){
            if(drawn){drawn=false;invalidate();}
            samples=0;
            // The home app alone was started anew: it then waits for a word that the navigation, long awake, does not say again.
            if(waitedAt==0)waitedAt=t;
            else if(t-waitedAt>3000&&"3".equals(property("sys.hkmc.navistatus"))){waitedAt=t+7000;activity.sendBroadcast(new Intent("android.intent.action.VIT_NOTI_NAVI_BOOTEND_SERVICE").setPackage(CcncHome.PACKAGE));}
            return;
        }
        waitedAt=0;
        if(samples>4&&t-sampledAt<3000)return;
        sampledAt=t;samples++;look();
    }
    private static String property(String name){try{return (String)Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,name);}catch(Exception e){return "";}}
    /** The map on the home page follows the navigation's day and night; here it is always dark: by day the lightness is turned upside down, the hues stay. */
    private void look(){
        if(map.getBitmap(sample)==null)return;
        sample.getPixels(pixels,0,24,0,0,24,12);
        long sum=0;int seen=0;
        for(int p:pixels){int l=(p>>16&255)*299+(p>>8&255)*587+(p&255)*114;sum+=l;if(l>3000)seen++;}
        float light=sum/255000f/pixels.length;
        if(Log.isLoggable(CcncHome.TAG,Log.DEBUG))Log.d(CcncHome.TAG,"map light "+light+" seen "+seen+" dark "+dark);
        if(!drawn&&seen>pixels.length/4){drawn=true;invalidate();}
        boolean turn=dark?light>.38f:light>.46f;
        if(turn!=dark){dark=turn;map.setLayerType(LAYER_TYPE_HARDWARE,dark?night():null);map.invalidate();}
    }
    /** Four times a second while the page is on the screen: the map turns with the car, and the ring has to turn with it. */
    private static final long PEEK_MS=250;
    private final Runnable peek=new Runnable(){@Override public void run(){
        if(!live||broken)return;
        try{if(!moving&&!flat&&drawn&&map.getVisibility()==VISIBLE&&map.isAvailable()&&Math.abs(map.getTranslationX())<1920)around();}catch(RuntimeException e){Log.w(CcncHome.TAG,"around",e);}
        ui.postDelayed(this,PEEK_MS);
    }};
    /** The colours of the map in a ring just outside the engine's plate, as they are seen (by day turned dark). */
    private void around(){
        if(map.getBitmap(around)==null)return;
        boolean changed=!raysSeen;int w=around.getWidth(),h=around.getHeight();
        for(int i=0;i<SPOKES;i++){
            double turn=2*Math.PI*i/SPOKES;float dx=RING*(float)Math.sin(turn),dy=-RING*(float)Math.cos(turn),v=below(dy),u=right(dx,v);
            int x=Math.round((CAR_ACROSS+u)/SMALL),y=Math.round((CAR_IN_MAP+v)*h/MAP_HEIGHT);
            if(x<0||x>=w||y<0||y>=h)continue;
            int p=around.getPixel(x,y)|0xff000000;if(dark)p=turned(p);
            if(p!=rays[i]){rays[i]=p;changed=true;}
        }
        // The engine's mark has a white tip below it, longer than the ring is wide: there the colour is the one below the tip.
        {
            float v=below(TIP_BELOW);int x=Math.round(CAR_ACROSS/SMALL),y=Math.round((CAR_IN_MAP+v)*h/MAP_HEIGHT);
            if(y>=0&&y<h){int p=around.getPixel(x,y)|0xff000000;if(dark)p=turned(p);if(p!=tip){tip=p;changed=true;}}
        }
        if(!changed)return;
        for(int i=0;i<patched.length;i++){
            int seen=SEEN[i];if(seen==0){patched[i]=0;continue;}
            int a=ray(SPOKE[i]),b=ray((SPOKE[i]+1)%SPOKES),k=PART[i];
            patched[i]=seen<<24|mix(a>>16&255,b>>16&255,k)<<16|mix(a>>8&255,b>>8&255,k)<<8|mix(a&255,b&255,k);
        }
        patch.setPixels(patched,0,PATCH,0,0,PATCH,PATCH);raysSeen=true;
        invalidate((int)(CAR_X-RING-2),(int)(CAR_Y-RING-2),(int)(CAR_X+RING+2),SPLIT);
    }
    private static int mix(int a,int b,int k){return a+((b-a)*k>>8);}
    private final Paint smooth=new Paint(Paint.FILTER_BITMAP_FLAG|Paint.ANTI_ALIAS_FLAG);
    private int ray(int spoke){int down=SPOKES/2;return spoke<down-1||spoke>down+1?rays[spoke]:tip;}
    private static final float TIP_FROM=54,TIP_TO=87,TIP_BELOW=91,TIP_HALF=10;
    private int tip;
    private void plate(Canvas c){
        pen.setColor(tip);c.drawRect(CAR_X-TIP_HALF,CAR_Y+TIP_FROM,CAR_X+TIP_HALF,CAR_Y+TIP_TO,pen);
        c.drawBitmap(patch,null,patchAt,smooth);
    }
    /** One colour as night() turns it. */
    private static int turned(int p){
        float hue=.82f,light=1.17f,w=-(hue+light),s=(.299f*(p>>16&255)+.587f*(p>>8&255)+.114f*(p&255))*w,up=255*light;
        return 0xff000000|level(s+hue*(p>>16&255)+up-28)<<16|level(s+hue*(p>>8&255)+up-18)<<8|level(s+hue*(p&255)+up-6);
    }
    private static int level(float v){return Math.max(0,Math.min(255,Math.round(v)));}
    /** The stock's cells end a pixel before the screen does, and by day its light ground shows there: that rim, on top of all. */
    private View rim;
    View rim(){
        View v=new View(activity){@Override protected void onDraw(Canvas c){
            int w=CcncHomePage.this.getWidth(),h=CcncHomePage.this.getHeight();if(w<=0||h<=0)return;
            if(w<getWidth())back(c,w,0,getWidth(),getHeight());if(h<getHeight())back(c,0,h,getWidth(),getHeight());
        }};
        v.setAlpha(0);v.setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);return rim=v;
    }
    void end(){show(false);media.end();}
    static Paint night(){
        // hue: how much of a colour stays; light: how far the lightness is turned round. The day's ground (218 of 255) comes out as 20,24,30, its roads a good step lighter, as by night.
        float hue=.82f,light=1.17f,w=-(hue+light),r=.299f*w,g=.587f*w,b=.114f*w,up=255*light;Paint p=new Paint();
        p.setColorFilter(new ColorMatrixColorFilter(new float[]{r+hue,g,b,0,up-28, r,g+hue,b,0,up-18, r,g,b+hue,0,up-6, 0,0,0,1,0}));
        return p;
    }
    private String time(){
        boolean all=DateFormat.is24HourFormat(activity);Calendar c=Calendar.getInstance();int h=c.get(Calendar.HOUR_OF_DAY),m=c.get(Calendar.MINUTE);
        String day=new SimpleDateFormat("ko".equals(Locale.getDefault().getLanguage())?"M월 d일 (E)":"EEE, MMM d",Locale.getDefault()).format(new Date());
        return (all?h:h%12==0?12:h%12)+(m<10?":0":":")+m+"\n"+(all?"":h<12?"AM":"PM")+"\n"+day;
    }

    // ---- drawing ----
    @Override protected void onDraw(Canvas c){
        if(broken||getWidth()==0)return;
        int save=c.save();
        try{page(c);}catch(final Throwable t){ui.post(new Runnable(){@Override public void run(){fail(t);}});}
        finally{c.restoreToCount(save);}
    }
    private void page(Canvas c){
        if(covered())return;   // the row of cards draws them all, this page's too (CcncHomeTiles)
        boolean window=drawn&&map.getVisibility()==VISIBLE;
        back(c,0,0,1920,TOP);back(c,0,BOTTOM,1920,720);back(c,0,TOP,44,BOTTOM);back(c,952,TOP,968,BOTTOM);back(c,1568,TOP,1584,BOTTOM);back(c,1876,TOP,1920,BOTTOM);
        for(int i=0;i<3;i++){
            int l=CARDS[i][0],r=CARDS[i][1];
            if(i!=MAP||!window){if(i==MAP)box(c,l,TOP,r,SPLIT,0xff111a26);else glass(c,l,TOP,r,SPLIT,CcncHomeArt.GLASS_UPPER);}
            if(i==MEDIA&&(media.blur!=null||plainBlur!=null)){pen.setAlpha(77);c.drawBitmap(media.art!=null&&media.blur!=null?media.blur:plainBlur,null,new RectF(l,TOP,r,SPLIT),pen);pen.setAlpha(255);}
            glass(c,l,SPLIT,r,BOTTOM,CcncHomeArt.GLASS_LOWER);
            if(down==MAP_CARD+i)box(c,l,i==MAP?SPLIT:TOP,r,BOTTOM,0x0f85baff);
            box(c,l+ROUND,TOP,r-ROUND,TOP+1,CcncHomeArt.EDGE);box(c,l+ROUND,BOTTOM-1,r-ROUND,BOTTOM,CcncHomeArt.EDGE);
            box(c,l,TOP+ROUND,l+1,BOTTOM-ROUND,CcncHomeArt.EDGE);box(c,r-1,TOP+ROUND,r,BOTTOM-ROUND,CcncHomeArt.EDGE);
            for(int k=0;k<4;k++)if(corners[i*4+k]!=null)c.drawBitmap(corners[i*4+k],(k&1)==0?l:r-ROUND-1,(k&2)==0?TOP:BOTTOM-ROUND-1,pen);
        }
        line(c);mapCard(c,window);mediaCard(c);phoneCard(c,CARDS[PHONE][0]);
        marks(c,marks,0);
    }
    // ---- for the pages of tiles after this one (CcncHomeTiles): the same top line, ground, cards, letters and page marks ----
    private int marks=3;
    /** How many pages the home has. */
    void pages(int count){if(count!=marks&&count>0){marks=count;invalidate(0,BOTTOM,1920,720);}}
    void marks(Canvas c,int count,int lit){
        float left=960-(count*36+(count-1)*10)/2f;
        for(int i=0;i<count;i++){pen.setColor(i==lit?0xffb2b2b2:0xff353538);c.drawRoundRect(new RectF(left+i*46,690,left+36+i*46,696),3,3,pen);}
        pen.setColor(0xff000000);
    }
    void top(Canvas c){back(c,0,0,1920,TOP);if(moving&&lineInk!=null)c.drawBitmap(lineInk,0,0,pen);else line(c);}
    void ground(Canvas c,int l,int t,int r,int b){back(c,l,t,r,b);}
    Bitmap ground(){return ground;}
    /** A card from l to r, as the phone's. corners: four of CcncHomeArt.corner, from on, or none yet. */
    void card(Canvas c,int l,int r,boolean pressed,Bitmap[] corners,int from){
        glass(c,l,TOP,r,SPLIT,CcncHomeArt.GLASS_UPPER);glass(c,l,SPLIT,r,BOTTOM,CcncHomeArt.GLASS_LOWER);
        if(pressed)box(c,l,TOP,r,BOTTOM,0x0f85baff);
        edges(c,l,r,corners,from,from);
    }
    /** The line along a card and its round corners; from, to: which four of the corners belong to its left and its right end. */
    private void edges(Canvas c,int l,int r,Bitmap[] corners,int from,int to){
        box(c,l+ROUND,TOP,r-ROUND,TOP+1,CcncHomeArt.EDGE);box(c,l+ROUND,BOTTOM-1,r-ROUND,BOTTOM,CcncHomeArt.EDGE);
        box(c,l,TOP+ROUND,l+1,BOTTOM-ROUND,CcncHomeArt.EDGE);box(c,r-1,TOP+ROUND,r,BOTTOM-ROUND,CcncHomeArt.EDGE);
        if(corners!=null)for(int k=0;k<4;k++)if(corners[((k&1)==0?from:to)+k]!=null)c.drawBitmap(corners[((k&1)==0?from:to)+k],(k&1)==0?l:r-ROUND-1,(k&2)==0?TOP:BOTTOM-ROUND-1,pen);
    }
    /** The place a lifted card would take. */
    void empty(Canvas c,int l,int r,Bitmap[] corners,int from,int to){
        glass(c,l,TOP,r,SPLIT,CcncHomeArt.GLASS_UPPER);glass(c,l,SPLIT,r,BOTTOM,CcncHomeArt.GLASS_LOWER);box(c,l,TOP,r,BOTTOM,0x66000000);edges(c,l,r,corners,from,to);
    }
    /** The name of a card, at its place. */
    void name(Canvas c,String s,float x,int color){
        set(32,strong,color);float size=32;while(size>24&&text.measureText(s)>232){size-=2;text.setTextSize(size);}
        write(c,s,x,515,size,color,strong,232,0);
    }
    /** The menu or the driver's name in the top line, or 0. */
    int topAt(float x,float y){int p=at(x,y);return p==MENU||p==PROFILE?p:0;}
    private void back(Canvas c,int l,int t,int r,int b){
        if(ground==null)box(c,l,t,r,b,0xff070a10);else CcncHomeArt.ground(c,ground,0,0,new Rect(l,t,r,b));
    }
    /** The cards are of dark glass: a little of the ground shines through. */
    private void glass(Canvas c,int l,int t,int r,int b,int color){if(!laid)back(c,l,t,r,b);box(c,l,t,r,b,color);}
    /** The ground lies below the cards already (the row of cards draws it once for all of them): not a second time below each. */
    boolean laid;
    private void box(Canvas c,float l,float t,float r,float b,int color){pen.setColor(color);c.drawRect(l,t,r,b,pen);pen.setColor(0xff000000);}
    private void line(Canvas c){
        CcncHomeArt.menu(c,66.5f,46.5f);
        write(c,user,109,47,38,CcncHomeArt.INK,strong,440,0);
        String[] t=clock.split("\n",-1);if(t.length<3)return;
        write(c,t[2],960,47.5f,38,CcncHomeArt.INK,regular,460,1);
        set(kr.blackr.split.core.TopClock.DIGITS,regular,CcncHomeArt.INK);
        float x=kr.blackr.split.core.TopClock.draw(c,text,t[0],t[1],0)-kr.blackr.split.core.TopClock.SIGN;   // the real one's place, on every screen the same
        // As beside the clock on the map: a call next to the clock, the charging pad left of it (the real one has its signs here, too).
        if(calling){CcncHomeArt.call(c,x,47,CcncHomeArt.INK);x-=46;}
        if(pad==2||pad==3||pad==5){CcncHomeArt.charge(c,x,47,pad==5,CcncHomeArt.INK);x-=46;}
        if(!phone.isEmpty()){CcncHomeArt.bluetooth(c,x,47,CcncHomeArt.INK);x-=46;}
        if(wifi)CcncHomeArt.wifi(c,x,47,CcncHomeArt.INK);
    }
    private void mapCard(Canvas c,boolean window){
        if(!window)write(c,"지도를 불러오는 중입니다.",498,280,28,CcncHomeArt.SOFT,regular,800,1);
        write(c,"지도",75,515,32,CcncHomeArt.INK,strong,500,0);
        if(guiding){
            CcncHomeArt.flag(c,99,609.5f,CcncHomeArt.SOFT);
            write(c,destination,136,590,28,CcncHomeArt.SOFT,strong,540,0);
            float w=write(c,rest,136,627,28,CcncHomeArt.SOFT,regular,300,0);
            if(!arrival.isEmpty()){box(c,136+w+13,617,136+w+14.5f,637,0x59dfedfe);write(c,arrival,136+w+28,627,28,CcncHomeArt.SOFT,regular,260,0);}
        }else{
            CcncHomeArt.here(c,99,591,18,CcncHomeArt.fill(CcncHomeArt.SOFT));
            write(c,address.isEmpty()||address.endsWith("부근")?address:address+" 부근",140,591,28,CcncHomeArt.SOFT,strong,530,0);
        }
        button(c,748,594,down==HOME);int k=sign(c,748,594,down==HOME);CcncHomeArt.house(c,748,594,homeSet?CcncHomeArt.INK:CcncHomeArt.UNSET,CcncHomeArt.LOWER);if(!homeSet)CcncHomeArt.plus(c,761,607,CcncHomeArt.INK,CcncHomeArt.LOWER);c.restoreToCount(k);
        button(c,876,594,down==OFFICE);k=sign(c,876,594,down==OFFICE);CcncHomeArt.office(c,876,594,officeSet?CcncHomeArt.INK:CcncHomeArt.UNSET,CcncHomeArt.LOWER);if(!officeSet)CcncHomeArt.plus(c,889,606,CcncHomeArt.INK,CcncHomeArt.LOWER);c.restoreToCount(k);
        if(window&&ownMark){
            if(raysSeen&&!flat)plate(c);
            CcncHomeArt.car(c,CAR_X,CAR_Y,raysSeen||flat?MARK:PLATE);
        }
        if(window&&first!=null&&!passed)boxes(c);
    }
    /** The real page's mark is 81 across. Over a map laid back here, until what is around it is known, ours hides the engine's whole plate. */
    private static final float MARK=40.5f;
    private void boxes(Canvas c){
        if(second!=null){
            // The small one lies on the large one: only its upper corners are round.
            pen.setColor(0xf53a424f);Path p=new Path();p.addRoundRect(new RectF(706,129,921,186),new float[]{14,14,14,14,0,0,0,0},Path.Direction.CW);c.drawPath(p,pen);
            arrow(c,743,160.5f,36,second.direction,0xffffffff);
            number(c,second,787,158,34,28,regular);
        }
        pen.setColor(0xf5333a4a);
        if(second==null)c.drawRoundRect(new RectF(645,186,921,292),15,15,pen);
        else{Path p=new Path();p.addRoundRect(new RectF(645,186,921,292),new float[]{15,15,0,0,15,15,15,15},Path.Direction.CW);c.drawPath(p,pen);}
        arrow(c,693.5f,239,50,first.direction,CcncHomeArt.ROUTE);
        number(c,first,742,239,56,34,strong);
        pen.setColor(0xff000000);
    }
    private static void arrow(Canvas c,float x,float y,float size,float direction,int color){
        TurnSigns.draw(c,x,y,size,direction,color,0xffffffff);
    }
    private void number(Canvas c,Turn t,float x,float y,float size,float unit,Typeface face){
        set(size,face,0xffffffff);text.getTextBounds("0",0,1,ink);float base=y-(ink.top+ink.bottom)/2f;
        c.drawText(t.number,x,base,text);float w=text.measureText(t.number);
        set(unit,regular,0xffffffff);c.drawText(t.unit,x+w+unit*.24f,base,text);
    }
    private void mediaCard(Canvas c){
        Bitmap art=media.art!=null?media.art:plain;
        if(art!=null)c.drawBitmap(art,998,124,pen);
        write(c,media.name(),998,515,32,CcncHomeArt.INK,strong,540,0);
        boolean toggle=media.canToggle()||media.off();float room=toggle?280:410;
        write(c,media.first(),998,591,28,CcncHomeArt.SOFT,strong,room,0);
        write(c,media.then(),998,627,28,CcncHomeArt.SOFT,regular,room,0);
        if(toggle){
            button(c,1360,595,down==PLAY);
            int k=sign(c,1360,595,down==PLAY);if(media.playing==0||media.off())CcncHomeArt.play(c,1360,595,CcncHomeArt.INK);else CcncHomeArt.pause(c,1360,595,CcncHomeArt.INK);c.restoreToCount(k);
            float part=media.part();
            if(part>=0){Paint p=CcncHomeArt.line(CcncHomeArt.RING,5);p.setStrokeCap(Paint.Cap.BUTT);c.drawArc(new RectF(1312.5f,547.5f,1407.5f,642.5f),-90,360*part,false,p);}
        }
        button(c,1488,595,down==SOURCES);int s=sign(c,1488,595,down==SOURCES);CcncHomeArt.sources(c,1488,595,CcncHomeArt.INK,CcncHomeArt.LOWER);c.restoreToCount(s);
    }
    /** The row of cards, once it is there: it then draws and hears everything, and this page is only the way through to the live map. */
    CcncHomeTiles third;
    private boolean covered(){return third!=null&&third.pages()>0;}
    /** Rises with everything new on this page: what was kept for the way between the pages is then old. */
    int stamp;
    @Override public void invalidate(){stamp++;super.invalidate();if(third!=null)third.invalidate();}
    @Override public void invalidate(int l,int t,int r,int b){stamp++;super.invalidate(l,t,r,b);if(third!=null)third.invalidate();}
    // ---- the map and the media anywhere in that row; l: where their card begins ----
    /** The stock's live map is there to be seen. */
    boolean window(){return drawn&&map.getVisibility()==VISIBLE;}
    /** How far the live map stands to the right of its first place. */
    void mapTo(int by){if(map.getTranslationX()!=by)map.setTranslationX(by);}

    void wideCard(Canvas c,int kind,int l,Bitmap[] corners,int from,int to,int live){
        int i=kind==HomeTiles.MAP?MAP:MEDIA,r=l+CARDS[i][1]-CARDS[i][0];boolean window=i==MAP&&live!=0;
        if(i==MAP){if(live!=1)box(c,l,TOP,r,SPLIT,0xff111a26);if(live==2)still(c,l,r);}
        else{
            glass(c,l,TOP,r,SPLIT,CcncHomeArt.GLASS_UPPER);
            if(media.blur!=null||plainBlur!=null){pen.setAlpha(77);c.drawBitmap(media.art!=null&&media.blur!=null?media.blur:plainBlur,null,new RectF(l,TOP,r,SPLIT),pen);pen.setAlpha(255);}
        }
        glass(c,l,SPLIT,r,BOTTOM,CcncHomeArt.GLASS_LOWER);
        if(down==MAP_CARD+i)box(c,l,i==MAP?SPLIT:TOP,r,BOTTOM,0x0f85baff);
        edges(c,l,r,corners,from,to);
        Bitmap ink=moving?inks[i]:null;if(ink!=null){c.drawBitmap(ink,l,TOP,pen);return;}
        int save=c.save();c.translate(l-CARDS[i][0],0);
        if(i==MAP)mapCard(c,window);else mediaCard(c);
        c.restoreToCount(save);
    }
    // ---- the way between the pages: words and signs were drawn once, before the finger moved them; a picture is moved, nothing is drawn anew
    private static final int PROJECTED=3;private final Bitmap[] inks=new Bitmap[4];private Bitmap lineInk;private int inked=-1;
    /** The pages are on their way. */
    boolean moving;
    void ready(){
        if(lineInk!=null&&inked==stamp)return;
        int was=down;boolean way=moving;down=0;moving=false;
        try{
            for(int i=0;i<4;i++){
                if(i==PROJECTED&&projected==HomeTiles.NONE)continue;
                int k=Math.min(i,PHONE);   // a projected phone's card is as large as the phone's
                if(inks[i]==null)inks[i]=Bitmap.createBitmap(CARDS[k][1]-CARDS[k][0],BOTTOM-TOP,Bitmap.Config.ARGB_8888);else inks[i].eraseColor(0);
                Canvas c=new Canvas(inks[i]);c.translate(-CARDS[k][0],-TOP);
                if(i==PROJECTED)projectionCard(c,CARDS[k][0],projectedTitle);else if(i==MAP)mapCard(c,window());else if(i==MEDIA)mediaCard(c);else phoneCard(c,CARDS[PHONE][0]);
            }
            if(lineInk==null)lineInk=Bitmap.createBitmap(1920,TOP,Bitmap.Config.ARGB_8888);else lineInk.eraseColor(0);
            line(new Canvas(lineInk));inked=stamp;
        }catch(OutOfMemoryError e){forget();}
        finally{down=was;moving=way;}
    }
    void forget(){java.util.Arrays.fill(inks,null);lineInk=null;inked=-1;}
    /** The map as it is at this moment, where it stands now. */
    private void still(Canvas c,int l,int r){
        Bitmap b=map.getBitmap();if(b==null)return;
        int save=c.save();c.clipRect(l,TOP,r,SPLIT);c.translate(map.getLeft(),map.getTop());c.concat(map.getMatrix());
        Paint p=dark?night():new Paint();p.setFilterBitmap(true);c.drawBitmap(b,0,0,p);c.restoreToCount(save);b.recycle();
    }
    static int width(int kind){int i=kind==HomeTiles.MAP?MAP:kind==HomeTiles.MEDIA?MEDIA:PHONE;return CARDS[i][1]-CARDS[i][0];}
    /** What of the map's or the media's card lies under a finger; x: from the card's left edge. */
    int part(int kind,float x,float y){return at(x+CARDS[kind==HomeTiles.MAP?MAP:MEDIA][0],y);}
    /** The finger is on this part; 0: on none. */
    void finger(int part){if(part!=down){down=part;invalidate();}}
    void phoneCard(Canvas c,int l){
        if(moving&&inks[PHONE]!=null){c.drawBitmap(inks[PHONE],l,TOP,pen);return;}
        CcncHomeArt.phone(c,l+146,280);
        write(c,"전화",l+30,515,32,CcncHomeArt.INK,strong,232,0);
        String name=phone.isEmpty()?projectedPhone:phone;
        if(name.isEmpty())write(c,"연결 안 됨",l+30,591,28,CcncHomeArt.SOFT,strong,232,0);else two(c,name,l+30,591,strong,CcncHomeArt.INK,false);
    }
    /** A phone's name, on two lines where it is long, as on the real page; low: one line stands where the second one would. */
    private void two(Canvas c,String s,float x,float y,Typeface face,int color,boolean low){
        set(28,face,color);int at=HomeTiles.cut(s,text.breakText(s,true,232,null));if(low&&at>=s.length())y+=36;
        write(c,s.substring(0,at),x,y,28,color,face,240,0);
        if(at<s.length()){write(c,s.substring(at).trim(),x,y+36,28,color,face,232,0);}
        thicker=0;
    }
    private static final float GEAR_X=146,GEAR_Y=595;private static final int CLOSE=64;
    private Path carplaySign,autoSign,gearSign;private String projectedTitle="";
    /** The phone projection's card while a phone is projected, as on the real page: its sign and the phone's name above, what it is and the gear below. */
    void projectionCard(Canvas c,int l,String title){
        projectedTitle=title;
        if(moving&&inks[PROJECTED]!=null){c.drawBitmap(inks[PROJECTED],l,TOP,pen);return;}
        if(gearSign==null){carplaySign=CcncHomeShapes.path(CcncHomeShapes.CARPLAY);autoSign=CcncHomeShapes.path(CcncHomeShapes.ANDROID_AUTO);gearSign=CcncHomeShapes.path(CcncHomeShapes.GEAR);}
        Paint ink=CcncHomeArt.fill(CcncHomeArt.INK);
        int save=c.save();c.translate(l+146,279.5f);c.drawPath(projected==HomeTiles.CARPLAY?carplaySign:autoSign,ink);c.restoreToCount(save);
        two(c,projectedPhone,l+30,391,regular,0x99ffffff,true);
        name(c,title,l+30,CcncHomeArt.INK);
        button(c,l+GEAR_X,GEAR_Y,down==GEAR);save=sign(c,l+GEAR_X,GEAR_Y,down==GEAR);c.translate(l+GEAR_X,GEAR_Y);c.drawPath(gearSign,ink);c.restoreToCount(save);
    }
    /** The gear, or 0: the card itself. x: from the card's left edge. */
    int projectionPart(float x,float y){return projected!=HomeTiles.NONE&&Math.abs(x-GEAR_X)<CLOSE&&Math.abs(y-GEAR_Y)<CLOSE?GEAR:0;}
    private void button(Canvas c,float x,float y,boolean pressed){
        Paint p=CcncHomeArt.line(CcncHomeArt.COPPER,2);if(pressed)p.setAlpha(153);c.drawCircle(x,y,49,p);
    }
    /**
     * Before the sign of a round button: pressed, the real one shows the sign at 60 % too (hom_ic_widget_*_p), as one picture, so
     * its parts do not show through each other. Gives back what restoreToCount takes.
     */
    private int sign(Canvas c,float x,float y,boolean pressed){
        return pressed?c.saveLayerAlpha(new RectF(x-40,y-40,x+40,y+40),153,Canvas.ALL_SAVE_FLAG):c.save();
    }
    /**
     * The real page writes its names half bold; the car has only a regular and a bold face, so the regular one gets a hair line
     * around it (measured: as much ink as the real letters have). For the next write only.
     */
    private void medium(float line){thicker=line;}
    private float thicker;
    private void set(float size,Typeface face,int color){

        text.setTypeface(thicker>0&&face==regular?kr.blackr.split.core.Fonts.medium(face):face);text.setTextSize(size);text.setColor(color);
        text.setStyle(thicker>0?Paint.Style.FILL_AND_STROKE:Paint.Style.FILL);text.setStrokeWidth(thicker);text.setStrokeJoin(Paint.Join.ROUND);thicker=0;
    }
    /** y: the middle of the letters. align 0 left, 1 middle, 2 right. Gives the width back. */
    private float write(Canvas c,String s,float x,float y,float size,int color,Typeface face,float room,int align){
        if(s==null||s.isEmpty())return 0;
        set(size,face,color);
        if(text.measureText(s)>room)s=s.substring(0,text.breakText(s,true,room-text.measureText("…"),null)).trim()+"…";
        float w=text.measureText(s);char k=s.charAt(0);
        text.getTextBounds(k>='0'&&k<='9'?"0":"가",0,1,ink);
        c.drawText(s,align==0?x:align==1?x-w/2:x-w,y-(ink.top+ink.bottom)/2f,text);
        return w;
    }

    // ---- fingers ----
    @Override public boolean onTouchEvent(MotionEvent e){
        float x=e.getX(),y=e.getY();
        switch(e.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                if(drawn&&x>=44&&x<952&&y>=TOP&&y<SPLIT)return false;   // the stock's own map gets it
                downX=x;downY=y;down=at(x,y);invalidate();return true;
            case MotionEvent.ACTION_MOVE:
                if(down!=0&&(Math.abs(x-downX)>30||Math.abs(y-downY)>30)){down=0;invalidate();}
                return true;
            case MotionEvent.ACTION_UP:
                int was=down;down=0;invalidate();
                if(was!=0&&was==at(x,y))try{playSoundEffect(android.view.SoundEffectConstants.CLICK);press(was);}catch(RuntimeException f){Log.w(CcncHome.TAG,"press "+was,f);}
                return true;
            default:
                if(down!=0){down=0;invalidate();}
                return true;
        }
    }
    private int at(float x,float y){
        if(x>=44&&x<952&&y>=TOP&&y<SPLIT)return MAP_CARD;
        for(int[] p:PARTS)if(x>=p[1]&&x<p[3]&&y>=p[2]&&y<p[4]&&(p[0]!=PLAY||media.canToggle()||media.off()))return p[0];
        return 0;
    }
    void press(int part){
        Log.i(CcncHome.TAG,"press "+part);
        switch(part){
            case MENU:activity.openOptionsMenu();break;
            case PROFILE:activity.sendBroadcast(new Intent("com.mobis.systemui.avnstatusbar.PROFILE_CLICKED"));break;
            case HOME:place(1,homeSet);break;
            case OFFICE:place(2,officeSet);break;
            case PLAY:media.toggle();break;
            case SOURCES:media.sources();break;
            case MAP_CARD:map.performClick();break;
            case MEDIA_CARD:media.open();break;
            case PHONE_CARD:kr.blackr.split.media.CarPlayControlBridge.phone(activity,new Runnable(){@Override public void run(){
                activity.startActivity(new Intent(Intent.ACTION_MAIN).setClassName("com.hkmc.bluetooth","com.android.contacts.DialtactsActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}});break;
            // "기기 연결 설정", started as the stock's own settings start it (Settings_W). Phone Projection's own page only says "not while connected" now.
            case GEAR:activity.startActivity(new Intent("android.settings.HKMC_BLUETOOTH_SETTINGS").setClassName("com.android.btsettings","com.android.settings2.bluetooth.BluetoothSettings")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("from_phone",true));break;
            default:
        }
    }
    /** 1 home, 2 the office: go there, or the navigation's page to save it when there is none. */
    private void place(int which,boolean set){
        activity.sendBroadcast(set?new Intent("android.intent.action.VIT_NOTI_MEMORY_POINT").setPackage(NAVI).putExtra("Value1",which).putExtra("Value2",2)
                :new Intent("android.action.VIT_REQ_FAVORITE_EDIT_SCREEN").setPackage(NAVI).putExtra("Value1",which));
    }
}
