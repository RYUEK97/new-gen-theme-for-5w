/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.AudioManager;
import android.os.Handler;
import android.os.IBinder;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import java.util.Locale;
import kr.blackr.split.media.CarPlayControlBridge;

/** What plays, for the media card of the home screen: from the same broadcasts the stock's own media widget there reads. */
final class CcncHomeMedia {
    interface Seen {void media(CcncHomeMedia media);}
    private static final String REQUEST="com.hkmc.request.widgetupdate",CHANGED="com.hkmc.intent.action.MODE_CHANGED";
    private static final String GATE="com.hkmc.av.app.mediagate";
    /** The source's number in the car's mode service, its name on the card, its app, its broadcast. */
    private static final Object[][] FROM={
        {2,"FM","com.hkmc.av.app.radioge","com.hkmc.radio.widgetupdate"},{3,"FM","com.hkmc.av.app.radioge","com.hkmc.radio.widgetupdate"},{4,"AM","com.hkmc.av.app.radioge","com.hkmc.radio.widgetupdate"},
        {49,"USB 음악","com.daudio.av.app.usbmusic","com.hkmc.audio.usb.widgetupdate"},{54,"블루투스 오디오","com.daudio.av.app.btaudio.ui","com.hkmc.audio.btaudio.widgetupdate"},
        {115,"Apple CarPlay","com.daudio.app.dipo","com.hkmc.dipoaudio.widgetupdate"},{116,"Android Auto","com.google.android.projection.sink","com.hkmc.gpmaudio.widgetupdate"},
        {129,"자연의 소리","com.hkmc.av.app.naturesound","com.hkmc.nature_sound.widgetupdate"},
        {131,"지니뮤직","com.daudio.app.musicstreaming","com.hkmc.genie_music.widgetupdate"},{132,"멜론","com.daudio.app.musicstreaming","com.hkmc.melon_music.widgetupdate"}};
    private static final int BLUETOOTH=54,CARPLAY=115,NATURE=129;
    /** The picture's side on the card. */
    static final int SIDE=310;
    private final Context context;private final Handler ui,worker;private final Seen seen;
    private Object modes,power;
    private boolean watched,listening,off;
    private int mode=-1,turn;
    private String title,second;private long at=-1,length=-1;   // both as the source counts them; only their ratio is used
    private long pressed;
    /** Read by the card on the main thread: the picture with round corners and the same as a small blur; null: none. */
    Bitmap art,blur;
    /** 1 plays, 0 stands still, -1 not said. */
    int playing=-1;
    // Asked again after another screen, the phone's music app says the song but not its picture: the one of before is still right.
    // While the card is not to be seen only the song's name and its picture as sent are kept: the phone sends the picture once.
    private static String heard,heardFrom;private static byte[] heardArt;private boolean aside;
    private static String keptTitle;private static Bitmap keptArt,keptBlur;private static int keptMode;   // static: day and night make the home screen anew

    CcncHomeMedia(Context context,Handler ui,Handler worker,Seen seen){this.context=context;this.ui=ui;this.worker=worker;this.seen=seen;}

    // ---- what the card says ----
    String name(){Object[] x=source();return x==null||off()?"미디어":(String)x[1];}   // off: as the real page, "미디어" over "Off"
    String first(){
        if(off||mode<=0)return mode==-2?"":"Off";
        if(title!=null&&!title.trim().isEmpty())return title.trim();
        return radio()||source()==null?"":"타이틀 정보 없음";
    }
    String then(){return off||mode<=0||second==null?"":second.trim();}
    boolean radio(){return !off&&mode>=2&&mode<=4;}
    boolean off(){return off||mode<=0;}
    boolean canToggle(){return source()!=null&&(off||mode>4);}
    /** How much of the song is over, 0..1; below 0 when it is not known. */
    float part(){return !off&&mode>4&&mode!=NATURE&&title!=null&&length>0&&at>=0&&at<=length?(float)((double)at/length):-1;}

    /** Only while the card is on the screen. */
    void watch(boolean yes){
        if(yes==watched)return;
        watched=yes;
        if(yes){
            IntentFilter f=new IntentFilter(CHANGED);
            for(Object[] x:FROM)if(!f.hasAction((String)x[3]))f.addAction((String)x[3]);
            try{context.registerReceiver(got,f);listening=true;}catch(RuntimeException e){Log.w(CcncHome.TAG,"media",e);}
            if(!aside)try{
                IntentFilter g=new IntentFilter();for(Object[] x:FROM)if((Integer)x[0]>4&&(Integer)x[0]!=NATURE)g.addAction((String)x[3]);
                context.registerReceiver(away,g);aside=true;
            }catch(RuntimeException e){Log.w(CcncHome.TAG,"media",e);}
            mode=-2;at=length=-1;worker.post(look);
        }else{
            worker.removeCallbacks(look);
            if(mode>4&&title!=null){keptTitle=title;keptArt=art;keptBlur=blur;keptMode=mode;}
            if(listening){listening=false;try{context.unregisterReceiver(got);}catch(RuntimeException ignored){}}
        }
    }
    /** The page is taken away. */
    void end(){if(aside){aside=false;try{context.unregisterReceiver(away);}catch(RuntimeException ignored){}}}
    private final BroadcastReceiver away=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        if(watched)return;
        try{
            String t=i.getStringExtra("filename");
            if(t!=null&&!(t.equals(heard)&&i.getAction().equals(heardFrom))){heard=t;heardFrom=i.getAction();heardArt=null;}
            if(i.hasExtra("artwork_index")&&i.getIntExtra("albumart_type",1)==0)heardArt=null;
            else if(i.hasExtra("artwork_raw_image"))heardArt=i.getByteArrayExtra("artwork_raw_image");
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"media",e);}
    }};
    private final Runnable look=new Runnable(){@Override public void run(){
        final int m=readMode();final boolean o=readOff();
        ui.post(new Runnable(){@Override public void run(){
            if(!watched||m==mode&&o==off)return;
            mode=m;off=o;fresh(null);playing=-1;ask();seen.media(CcncHomeMedia.this);
        }});
        worker.removeCallbacks(this);worker.postDelayed(this,2000);
    }};
    private void fresh(String next){title=next;second=null;art=blur=null;at=length=-1;turn++;}
    private final BroadcastReceiver got=new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){
        try{
            if(CHANGED.equals(i.getAction())){worker.removeCallbacks(look);worker.post(look);return;}
            Object[] x=source();if(off||x==null||!x[3].equals(i.getAction()))return;
            if(mode<5){
                if(i.hasExtra("frq_total")){
                    float f=i.getFloatExtra("frq_total",0);String t=String.format(Locale.US,f>=200?"%.0f":"%.1f",f);
                    if(!t.equals(title))fresh(t);
                }
                if(i.hasExtra("broad_name"))second=i.getStringExtra("broad_name");
            }else{
                String key=mode==NATURE?"title":"filename";
                if(i.hasExtra(key)){
                    String t=i.getStringExtra(key);
                    if(t!=null&&!t.equals(title)){
                        Bitmap a=art,b=blur;boolean later=mode==BLUETOOTH||mode==CARPLAY;fresh(t);
                        if(later){art=a;blur=b;}   // its picture comes after it: the one of before stays so long
                        if(t.equals(keptTitle)&&mode==keptMode){art=keptArt;blur=keptBlur;}
                        if(heardArt!=null&&t.equals(heard)&&x[3].equals(heardFrom))picture(heardArt);
                    }
                }
                if(i.hasExtra("artist_name"))second=i.getStringExtra("artist_name");
                if(i.hasExtra("playstate")){int s=i.getIntExtra("playstate",-1);if(s==1)playing=1;else if(s==0||s==2)playing=0;}
                at=number(i,"audio_current_time",at);length=number(i,"audio_total_time",length);
            }
            if(i.hasExtra("artwork_index")&&i.getIntExtra("albumart_type",1)==0){art=blur=null;turn++;}   // one of the stock's own landscapes, for a song without a picture
            else if(i.hasExtra("artwork_raw_image"))picture(i.getByteArrayExtra("artwork_raw_image"));
            seen.media(CcncHomeMedia.this);
        }catch(RuntimeException e){Log.w(CcncHome.TAG,"media",e);}
    }};
    private void picture(final byte[] bytes){
        if(bytes==null||bytes.length==0){art=blur=null;return;}
        final int t=turn;
        worker.post(new Runnable(){@Override public void run(){
            Bitmap card=null,small=null;
            try{
                BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
                for(o.inSampleSize=1;Math.min(o.outWidth,o.outHeight)/(o.inSampleSize*2)>=SIDE;)o.inSampleSize*=2;
                o.inJustDecodeBounds=false;Bitmap raw=BitmapFactory.decodeByteArray(bytes,0,bytes.length,o);
                if(raw!=null){card=CcncHomeArt.cover(raw);small=CcncHomeArt.blur(raw);raw.recycle();}
            }catch(RuntimeException | OutOfMemoryError ignored){card=small=null;}
            final Bitmap a=card,b=small;
            ui.post(new Runnable(){@Override public void run(){if(t==turn){art=a;blur=b;seen.media(CcncHomeMedia.this);}}});
        }});
    }
    /** The sources send their place in the song by themselves, about once a second while it plays: nothing here counts on. */
    private static long number(Intent i,String key,long old){
        if(!i.hasExtra(key))return old;
        Object v=i.getExtras().get(key);
        if(v instanceof Number)return ((Number)v).longValue();
        long n=0;try{for(String w:String.valueOf(v).split(":"))n=n*60+Long.parseLong(w.trim());}catch(NumberFormatException e){return -1;}   // "215" or "3:35"
        return n;
    }
    private Object[] source(){for(Object[] x:FROM)if((Integer)x[0]==mode)return x;return null;}
    private void ask(){
        Object[] x=source();if(x==null||off)return;
        try{context.sendBroadcast(new Intent(REQUEST).setPackage((String)x[2]));}catch(RuntimeException ignored){}
    }

    // ---- presses ----
    void toggle(){
        final int m=mode;final long now=SystemClock.elapsedRealtime();
        if(!canToggle()&&!off()||now-pressed<400)return;
        pressed=now;
        if(off()){start(m);return;}
        worker.post(new Runnable(){@Override public void run(){
            try{
                if(m==CARPLAY){CarPlayControlBridge.request(context);return;}
                if(m==BLUETOOTH){context.sendBroadcast(new Intent(HomeTurnRelay.TOGGLE).setPackage(HomeTurnRelay.NAVI).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY));return;}
                AudioManager audio=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);long when=SystemClock.uptimeMillis();
                audio.dispatchMediaKeyEvent(new KeyEvent(when,when,KeyEvent.ACTION_DOWN,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,0));
                audio.dispatchMediaKeyEvent(new KeyEvent(when,SystemClock.uptimeMillis(),KeyEvent.ACTION_UP,KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,0));
            }catch(RuntimeException e){Log.w(CcncHome.TAG,"play / pause",e);}
        }});
    }
    /** The screen of what plays, as a press on the stock's own widget opens it; the list of the sources when nothing does. */
    void open(){
        final int m=mode;final boolean o=off;
        worker.post(new Runnable(){@Override public void run(){
            if(o||m<=0||!launch(m))sources();
        }});
    }
    /** Off: the source of before comes on again, with its screen. */
    private void start(final int m){worker.post(new Runnable(){@Override public void run(){if(m<=0||!launch(m))sources();}});}
    private boolean launch(int m){
        try{modes().getClass().getMethod("launchModeByWidget",int.class,boolean.class,String.class,String.class).invoke(modes(),m,true,CcncHome.SCREEN,CcncHome.PACKAGE);return true;}
        catch(Exception e){Log.w(CcncHome.TAG,"media screen",e);return false;}
    }
    void sources(){
        try{context.startActivity(new Intent(Intent.ACTION_MAIN).setClassName(GATE,GATE+".MediaGateActivity").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}
        catch(RuntimeException e){Log.w(CcncHome.TAG,"media sources",e);}
    }

    // ---- the car's services, on the worker ----
    private Object modes()throws Exception{
        if(modes!=null&&((android.os.IInterface)modes).asBinder().isBinderAlive())return modes;
        IBinder b=(IBinder)Class.forName("android.os.ServiceManager").getMethod("checkService",String.class).invoke(null,"com.hkmc.micom.mode");
        if(b==null)throw new IllegalStateException("no mode service");
        return modes=Class.forName("com.hkmc.mode.IModeManager$Stub",false,context.getClassLoader()).getMethod("asInterface",IBinder.class).invoke(null,b);
    }
    private int readMode(){try{return (Integer)modes().getClass().getMethod("getCurrentMode").invoke(modes());}catch(Exception e){return -1;}}
    private boolean readOff(){
        try{
            if(power==null)power=Class.forName("com.hkmc.power.MicomPowerManager",false,context.getClassLoader()).getConstructor(Context.class).newInstance(context);
            return Boolean.TRUE.equals(power.getClass().getMethod("isAvDisabled").invoke(power));
        }catch(Exception e){return false;}
    }
}
