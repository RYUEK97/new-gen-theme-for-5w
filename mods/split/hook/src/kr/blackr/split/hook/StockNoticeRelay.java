/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.Process;
import android.os.ResultReceiver;
import android.os.SystemClock;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Runs inside the process that posts one stock notice (DiPO, climate or
 * vehicle settings). The stock post is held back only while a live split host
 * has asked for this kind; the host must confirm a drawn card within the ACK
 * window, otherwise the very same stock Notification is posted again.
 */
final class StockNoticeRelay {
    static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    /** Says that the answer to stock_notice_host may be another one now (app: PanelConfigProvider.NOTICE_URI). */
    static final Uri CHANGED=Uri.withAppendedPath(CONFIG,"stock-notice-host");
    static final long ACK_WINDOW_MS=1500, AUTO_OPEN_GAP_MS=10000;
    private static boolean installed;






    static volatile long projectionRequestAt=-1;
    static final long PROJECTION_REQUEST_MS=15000;
    private static void watchProjectionRequests(){
        MethodHook mark=new MethodHook(){@Override protected void beforeHookedMethod(Param p){
            try{
                if(p.args==null)return;
                for(Object a:p.args){
                    if(!(a instanceof android.content.Intent))continue;
                    android.content.Intent i=(android.content.Intent)a;
                    String t=(i.getAction()+" "+i.getPackage()+" "+i.getComponent()+" "+(i.getExtras()==null?"":i.getExtras().keySet())).toLowerCase(java.util.Locale.ROOT);
                    if(t.contains("carplay")||t.contains("dipo")||t.contains("androidauto")||t.contains("android_auto")||t.contains("projection")||t.contains("gpm")){
                        projectionRequestAt=SystemClock.elapsedRealtime();
                        android.util.Log.i("CustomSplitNotice","projection request: "+i.getAction()+" "+i.getComponent());
                    }
                }
            }catch(RuntimeException ignored){}
        }};
        try{
            Class<?> impl=Class.forName("android.app.ContextImpl");
            for(Method m:impl.getDeclaredMethods()){
                String n=m.getName();
                if((n.equals("sendBroadcast")||n.equals("sendBroadcastAsUser")||n.equals("startService")||n.equals("startServiceAsUser")||n.equals("startActivity")||n.equals("startActivityAsUser"))
                        && m.getParameterTypes().length>0 && m.getParameterTypes()[0]==android.content.Intent.class)
                    Bridge.hookMethod(m,mark);
            }
            Bridge.hookMethod(android.app.Activity.class.getDeclaredMethod("startActivityForResult",android.content.Intent.class,int.class,Bundle.class),mark);
        }catch(Exception | LinkageError ignored){}
    }

    private static final java.util.HashSet<String> SEEN=new java.util.HashSet<String>();
    /**
     * One line of an unlisted stock notice: "stock notice seen: <package> tag=<tag> id=<id> | 12자 | 30자 | 0자" (title, text,
     * ticker). What a notice says never goes to the log, whoever posts it: only its kind and how long it is.
     */
    static String seenLine(String packageName,Object tag,Object id,CharSequence title,CharSequence text,CharSequence ticker){
        StringBuilder b=new StringBuilder("stock notice seen: ").append(packageName).append(" tag=").append(tag).append(" id=").append(id);
        for(CharSequence part:new CharSequence[]{title,text,ticker})b.append(" | ").append(length(part)).append("자");
        return b.toString();
    }
    private static int length(CharSequence text){return text==null?0:text.length();}
    /** Writes each different unlisted notice once per process (300 at most) to the mod log, which HMG-API keeps on the car. */
    private static void seen(ModContext mod,String packageName,Object tag,Object id,Notification n){
        try{
            CharSequence title=null,text=null;
            Bundle extras=n.extras;
            if(extras!=null){title=extras.getCharSequence("android.title");text=extras.getCharSequence("android.text");}
            String line=seenLine(packageName,tag,id,title,text,n.tickerText);
            synchronized(SEEN){if(SEEN.size()>=300 || !SEEN.add(line))return;}
            mod.log(line);
        }catch(RuntimeException | LinkageError ignored){}
    }

    /** Hook entry from StockPanelEntry.appLoaded. Never throws. */
    static synchronized void install(final ModContext mod,final LoadedApp app){
        if(installed || mod==null || app==null || app.context==null)return;
        final StockNoticeKind kind=StockNoticeKind.forPackage(app.packageName);
        // No kind for this app: its posts are only written down (seen()), so the full list of stock
        // notices can be read from the car's HMG-API log instead of guessed from the apps' strings.
        if(kind==null && (app.packageName==null || app.packageName.startsWith("kr.blackr.") || app.packageName.startsWith("dev.neev.")))return;
        try{
            final java.util.EnumMap<StockNoticeKind,StockNoticeRelay> relays=new java.util.EnumMap<StockNoticeKind,StockNoticeRelay>(StockNoticeKind.class);
            ScheduledExecutorService shared=Executors.newScheduledThreadPool(2);SecureRandom random=new SecureRandom();
            for(StockNoticeKind each:StockNoticeKind.values())
                if(each.packageName.equals(app.packageName))relays.put(each,new StockNoticeRelay(app.context,mod,each,shared,random));
            if(!relays.isEmpty())watchHost(app.context,mod,relays.values(),shared);
            Method notify=NotificationManager.class.getDeclaredMethod("notify",String.class,Integer.TYPE,Notification.class);
            Method cancel=NotificationManager.class.getDeclaredMethod("cancel",String.class,Integer.TYPE);
            Bridge.hookMethod(notify,new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null || p.args.length!=3 || !(p.thisObject instanceof NotificationManager)
                                || !(p.args[2] instanceof Notification))return;

                        if("com.daudio.app.dvrs".equals(app.packageName))android.util.Log.i("CustomSplitNotice","dvrs post tag="+p.args[0]+" id="+p.args[1]);
                        StockNoticeRelay relay=relays.get(StockNoticeKind.match(app.packageName,p.args[0],p.args[1]));
                        if(relay==null){seen(mod,app.packageName,p.args[0],p.args[1],(Notification)p.args[2]);return;}
                        if(relay.onPost((NotificationManager)p.thisObject,(Integer)p.args[1],(Notification)p.args[2]))p.setResult(null);
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            Bridge.hookMethod(cancel,new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null || p.args.length!=2)return;
                        StockNoticeRelay relay=relays.get(StockNoticeKind.match(app.packageName,p.args[0],p.args[1]));
                        if(relay!=null && !Boolean.TRUE.equals(relay.replay.get()))relay.onCancel((Integer)p.args[1]);
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            if("com.android.btsettings".equals(app.packageName))watchProjectionRequests();
            installed=true;
        }catch(Exception | LinkageError failure){
            try{mod.log("stock notice relay unavailable: "+kind);}catch(RuntimeException | LinkageError ignored){}
        }
    }

    private final Context context;private final ModContext mod;private final StockNoticeKind kind;
    private final ScheduledExecutorService worker;private final SecureRandom random;
    private final ThreadLocal<Boolean> replay=new ThreadLocal<Boolean>();
    private volatile Host host;private volatile boolean autoOpen;
    private volatile HostWatch watch;
    private long version,lastAutoOpen=-AUTO_OPEN_GAP_MS;
    private Pending pending,accepted;private long acceptedAt;






    private static final long COALESCE_MS=4500;
    private boolean coalesces(){return kind==StockNoticeKind.DRIVER_MEMORY;}





    static final long HOLD_MS=5000,HOLD_STEP_MS=300;
    private boolean holds(){return kind==StockNoticeKind.CARPLAY_CONNECTED;}
    private volatile boolean expected=true;
    /** The vehicle settings take the seat notice back 3 s after posting it. A stock copy that comes after that gets the same time. */
    static final long SEAT_STOCK_MS=3000;

    StockNoticeRelay(Context context,ModContext mod,StockNoticeKind kind,ScheduledExecutorService worker,SecureRandom random){
        if(context==null||mod==null||kind==null||worker==null||random==null)throw new IllegalArgumentException();
        this.context=context;this.mod=mod;this.kind=kind;this.worker=worker;this.random=random;
    }
    /** The split's receiver. Its process's death is reported by Android at once; then the stock notices stay stock. */
    static final class Host implements IBinder.DeathRecipient {
        final ResultReceiver receiver;private final IBinder binder;private volatile boolean dead;
        Host(ResultReceiver receiver){
            this.receiver=receiver;this.binder=binder(receiver);
            try{if(binder!=null)binder.linkToDeath(this,0);}catch(android.os.RemoteException gone){dead=true;}
        }
        @Override public void binderDied(){dead=true;}
        boolean alive(){return !dead && (binder==null || binder.isBinderAlive());}
        boolean same(ResultReceiver other){return binder==null?receiver==other:binder.equals(binder(other));}
        void forget(){try{if(binder!=null && !dead)binder.unlinkToDeath(this,0);}catch(RuntimeException ignored){}}
        private static IBinder binder(ResultReceiver receiver){
            Parcel parcel=Parcel.obtain();
            try{receiver.writeToParcel(parcel,0);parcel.setDataPosition(0);return parcel.readStrongBinder();}
            finally{parcel.recycle();}
        }
    }
    /** The provider answers per process, not per kind: one question serves every kind (DiPO has three). */
    static void watchHost(final Context context,final ModContext mod,java.util.Collection<StockNoticeRelay> relays,ScheduledExecutorService worker){
        final StockNoticeRelay[] all=relays.toArray(new StockNoticeRelay[relays.size()]);
        final ConfigLink link=new ConfigLink(context);
        HostWatch watch=new HostWatch(new HostWatch.Question(){
            public boolean wanted(){return mod.enabled();}
            public boolean ask(){return refreshHost(link,all);}
        },worker);
        for(StockNoticeRelay relay:all)relay.watch=watch;
        watch.start(context,CHANGED);
    }
    /**
     * Asked also while the mod is switched off here: the provider knows its switch, and this process may hear of "on" a moment
     * after the split has said so. onPost looks at the switch itself.
     */
    private static boolean refreshHost(ConfigLink link,StockNoticeRelay[] relays){
        Bundle result=null;
        try{result=link.call("stock_notice_host",null);}
        catch(RuntimeException | LinkageError ignored){}
        finally{link.close();}   // now and then only: the connection is not kept
        ResultReceiver next=result==null?null:(ResultReceiver)result.getParcelable("host");
        boolean open=result!=null && result.getBoolean("auto_open",false),coming=result==null || next!=null || result.getBoolean("host_expected",false);
        Host old=relays[0].host,now=next==null?null:old!=null && old.alive() && old.same(next)?old:new Host(next);
        for(StockNoticeRelay relay:relays){relay.autoOpen=open;relay.expected=coming;relay.host=now;}
        if(old!=null && old!=now)old.forget();
        // Said to be off after a notice was held back for the split: the stock one comes at once, not after the ACK window.
        if(result!=null && now==null)for(StockNoticeRelay relay:relays)relay.refused();
        if(now!=null)for(StockNoticeRelay relay:relays)relay.hostCame();
        return result!=null;
    }
    private void refused(){
        Pending waiting;synchronized(this){waiting=pending;}
        if(waiting==null || (waiting.target==null && expected))return;   // the one that waits for a receiver goes on waiting
        finish(waiting,Outcome.TIMEOUT);
    }
    /** A CarPlay notice that waited for the receiver is offered to it now. */
    private void hostCame(){
        Pending waiting;Host now=host;synchronized(this){waiting=pending;}
        if(waiting==null || waiting.target!=null || now==null || !now.alive())return;
        maybeOpenCarPlay(SystemClock.elapsedRealtime());   // the choice was not known when the notice came
        offer(waiting,now.receiver);
    }
    private boolean fresh(){Host now=host;return now!=null && now.alive();}

    static final class Pending {
        final NotificationManager manager;volatile Notification stock;
        /** Null while the notice waits for a receiver. */
        volatile ResultReceiver target;
        final int id;final long version;volatile long expires;final AtomicBoolean done=new AtomicBoolean();
        volatile byte[] nonce;
        volatile String text;
        /** Until when it may wait for the banner; 0 for a notice that does not wait. */
        long holdUntil;
        /** The stock app has already taken its own notice back: a stock copy shown now needs an end. */
        volatile boolean cancelled;
        Pending(NotificationManager manager,int id,Notification stock,ResultReceiver target,long version,long expires){
            this.manager=manager;this.id=id;this.stock=stock;this.target=target;this.version=version;this.expires=expires;
        }
    }

    /** True when the stock post was taken over and must be skipped now. */
    boolean onPost(NotificationManager manager,int id,Notification stock){
        if(Boolean.TRUE.equals(replay.get()))return false;
        long now=SystemClock.elapsedRealtime();
        if(kind==StockNoticeKind.CARPLAY_CONNECTED)maybeOpenCarPlay(now);
        CharSequence stockTitle=extra(stock,Notification.EXTRA_TITLE),stockText=extra(stock,Notification.EXTRA_TEXT);

        if((kind==StockNoticeKind.ANDROID_AUTO_OSD||kind==StockNoticeKind.DRIVER_MEMORY||kind==StockNoticeKind.BUILTIN_CAM||kind==StockNoticeKind.NAVIGATION) && stockTitle==null && stockText==null)stockText=remoteText(stock);
        String body=StockNoticeKind.body(kind,stockTitle,stockText);

        if((kind==StockNoticeKind.CARPLAY_STATUS || kind==StockNoticeKind.ANDROID_AUTO_OSD) && body!=null && body.contains("USB")){
            try{if(mod.enabled()){android.util.Log.i("CustomSplitNotice","usb osd hidden");return true;}}catch(RuntimeException | LinkageError ignored){}
        }

        if(kind==StockNoticeKind.CARPLAY_VR_GUIDE){
            try{if(mod.enabled() && kr.blackr.split.media.CarPlayHint.early()){android.util.Log.i("CustomSplitNotice","siri hint hidden: no CarPlay");return true;}}catch(RuntimeException | LinkageError ignored){}
        }
        if(kind==StockNoticeKind.DRIVER_MEMORY)android.util.Log.i("CustomSplitNotice","seat post id="+id+" length="+length(body)+" host="+fresh());
        Pending next;Pending superseded;final ResultReceiver receiver;
        if(coalesces() && body!=null){
            synchronized(this){

                // new notice and must replace the card; only an identical repost is folded into the one on screen.
                if(pending!=null && pending.id==id && !pending.done.get() && body.equals(pending.text)){pending.stock=stock;pending.cancelled=false;return true;}
                // Not while another message is on its way to replace that card (1, stop, 1 again in quick succession).
                if(pending==null && accepted!=null && accepted.id==id && now-acceptedAt<COALESCE_MS && body.equals(accepted.text))return true;
            }
        }
        synchronized(this){
            version++;
            superseded=pending;pending=null;
            Host target=host;receiver=target!=null && target.alive()?target.receiver:null;
            if(manager==null || stock==null || body==null || !mod.enabled() || !(receiver!=null || holds() && expected)){
                next=null;
            }else{
                next=new Pending(manager,id,stock,receiver,version,now+ACK_WINDOW_MS);
                next.text=body;if(holds())next.holdUntil=now+HOLD_MS;
                pending=next;
            }
        }
        // A newer post with the same tag/id replaces whatever is pending; the
        // old card is cancelled and its stock copy is never replayed.
        if(superseded!=null)finish(superseded,Outcome.SUPERSEDED);
        if(next==null)return false;
        final Pending p=next;
        try{
            if(receiver!=null)offer(p,receiver);
            else worker.schedule(()->{if(p.target==null)finish(p,Outcome.TIMEOUT);},HOLD_MS,TimeUnit.MILLISECONDS);
            // Asked beside it, so that a change nobody heard of costs no notice; the card does not wait for the answer.
            HostWatch asked=watch;if(asked!=null)asked.changed();
            return true;
        }catch(RuntimeException rejected){
            synchronized(this){if(pending==p)pending=null;}
            p.done.set(true);p.stock=null;return false;
        }
    }
    /** Hands the notice to the split, which has the ACK window to draw it. */
    private void offer(final Pending p,ResultReceiver receiver){
        final long expires=SystemClock.elapsedRealtime()+ACK_WINDOW_MS;
        synchronized(p){p.target=receiver;p.expires=expires;p.nonce=null;}
        worker.schedule(()->{if(p.expires==expires)finish(p,Outcome.TIMEOUT);},ACK_WINDOW_MS,TimeUnit.MILLISECONDS);
        worker.execute(()->deliver(p,p.text));
    }
    /** The split does not know yet whether the camera is on: a notice that may wait is offered again shortly. */
    private void later(final Pending p){
        if(p.done.get())return;
        Host now=host;
        if(SystemClock.elapsedRealtime()+HOLD_STEP_MS>=p.holdUntil || now==null || !now.alive()){finish(p,Outcome.TIMEOUT);return;}
        p.expires=0;   // the ACK window of the answered offer no longer counts
        try{worker.schedule(()->{Host again=host;if(p.done.get())return;if(again==null || !again.alive())finish(p,Outcome.TIMEOUT);else offer(p,again.receiver);},HOLD_STEP_MS,TimeUnit.MILLISECONDS);}
        catch(RuntimeException rejected){finish(p,Outcome.TIMEOUT);}
    }
    void onCancel(int id){
        Pending a,b;
        if(coalesces()){
            synchronized(this){
                // The card is still on its way. The stock copy is kept in case it cannot be drawn: without it nothing would show.
                if(pending!=null && pending.id==id){pending.cancelled=true;return;}
                if(accepted!=null && accepted.id==id && SystemClock.elapsedRealtime()-acceptedAt<COALESCE_MS){accepted=null;return;}
            }
        }
        synchronized(this){
            version++;
            a=pending!=null && pending.id==id?pending:null;b=accepted!=null && accepted.id==id?accepted:null;
            if(a!=null)pending=null;if(b!=null)accepted=null;
        }
        if(a!=null)finish(a,Outcome.SUPERSEDED);
        if(b!=null)sendCancel(b);
    }
    /** Text of a RemoteViews-only OSD: inflate it here (the posting app) and join its visible TextViews. */
    private CharSequence remoteText(Notification n){
        try{
            if(n==null || n.contentView==null)return null;
            android.view.View v=n.contentView.apply(context,null);
            StringBuilder out=new StringBuilder();
            collect(v,out);
            return out.length()==0?null:out.toString();
        }catch(RuntimeException | LinkageError failure){return null;}
    }
    private static void collect(android.view.View v,StringBuilder out){
        if(v==null || v.getVisibility()!=android.view.View.VISIBLE)return;
        if(v instanceof android.widget.TextView){
            CharSequence t=((android.widget.TextView)v).getText();
            if(t!=null && t.toString().trim().length()>0 && !"Android Auto".equals(t.toString().trim())){
                if(out.length()>0)out.append('\n');
                out.append(t.toString().trim());
            }
            return;
        }
        if(v instanceof android.view.ViewGroup){
            android.view.ViewGroup g=(android.view.ViewGroup)v;
            for(int i=0;i<g.getChildCount();i++)collect(g.getChildAt(i),out);
        }
    }
    private static CharSequence extra(Notification n,String key){
        Bundle extras=n==null?null:n.extras;
        return extras==null?null:extras.getCharSequence(key);
    }
    private void deliver(final Pending p,String text){
        try{
            if(p.done.get() || !mod.enabled() || !fresh()){finish(p,Outcome.TIMEOUT);return;}
            final byte[] nonce=new byte[16];random.nextBytes(nonce);
            synchronized(p){if(p.done.get())return;p.nonce=nonce;}
            ResultReceiver response=new ResultReceiver(null){@Override protected void onReceiveResult(int code,Bundle data){
                final int uid=Binder.getCallingUid(),pid=Binder.getCallingPid();
                final byte[] received=data==null?null:data.getByteArray("nonce");final boolean again=data!=null && data.getBoolean("later",false);
                if((code!=0 && code!=1) || received==null || received.length!=16)return;
                final byte[] copy=received.clone();
                try{worker.execute(()->{
                    byte[] expected=p.nonce;
                    if(expected==null || !Arrays.equals(expected,copy) || !splitCaller(uid,pid))return;
                    if(code==0 && again)later(p);else finish(p,code==1?Outcome.DRAWN:Outcome.TIMEOUT);
                });}catch(RuntimeException ignored){}
            }};
            Bundle payload=new Bundle();
            payload.putString("event",kind.name());payload.putString("text",text);
            payload.putLong("expires",p.expires);
            Notification shown=p.stock;ResultReceiver target=p.target;
            String whole=StockNoticeKind.whole(kind,extra(shown,Notification.EXTRA_TITLE),extra(shown,Notification.EXTRA_TEXT));
            if(whole!=null)payload.putString("whole",whole);
            if(shown!=null && shown.icon!=0)payload.putInt("icon",shown.icon);payload.putByteArray("nonce",nonce.clone());
            payload.putBoolean("auto_open",kind==StockNoticeKind.CARPLAY_CONNECTED && autoOpen);
            if(kind==StockNoticeKind.BLUETOOTH && projectionRequestAt>0 && SystemClock.elapsedRealtime()-projectionRequestAt<=PROJECTION_REQUEST_MS)
                payload.putBoolean("projection_requested",true);
            payload.putParcelable("reply",remote(response));
            if(!p.done.get() && target!=null)target.send(1,payload);
        }catch(RuntimeException | LinkageError failure){finish(p,Outcome.TIMEOUT);}
    }
    enum Outcome { DRAWN, TIMEOUT, SUPERSEDED }
    private void finish(Pending p,Outcome outcome){
        if(!p.done.compareAndSet(false,true))return;
        boolean restore,keep;
        synchronized(this){
            if(pending==p)pending=null;
            boolean current=p.version==version;
            keep=outcome==Outcome.DRAWN && current && SystemClock.elapsedRealtime()<p.expires && mod.enabled();
            restore=!keep && outcome!=Outcome.SUPERSEDED && current;
            if(keep){accepted=p;acceptedAt=SystemClock.elapsedRealtime();}
        }
        if(kind==StockNoticeKind.DRIVER_MEMORY)android.util.Log.i("CustomSplitNotice","seat outcome id="+p.id+" "+outcome+" keep="+keep+" restore="+restore);
        Notification original=p.stock;p.stock=null;
        // Restore first: a stalled Binder cancel must not delay the OEM notice.
        if(restore && original!=null){
            try{replay.set(Boolean.TRUE);p.manager.notify(kind.tag,p.id,original);}
            catch(RuntimeException | LinkageError ignored){}finally{replay.remove();}
            if(p.cancelled)endLater(p);
        }
        if(!keep)sendCancel(p);
    }
    /** Takes the stock copy away after the time the stock app gives it, unless a newer notice has its place by then. */
    private void endLater(final Pending p){
        try{worker.schedule(()->{
            synchronized(this){if(p.version!=version)return;}
            try{replay.set(Boolean.TRUE);p.manager.cancel(kind.tag,p.id);}
            catch(RuntimeException | LinkageError ignored){}finally{replay.remove();}
        },SEAT_STOCK_MS,TimeUnit.MILLISECONDS);}catch(RuntimeException rejected){/* the stock app's own timer remains */}
    }
    private void sendCancel(Pending p){
        byte[] nonce;ResultReceiver target;synchronized(p){nonce=p.nonce;target=p.target;}
        if(nonce==null || target==null)return;
        try{Bundle cancel=new Bundle();cancel.putByteArray("nonce",nonce.clone());target.send(2,cancel);}
        catch(RuntimeException | LinkageError ignored){}
    }
    private boolean splitCaller(int uid,int pid){
        if(uid!=Process.SYSTEM_UID || pid<0)return false;
        // One-way ResultReceiver calls can report PID 0. The nonce was handed only
        // to the host obtained through the process-checked provider.
        if(pid==0)return true;
        try{
            if(context.getPackageManager().getApplicationInfo("com.mobis.splitscreen.right",0).uid!=uid)return false;
            ActivityManager am=(ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);
            List<ActivityManager.RunningAppProcessInfo> list=am==null?null:am.getRunningAppProcesses();
            if(list!=null)for(ActivityManager.RunningAppProcessInfo info:list)
                if(info.uid==uid && info.pid==pid && "com.mobis.splitscreen.right".equals(info.processName))return true;
        }catch(Exception | LinkageError ignored){}
        return false;
    }
    /** Option "카플레이 연결 시 카플레이 화면으로 이동". Off keeps stock behaviour. */
    private void maybeOpenCarPlay(long now){
        if(!autoOpen || !mod.enabled())return;
        synchronized(this){if(now-lastAutoOpen<AUTO_OPEN_GAP_MS)return;lastAutoOpen=now;}
        new Handler(Looper.getMainLooper()).post(()->openCarPlay(context));
    }
    static boolean openCarPlay(Context context){
        try{
            Intent launch=context.getPackageManager().getLaunchIntentForPackage("com.daudio.app.dipo");
            if(launch==null){launch=new Intent();launch.setClassName("com.daudio.app.dipo","com.daudio.app.dipo.ui.DipoActivity");}
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            context.startActivity(launch);
            return true;
        }catch(RuntimeException | LinkageError ignored){return false;}
    }
    private static ResultReceiver remote(ResultReceiver receiver){
        Parcel parcel=Parcel.obtain();
        try{receiver.writeToParcel(parcel,0);parcel.setDataPosition(0);return ResultReceiver.CREATOR.createFromParcel(parcel);}
        finally{parcel.recycle();}
    }
}
