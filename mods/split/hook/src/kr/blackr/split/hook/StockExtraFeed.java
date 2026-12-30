/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Parcel;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.util.Arrays;









final class StockExtraFeed {
    private static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private static final long STATION_EVERY=15000,FRAME_EVERY=60000;
    private static Handler worker;
    private static Context context;
    private static volatile IBinder navi;
    private static boolean bindTried;
    private static String sentStations;
    private static String sentFrames="";
    private StockExtraFeed(){}

    static void start(Context c){
        if(worker!=null||c==null)return;
        context=c;
        HandlerThread t=new HandlerThread("customsplit-stock-extra");t.start();worker=new Handler(t.getLooper());
        worker.postDelayed(stations,4000);
        worker.postDelayed(frames,6000);
        worker.postDelayed(power,5000);
    }





    private static ClassLoader stockLoader;
    private static String sentPower;






    private static final Runnable power=new Runnable(){public void run(){
        worker.removeCallbacks(this);
        java.lang.reflect.Method manager=StockShape.hev(stockLoader);
        if(manager==null)return;
        try{
            Object hev=manager.invoke(null);
            if(hev!=null){
                java.lang.reflect.Method st=hev.getClass().getMethod("getHEVStatus",int.class);
                int m1=(Integer)st.invoke(hev,69),m2=(Integer)st.invoke(hev,70);

                boolean f=m2>=0&&m2<1023,r=m1>=0&&m1<1023;if(m2>=512)m2-=1024;if(m1>=512)m1-=1024;
                double motor=Math.max(0,(f?m2:0)+(r?m1:0));
                double climate=(Integer)st.invoke(hev,79)*2/100.0;
                double other=(Integer)st.invoke(hev,36)/100.0;
                double battery=((Integer)st.invoke(hev,51)*2+(Integer)st.invoke(hev,67)*10)/100.0;
                String sig=motor+"|"+climate+"|"+other+"|"+battery+"|"+m1+"|"+m2;
                if(!sig.equals(sentPower)){
                    Bundle b=new Bundle();b.putDouble("motor",motor);b.putDouble("climate",climate);b.putDouble("other",other);b.putDouble("battery",battery);
                    // For the energy flow, as the N page reads them: 70 in front, 69 behind.
                    if(f)b.putInt("front",m2);
                    if(r)b.putInt("rear",m1);
                    if(send("power",b)){sentPower=sig;log("power sent");}
                }
            }
        }catch(Exception | LinkageError failure){log("power failed: "+failure);}
        worker.postDelayed(this,2000);
    }};
    static void borrowStockNavi(ClassLoader loader){
        stockLoader=loader;
        try{
            Class<?> proxy=StockShape.get("navi",loader);
            if(proxy==null)return;
            naviKnown=true;
            hmgapi.hook.MethodHook grab=new hmgapi.hook.MethodHook(){@Override protected void afterHookedMethod(Param p){
                try{if(p.thisObject instanceof android.os.IInterface){IBinder b=((android.os.IInterface)p.thisObject).asBinder();
                    if(b!=null&&b!=navi){navi=b;log("stations: using the stock navi connection");if(worker!=null)worker.post(stations);}}}
                catch(RuntimeException | LinkageError ignored){}
            }};
            // Never asBinder itself: the grab calls asBinder, and hooking it recursed until the split

            for(java.lang.reflect.Method m:proxy.getDeclaredMethods())
                if(!java.lang.reflect.Modifier.isAbstract(m.getModifiers()) && !"asBinder".equals(m.getName()) && m.getReturnType()==String[].class)
                    hmgapi.hook.Bridge.hookMethod(m,grab);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitStock","stock navi proxy unavailable: "+failure);}
    }
    private static void bindNavi(){
        try{

            Intent i=new Intent().setClassName("com.mnsoft.navi","com.mnsoft.navi.InterfaceService");
            boolean ok=context.bindService(i,new ServiceConnection(){
                public void onServiceConnected(ComponentName n,IBinder b){navi=b;worker.post(stations);}
                public void onServiceDisconnected(ComponentName n){navi=null;}
            },Context.BIND_AUTO_CREATE);
            log("stations: own navi bind="+ok);
        }catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","navi bind failed: "+failure);}
    }

    /** The stock proxy fits, so the navi app answers 28 with the station list. Otherwise it is not asked at all. */
    private static volatile boolean naviKnown;
    private static final Runnable stations=new Runnable(){public void run(){
        worker.removeCallbacks(this);
        if(!naviKnown)return;
        try{
            IBinder b=navi;
            if(b==null||!b.isBinderAlive()){navi=null;if(!bindTried){bindTried=true;bindNavi();}}
            else{
                Parcel in=Parcel.obtain(),out=Parcel.obtain();
                try{
                    in.writeInterfaceToken("com.mnsoft.navi.IInterfaceService");in.writeInt(1);in.writeDoubleArray(null);in.writeStringArray(null);
                    b.transact(28,in,out,0);out.readException();
                    String[] r=out.createStringArray();
                    String json=r!=null&&r.length>0?r[0]:null;
                    if(json==null)log("stations: navi returned none");
                    else if(!json.equals(sentStations)){
                        Bundle data=new Bundle();data.putString("json",json);
                        // Marked sent only once the app took it: the first calls after boot can come before the app is up.
                        if(send("ev_station",data)){sentStations=json;log("stations sent length="+json.length());}
                    }
                }finally{in.recycle();out.recycle();}
            }
        }catch(Exception failure){android.util.Log.w("CustomSplitStock","stations failed: "+failure);}
        worker.postDelayed(this,STATION_EVERY);
    }};

    /** The newest User_N/split_image folder that has pictures. */
    private static File frameDir(){
        File root=new File("/oem_data/wallpaper");File best=null;
        File[] users=root.listFiles();if(users==null)return null;
        for(File u:users){File d=new File(u,"split_image");String[] n=d.list();if(n!=null&&n.length>0&&(best==null||d.lastModified()>best.lastModified()))best=d;}
        return best;
    }
    private static final Runnable frames=new Runnable(){public void run(){
        worker.removeCallbacks(this);
        try{
            File dir=frameDir();
            String[] names=dir==null?new String[0]:dir.list();if(names==null)names=new String[0];
            Arrays.sort(names);
            String list=dir==null?"":dir.getPath()+"|"+join(names);
            log("frame folder="+(dir==null?"none":dir.getPath())+" pictures="+names.length);
            if(!list.equals(sentFrames)){
                boolean ok=true;
                for(int i=0;i<names.length&&ok;i++){
                    byte[] jpeg=scaled(new File(dir,names[i]));if(jpeg==null)continue;
                    Bundle img=new Bundle();img.putString("name",names[i]);img.putByteArray("jpeg",jpeg);
                    ok=send("frame_image",img);
                }
                // The list goes last: the app drops pictures no longer listed and redraws the page.
                Bundle head=new Bundle();head.putStringArray("names",names);
                if(ok&&send("frame",head))sentFrames=list;
                android.util.Log.i("CustomSplitStock","frame pictures sent="+names.length);
            }
        }catch(Exception | OutOfMemoryError failure){android.util.Log.w("CustomSplitStock","frame failed: "+failure);}
        worker.postDelayed(this,list().equals(sentFrames)?FRAME_EVERY:10000);
    }};
    private static String join(String[] a){StringBuilder b=new StringBuilder();for(String s:a)b.append(s).append(',');return b.toString();}
    /** At most 720 px on the long side, JPEG 85: about 60–120 KB, well under one binder call. */
    private static byte[] scaled(File f){
        BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;BitmapFactory.decodeFile(f.getPath(),o);
        if(o.outWidth<=0||o.outHeight<=0)return null;
        int sample=1;while(Math.max(o.outWidth,o.outHeight)/(sample*2)>=720)sample*=2;
        BitmapFactory.Options d=new BitmapFactory.Options();d.inSampleSize=sample;
        Bitmap b=BitmapFactory.decodeFile(f.getPath(),d);if(b==null)return null;
        int w=b.getWidth(),h=b.getHeight(),s=Math.max(w,h);
        if(s>720){Bitmap r=Bitmap.createScaledBitmap(b,w*720/s,h*720/s,true);if(r!=b)b.recycle();b=r;}
        ByteArrayOutputStream out=new ByteArrayOutputStream();b.compress(Bitmap.CompressFormat.JPEG,85,out);b.recycle();
        return out.toByteArray();
    }
    private static boolean send(String kind,Bundle data){
        try{Bundle b=new Bundle();b.putString("kind",kind);b.putBundle("data",data);return ConfigGate.call(context,"stock_status",b)!=null;}
        catch(RuntimeException failure){android.util.Log.w("CustomSplitStock","send "+kind+" failed: "+failure);return false;}
    }
    private static final java.util.Set<String> said=new java.util.HashSet<String>();
    private static void log(String line){if(said.add(line))android.util.Log.i("CustomSplitStock",line);}
    private static String list(){File d=frameDir();String[] n=d==null?null:d.list();if(n==null)return "";Arrays.sort(n);return d.getPath()+"|"+join(n);}
}
