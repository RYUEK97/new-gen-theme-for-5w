/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.res.Configuration;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.os.Binder;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/** Media changes outside navigation; projection screens and the navigation host use their own UI. */
final class GlobalMediaNotice {
 private final ModContext mod;private final LoadedApp app;private final Context context;private final Handler ui=new Handler(Looper.getMainLooper());
 private int pendingMode=Integer.MIN_VALUE,lastMode=Integer.MIN_VALUE,cacheMode=Integer.MIN_VALUE;private String lastTitle,lastArtist,pendingTitle,pendingArtist,cachedTitle,cachedArtist;private byte[] pendingArt;private WindowManager wm;private FrameLayout root;private LinearLayout panel;



 static final int NOTICE_WIDTH=470;

 static final int COVER_PX=128;
 static final long ART_WAIT_MS=600,REPEAT_MS=8000;private byte[] seenArt,shownArt;private long shownAt;private boolean presented;private String artArtist;private TextView shownArtist;private String artSong;private byte[] artBytes;private long artAt,pendingAt;private ImageView cover;private String shownTitle;


 /** The player makes the cover only after it has said the new song. With the cover, or the word that there is none, the notice comes at once; else after this, and the cover slides in. */
 static final long USB_WAIT_MS=1000;
 static final int USB=49;private static final String USB_APP="com.daudio.av.app.usbmusic";
 private final UsbCover usb=new UsbCover();private java.util.concurrent.ExecutorService worker;private java.util.List<int[]> stockPictures;
 private byte[] usbArt,usbSmall;private String usbTitle;private Bitmap usbPicture;private boolean usbMade;
 private final Runnable usbLook=new Runnable(){public void run(){usbLook();}};
 private final Runnable present=new Runnable(){public void run(){show();}};
 private final Runnable hide=new Runnable(){public void run(){if(panel==null)return;final View old=panel;old.animate().translationY(85).setDuration(350).withEndAction(new Runnable(){public void run(){if(panel==old)remove();}}).start();}};
 private final Runnable check=new Runnable(){public void run(){if(root==null)return;if(!mod.enabled()||!allowedForeground()){remove();return;}ui.postDelayed(this,200);}};
 private GlobalMediaNotice(ModContext m,LoadedApp a){mod=m;app=a;context=a.context;}
 static void install(ModContext mod,LoadedApp app){if(app.context==null)return;try{GlobalMediaNotice n=new GlobalMediaNotice(mod,app);n.register();n.hookBluetooth();n.hookStreamingArt();n.hookUsbArt();}catch(RuntimeException e){mod.log("Global media notice unavailable");}catch(LinkageError e){mod.log("Global media notice unavailable");}}
 private void register(){IntentFilter f=new IntentFilter();f.addAction("com.hkmc.radio.widgetupdate");f.addAction("com.hkmc.audio.usb.widgetupdate");f.addAction("com.hkmc.dipoaudio.widgetupdate");f.addAction("com.hkmc.gpmaudio.widgetupdate");f.addAction("com.hkmc.genie_music.widgetupdate");f.addAction("com.hkmc.melon_music.widgetupdate");context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context c,Intent i){receive(i);}},f);}
 private boolean accepted(int mode,String action){return (mode==2||mode==3||mode==4)&&"com.hkmc.radio.widgetupdate".equals(action)||mode==49&&"com.hkmc.audio.usb.widgetupdate".equals(action)||mode==115&&"com.hkmc.dipoaudio.widgetupdate".equals(action)||mode==116&&"com.hkmc.gpmaudio.widgetupdate".equals(action)||mode==131&&"com.hkmc.genie_music.widgetupdate".equals(action)||mode==132&&"com.hkmc.melon_music.widgetupdate".equals(action);}
 private void receive(Intent intent){try{if(!mod.enabled()||intent==null)return;int mode=AndroidRealMode.read(app.classLoader);if(!accepted(mode,intent.getAction()))return;if(cacheMode!=mode){cacheMode=mode;cachedTitle=null;cachedArtist=null;}
  if(mode==2||mode==3||mode==4){if(intent.hasExtra("frq_total")){float f=intent.getFloatExtra("frq_total",Float.NaN);if(!Float.isNaN(f)&&!Float.isInfinite(f)){String band=intent.getStringExtra("radio_mode");String name=(band==null?"FM":band)+" "+String.format(java.util.Locale.US,"%.1f",f);if(!name.equals(cachedTitle))cachedArtist=null;cachedTitle=name;}}if(intent.hasExtra("broad_name"))cachedArtist=intent.getStringExtra("broad_name");}
  else{if(intent.hasExtra("filename")){String name=intent.getStringExtra("filename");if(name==null||!name.equals(cachedTitle))cachedArtist=null;cachedTitle=name;}if(intent.hasExtra("artist_name"))cachedArtist=intent.getStringExtra("artist_name");}
  byte[] art=intent.getByteArrayExtra("artwork_raw_image");if(art!=null&&(art.length==0||art.length>524288))art=null; if(mode==USB)usbHeard(intent);update(mode,cachedTitle,cachedArtist,art);
 }catch(RuntimeException ignored){}catch(LinkageError ignored){}}
 private void hookBluetooth(){try{Class<?> status=Class.forName("com.hkmc.splitaidl.BtAudioSplitStatus",false,app.classLoader),receiver=Class.forName("com.mobis.splitscreen.right.k.w",false,app.classLoader);final Field title=status.getDeclaredField("mSongTitle"),artist=status.getDeclaredField("mArtistName");title.setAccessible(true);artist.setAccessible(true);Method m=receiver.getDeclaredMethod("updateBtAudioSplitStatus",status);m.setAccessible(true);Bridge.hookMethod(m,new MethodHook(){@Override protected void beforeHookedMethod(Param p){try{if(!mod.enabled()||Binder.getCallingUid()!=1000||p.args==null||p.args.length!=1||AndroidRealMode.read(app.classLoader)!=54)return;final String name=(String)title.get(p.args[0]),performer=(String)artist.get(p.args[0]);ui.post(new Runnable(){public void run(){update(54,name,performer,null);}});}catch(Exception ignored){}catch(LinkageError ignored){}}});}catch(Exception e){mod.log("Global Bluetooth notice unavailable");}catch(LinkageError e){mod.log("Global Bluetooth notice unavailable");}}
 private void update(int mode,String name,String performer,byte[] art){if(name==null||name.trim().isEmpty()||name.length()>256||(performer!=null&&performer.length()>256))return;if(mode!=lastMode){ui.removeCallbacks(present);pendingTitle=null;remove();lastMode=mode;lastTitle=name;lastArtist=performer;return;}boolean changed=lastTitle!=null&&(!name.equals(lastTitle)||!same(performer,lastArtist));lastTitle=name;lastArtist=performer;


  // follows about 0.1 s later under the new title, when it is not too large (it was dropped above 128 KB). When the
  // next skip is pressed a blank cover (18307 bytes) is sent under the outgoing title. So a cover belongs to the
  // notice only when it comes under that notice's own title, and the first one stays.
  boolean newArt=art!=null&&!Arrays.equals(art,seenArt);
  if(newArt)seenArt=art.clone();
  if(changed||newArt)android.util.Log.i("ccNCMediaNotice","update mode="+mode+" title="+length(name)+" artist="+length(performer)+" art="+(art==null?-1:art.length)+" changed="+changed+" up="+(root!=null)+" same="+name.equals(shownTitle));
  if(art!=null&&!changed){
   if(!presented&&name.equals(pendingTitle)&&pendingArt==null){pendingArt=art.clone();android.util.Log.i("ccNCMediaNotice","cover for pending "+art.length);}
   else if(root!=null&&cover!=null&&name.equals(shownTitle)&&shownArt==null){Bitmap b=decode(art);if(b!=null){cover.setImageBitmap(b);shownArt=art;android.util.Log.i("ccNCMediaNotice","cover filled "+art.length);}}
  }
  if(!changed)return;

  // For the title already on the notice (or just shown) only the artist line is filled in; it is not shown again.
  if(name.equals(shownTitle)&&android.os.SystemClock.elapsedRealtime()-shownAt<REPEAT_MS){String who=real(mode==115?BottomMediaView.CarPlayBadge.artist(performer):performer);pendingArtist=who;return;}
  presented=false;pendingMode=mode;pendingTitle=name;pendingArtist=real(mode==115?BottomMediaView.CarPlayBadge.artist(performer):performer);if(pendingArtist==null&&(mode==131||mode==132)&&matches(artSong,name))pendingArtist=real(artArtist);pendingArt=art==null?null:art.clone();pendingAt=android.os.SystemClock.elapsedRealtime();boolean streaming=mode==131||mode==132;if(pendingArt==null&&streaming&&artBytes!=null&&matches(artSong,name))pendingArt=artBytes;ui.removeCallbacks(present);ui.postDelayed(present,pendingArt==null&&streaming?ART_WAIT_MS:mode==USB&&!(usbMade&&name.equals(usbTitle))?USB_WAIT_MS:250);}
 private static boolean matches(String a,String b){if(a==null||b==null)return false;a=a.trim();b=b.trim();return a.length()>0&&b.length()>0&&(a.equals(b)||a.contains(b)||b.contains(a));}
 private void hookStreamingArt(){try{final Class<?> status=Class.forName("com.hkmc.splitaidl.MusicStreamingSplitStatus",false,app.classLoader);Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,app.classLoader);final Field image=status.getDeclaredField("mAlbumArt"),title=status.getDeclaredField("mSongTitle"),singer=status.getDeclaredField("mArtistName");image.setAccessible(true);title.setAccessible(true);singer.setAccessible(true);Method m=owner.getDeclaredMethod("updateMusicStreamingSplitStatus",status);m.setAccessible(true);Bridge.hookMethod(m,new MethodHook(){@Override protected void beforeHookedMethod(Param p){try{if(!mod.enabled()||Binder.getCallingUid()!=1000||p.args==null||p.args.length!=1||!status.isInstance(p.args[0]))return;int mode=AndroidRealMode.read(app.classLoader);if(mode!=131&&mode!=132)return;Object a=image.get(p.args[0]),n=title.get(p.args[0]),who=singer.get(p.args[0]);if(!(n instanceof String))return;byte[] raw=a instanceof byte[]?(byte[])a:null;final byte[] data=raw!=null&&raw.length>=32&&raw.length<=524288?raw.clone():null;final String song=(String)n,artist=who instanceof String?(String)who:null;ui.post(new Runnable(){public void run(){artistArrived(song,artist);if(data!=null)artArrived(song,data);}});}catch(Exception ignored){}catch(LinkageError ignored){}}});}catch(Exception e){mod.log("media notice artwork unavailable");}catch(LinkageError e){mod.log("media notice artwork unavailable");}}
 private void hookUsbArt(){try{final Class<?> status=Class.forName("com.hkmc.splitaidl.MediaSplitStatus",false,app.classLoader);Class<?> owner=Class.forName("com.mobis.splitscreen.right.k.w",false,app.classLoader);final Field image=status.getDeclaredField("mAlbumArt"),title=status.getDeclaredField("mSongTitle"),source=status.getDeclaredField("mCurrentMode");image.setAccessible(true);title.setAccessible(true);source.setAccessible(true);Method m=owner.getDeclaredMethod("updateMediaSplitStatus",status);m.setAccessible(true);final int player=context.getPackageManager().getApplicationInfo(USB_APP,0).uid;
  // Every second on the stock thread: nothing but a comparison when the song and its cover are the same.
  Bridge.hookMethod(m,new MethodHook(){@Override protected void beforeHookedMethod(Param p){try{if(!mod.enabled()||Binder.getCallingUid()!=player||p.args==null||p.args.length!=1||!status.isInstance(p.args[0])||source.getInt(p.args[0])!=USB)return;if(usb.status((String)title.get(p.args[0]),(byte[])image.get(p.args[0])))ui.post(usbLook);}catch(Exception ignored){}catch(LinkageError ignored){}catch(OutOfMemoryError ignored){}}});}catch(Exception e){mod.log("USB cover unavailable");}catch(LinkageError e){mod.log("USB cover unavailable");}}
 /** The player's widget broadcast: a new title, or the file whose cover it has made. It also says that file when the bottom bar asks for the song, so the bar gets the cover again. */
 private void usbHeard(Intent intent){boolean named=intent.hasExtra("filename");String made=intent.getStringExtra("artwork_uri");if(!named&&made==null)return;String name=intent.getStringExtra("filename");usb.broadcast(named?name==null?"":name:null,made,android.os.SystemClock.elapsedRealtime());ui.post(usbLook);if(made!=null){ui.postDelayed(usbLook,UsbCover.SETTLE_MS+20);if(usbMade&&usbTitle.equals(usb.song()))usbToBar();}}
 private void usbLook(){final String song=usb.song();final byte[] art=usb.of(song,android.os.SystemClock.elapsedRealtime());if(art==null||art==usbArt&&song.equals(usbTitle))return;
  usbArt=art;usbTitle=song;usbMade=false;usbPicture=null;usbSmall=null;if(art==UsbCover.NONE){usbReady(song,art,null,null);return;}
  if(worker==null)worker=java.util.concurrent.Executors.newSingleThreadExecutor(new java.util.concurrent.ThreadFactory(){public Thread newThread(Runnable r){Thread t=new Thread(r,"neev-usb-cover");t.setDaemon(true);return t;}});
  worker.execute(new Runnable(){public void run(){Bitmap b=null;byte[] small=null;try{b=decode(art);if(b!=null&&stockPicture(b))b=null;if(b!=null){java.io.ByteArrayOutputStream o=new java.io.ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.PNG,100,o);small=o.toByteArray();}}catch(RuntimeException e){b=null;}catch(OutOfMemoryError e){b=null;}final Bitmap picture=b;final byte[] bytes=b==null?null:small;ui.post(new Runnable(){public void run(){usbReady(song,art,picture,bytes);}});}});}
 private void usbReady(String song,byte[] art,Bitmap b,byte[] small){if(art!=usbArt||!song.equals(usbTitle))return;usbMade=true;usbPicture=b;usbSmall=small;android.util.Log.i("ccNCMediaNotice","usb cover title="+length(song)+" art="+art.length+" small="+(small==null?-1:small.length));usbToBar();
  if(pendingMode!=USB)return;if(!presented&&song.equals(pendingTitle)&&android.os.SystemClock.elapsedRealtime()-pendingAt<5000){ui.removeCallbacks(present);ui.post(present);}else if(root!=null&&cover!=null&&song.equals(shownTitle))usbSquare(cover,b);}
 private static void usbSquare(ImageView v,Bitmap b){v.setImageBitmap(b);v.setVisibility(b==null?View.GONE:View.VISIBLE);}
 /** The bottom bar takes it like a Genie or Melon cover, under the title it shows itself. */
 private void usbToBar(){if(usbSmall==null)return;try{context.sendBroadcast(new Intent("dev.neev.ccnc_media.GENIE_ART").setPackage("com.mnsoft.navi").putExtra("title",usbTitle).putExtra("image",usbSmall).putExtra("mode",USB));}catch(RuntimeException ignored){}}
 /** For a song without a cover the player sends one of its own three pictures (me_bg_default_01..03, 352 px): not a cover. On the worker. */
 private boolean stockPicture(Bitmap b){if(b.getWidth()!=b.getHeight()||b.getWidth()!=352/(352/COVER_PX))return false;
  if(stockPictures==null){stockPictures=new java.util.ArrayList<int[]>();java.util.zip.ZipFile z=null;try{z=new java.util.zip.ZipFile(context.getPackageManager().getApplicationInfo(USB_APP,0).sourceDir);
   for(String folder:new String[]{"drawable-nodpi","drawable-night-nodpi"})for(int i=1;i<=3;i++){java.util.zip.ZipEntry e=z.getEntry("res/"+folder+"/me_bg_default_0"+i+".png");if(e==null)continue;java.io.DataInputStream in=new java.io.DataInputStream(z.getInputStream(e));byte[] raw=new byte[(int)e.getSize()];in.readFully(raw);Bitmap own=decode(raw);if(own!=null)stockPictures.add(dots(own));}
  }catch(Exception e){mod.log("USB player's own pictures not read");}finally{if(z!=null)try{z.close();}catch(java.io.IOException ignored){}}}
  int[] a=dots(b);for(int[] own:stockPictures){int apart=0;for(int i=0;i<a.length;i++)for(int s=0;s<24;s+=8)apart+=Math.abs((a[i]>>s&255)-(own[i]>>s&255));if(apart<a.length*3*4)return true;}return false;}
 private static int[] dots(Bitmap b){int[] d=new int[64];for(int i=0;i<64;i++)d[i]=b.getPixel((i%8*2+1)*b.getWidth()/16,(i/8*2+1)*b.getHeight()/16);return d;}
 /** The notice inside navigation puts its picture in through this (StylePatch): the same for USB there. */
 static void navigationPicture(ImageView v,android.graphics.drawable.Drawable d){v.setImageDrawable(d);if(d!=null)v.setVisibility(View.VISIBLE);else if(AndroidRealMode.read(v.getContext().getClassLoader())==USB)v.setVisibility(View.GONE);}
 /** The bottom bar takes covers from this process for Melon (132) and Genie; USB goes the same way (StylePatch). */
 static int coverMode(int mode){return mode==USB?132:mode;}
 private void artistArrived(String song,String artist){String who=real(artist);if(who==null)return;artArtist=who;if(artSong==null||!matches(song,artSong))artSong=song;
  if(pendingTitle!=null&&pendingArtist==null&&matches(song,pendingTitle))pendingArtist=who;
  if(root!=null&&shownArtist!=null&&matches(song,shownTitle)&&(shownArtist.getText()==null||shownArtist.getText().length()==0))shownArtist.setText(who);}
 private void artArrived(String song,byte[] data){if(data!=null&&Arrays.equals(data,artBytes)&&matches(song,artSong))return;artSong=song;artBytes=data;artAt=android.os.SystemClock.elapsedRealtime();
  if(pendingTitle!=null&&!presented&&pendingArt==null&&root==null&&(matches(song,pendingTitle)||artAt>=pendingAt)){pendingArt=data;ui.removeCallbacks(present);ui.post(present);return;}
  if(root!=null&&cover!=null&&cover.getDrawable()==null&&(matches(song,shownTitle)||artAt-pendingAt<5000)){Bitmap b=decode(data);if(b!=null)cover.setImageBitmap(b);}}
 private static Bitmap decode(byte[] art){if(art==null)return null;BitmapFactory.Options b=new BitmapFactory.Options();b.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(art,0,art.length,b);if(b.outWidth<=0||b.outHeight<=0||b.outWidth>4096||b.outHeight>4096)return null;BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=Math.max(1,Math.max(b.outWidth,b.outHeight)/COVER_PX);return BitmapFactory.decodeByteArray(art,0,art.length,o);}
 static String real(String artist){if(artist==null)return null;String t=artist.trim();if(t.isEmpty()||t.contains("정보 없음")||t.equalsIgnoreCase("unknown")||t.equalsIgnoreCase("<unknown>")||t.contains("Unknown Artist"))return null;return t;}
 /** The log gets how long a title or name is, never what it says; -1 without one. */
 private static int length(String text){return text==null?-1:text.length();}
 private static boolean same(String a,String b){return a==b||(a!=null&&a.equals(b));}
 /** The activity that is resumed decides, also while the notice is up; pendingMode is the source of the notice that is up or next. */
 private boolean allowedForeground(){try{ActivityManager manager=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);List<ActivityManager.RunningTaskInfo> tasks=manager==null?null:manager.getRunningTasks(1);if(tasks==null||tasks.isEmpty()||tasks.get(0).topActivity==null)return false;String pkg=tasks.get(0).topActivity.getPackageName();return GlobalNoticePolicy.canShow(pkg)&&!GlobalNoticePolicy.ownScreen(pendingMode,pkg);}catch(RuntimeException e){return false;}}
 private void show(){if(!mod.enabled()||!allowedForeground()||pendingTitle==null)return;remove();try{wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);if(wm==null)return;android.util.DisplayMetrics metrics=new android.util.DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(metrics);if(metrics.widthPixels!=1920||metrics.heightPixels!=720)return;boolean light=(UiStyle.uiMode(context.getResources().getConfiguration().uiMode)&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_NO;
  root=new FrameLayout(context);root.setClipChildren(true);root.setOnTouchListener(new View.OnTouchListener(){public boolean onTouch(View v,MotionEvent e){if(e.getActionMasked()==MotionEvent.ACTION_DOWN){v.setVisibility(View.INVISIBLE);ui.post(new Runnable(){public void run(){remove();}});}return true;}});
  panel=new LinearLayout(context);panel.setOrientation(LinearLayout.HORIZONTAL);panel.setGravity(Gravity.CENTER_VERTICAL);panel.setBackgroundColor(light?0xffe4e6e8:0xff333537);shownArt=pendingArt;android.util.Log.i("ccNCMediaNotice","show title="+length(pendingTitle)+" art="+(pendingArt==null?-1:pendingArt.length));cover=new ImageView(context);shownTitle=pendingTitle;shownAt=android.os.SystemClock.elapsedRealtime();presented=true;cover.setScaleType(ImageView.ScaleType.CENTER_CROP);cover.setBackgroundColor(light?0xffccd0d3:0xff3b404b);if(pendingArt!=null){BitmapFactory.Options b=new BitmapFactory.Options();b.inJustDecodeBounds=true;BitmapFactory.decodeByteArray(pendingArt,0,pendingArt.length,b);if(b.outWidth>0&&b.outHeight>0&&b.outWidth<=4096&&b.outHeight<=4096){BitmapFactory.Options o=new BitmapFactory.Options();o.inSampleSize=Math.max(1,Math.max(b.outWidth,b.outHeight)/COVER_PX);Bitmap bitmap=BitmapFactory.decodeByteArray(pendingArt,0,pendingArt.length,o);if(bitmap!=null)cover.setImageBitmap(bitmap);}}if(pendingMode==USB)usbSquare(cover,usbMade&&pendingTitle.equals(usbTitle)?usbPicture:null);panel.addView(cover,new LinearLayout.LayoutParams(85,-1));
  if(pendingMode==115)BottomMediaView.CarPlayBadge.addTo(panel,light);
  LinearLayout details=new LinearLayout(context);details.setOrientation(LinearLayout.VERTICAL);details.setGravity(Gravity.CENTER_VERTICAL);details.setPadding(9,0,9,0);panel.addView(details,new LinearLayout.LayoutParams(0,-1,1));TextView title=text(19,light?0xff30383b:0xffffffff),artist=text(16,light?0xff5c6568:0xffe2e7ec);title.setText(pendingTitle);artist.setText(pendingArtist==null?"":pendingArtist);shownArtist=artist;details.addView(title,new LinearLayout.LayoutParams(-1,-2));details.addView(artist,new LinearLayout.LayoutParams(-1,-2));root.addView(panel,new FrameLayout.LayoutParams(-1,-1));
  WindowManager.LayoutParams p=new WindowManager.LayoutParams(NOTICE_WIDTH,85,WindowManager.LayoutParams.TYPE_SYSTEM_ALERT,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);p.gravity=Gravity.TOP|Gravity.LEFT;p.x=1920-NOTICE_WIDTH;p.y=635;p.setTitle("ccNC Media Notice");panel.setTranslationY(85);wm.addView(root,p);final View current=panel;panel.animate().translationY(0).setDuration(350).withEndAction(new Runnable(){public void run(){if(panel==current)ui.postDelayed(hide,TransientNotice.DWELL_MS);}}).start();ui.postDelayed(check,200);
 }catch(RuntimeException e){remove();}catch(OutOfMemoryError e){remove();}catch(LinkageError e){remove();}}
 private TextView text(int size,int color){TextView t=new TextView(context);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create("devicedefault",Typeface.NORMAL));t.setSingleLine(true);t.setEllipsize(TextUtils.TruncateAt.MARQUEE);t.setMarqueeRepeatLimit(-1);t.setSelected(true);return t;}
 private void remove(){ui.removeCallbacks(hide);ui.removeCallbacks(check);if(panel!=null)panel.animate().cancel();if(root!=null&&wm!=null)try{wm.removeViewImmediate(root);}catch(RuntimeException ignored){}root=null;panel=null;wm=null;cover=null;shownArtist=null;}
}
