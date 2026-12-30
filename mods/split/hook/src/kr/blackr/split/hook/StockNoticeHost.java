/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.ResultReceiver;
import android.os.SystemClock;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;

/**
 * Split-process receiver for relayed stock notices. The Binder caller UID must
 * match the posting package of the event kind. Replies and Binder sends never
 * run on the UI thread. Any doubt leaves the stock notice to its sender.
 */
final class StockNoticeHost extends ResultReceiver {
    interface Evidence { BluetoothNoticeHost.State snapshot(); }
    interface Action { void openCarPlay(); }
    private final Map<StockNoticeKind,Integer> senderUids;
    private final Handler ui,worker;
    private final Evidence evidence;
    private BluetoothConnectionNotice notice;
    private StockNoticeKind activeKind;
    private final Action action;
    private final ArrayList<byte[]> seen=new ArrayList<byte[]>(),cancelled=new ArrayList<byte[]>();
    private byte[] activeNonce;
    private ResultReceiver activeReply;
    private long activeGeneration;
    private BluetoothConnectionNotice.Layout activeLayout;
    private boolean answered;
    /** A CarPlay connection also connects Bluetooth; that card is folded into the CarPlay one. */
    static final long CARPLAY_FOLD_MS=10000;
    private long carplayAt=-CARPLAY_FOLD_MS-1;
    static final long BT_HOLD_MS=8000,LEARN_MS=20000;
    private String lastBtDevice;private long lastBtAt;private boolean projectionRequested;
    private android.content.SharedPreferences store;




    static final String PHONES="projection_addrs";
    void setStore(android.content.Context context,android.content.SharedPreferences prefs){
        store=prefs;
        try{
            context.registerReceiver(new android.content.BroadcastReceiver(){@Override public void onReceive(android.content.Context c,android.content.Intent i){
                try{
                    if(i.getIntExtra(android.bluetooth.BluetoothDevice.EXTRA_BOND_STATE,-1)!=android.bluetooth.BluetoothDevice.BOND_NONE)return;
                    android.bluetooth.BluetoothDevice d=i.getParcelableExtra(android.bluetooth.BluetoothDevice.EXTRA_DEVICE);
                    if(d!=null)forget(d.getAddress());
                }catch(RuntimeException ignored){}
            }},new android.content.IntentFilter(android.bluetooth.BluetoothDevice.ACTION_BOND_STATE_CHANGED));
        }catch(RuntimeException ignored){}
        prune();
    }
    /** "<기기> 연결되었습니다." / "<기기> 블루투스가 연결되었습니다." -> "<기기>". */
    static String deviceName(String text){
        String t=text.replace('\n',' ').trim();
        int cut=t.indexOf(" 핸즈프리");if(cut<0)cut=t.indexOf(" 블루투스");if(cut<0)cut=t.indexOf(" 연결");
        String name=cut>0?t.substring(0,cut).trim():null;
        return name==null||name.isEmpty()||name.length()>60?null:name;
    }
    /** Paired phone with this Bluetooth name, or null. */
    static String addressFor(String device){
        try{
            android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            java.util.Set<android.bluetooth.BluetoothDevice> bonded=bt==null||device==null?null:bt.getBondedDevices();
            if(bonded==null)return null;
            for(android.bluetooth.BluetoothDevice d:bonded)
                if(d!=null && device.equals(d.getName()) && d.getAddress()!=null)return d.getAddress().toUpperCase(java.util.Locale.ROOT);
        }catch(Exception | LinkageError ignored){}
        return null;
    }
    private java.util.Set<String> phones(){
        try{return store==null?java.util.Collections.<String>emptySet():store.getStringSet(PHONES,java.util.Collections.<String>emptySet());}
        catch(RuntimeException e){return java.util.Collections.<String>emptySet();}
    }
    private boolean projectionPhone(String device){
        if(carPlayPhone(device))return true;
        String address=addressFor(device);
        if(address==null)return false;
        for(String e:phones())if(e.startsWith(address+"|"))return true;
        return false;
    }
    private void rememberProjectionPhone(String device,StockNoticeKind kind){
        try{
            String address=addressFor(device);
            if(store==null || address==null)return;
            String entry=address+"|"+(kind==StockNoticeKind.ANDROID_AUTO_CONNECTED?"aa":"carplay");
            java.util.HashSet<String> next=new java.util.HashSet<String>(phones());
            if(!next.add(entry))return;
            store.edit().putStringSet(PHONES,next).apply();
            android.util.Log.i("CustomSplitNotice","projection phone learned: "+entry.substring(entry.indexOf('|')+1));
        }catch(RuntimeException ignored){}
    }
    private void forget(String address){
        try{
            if(store==null || address==null)return;
            String key=address.toUpperCase(java.util.Locale.ROOT)+"|";
            java.util.HashSet<String> next=new java.util.HashSet<String>();
            for(String e:phones())if(!e.startsWith(key))next.add(e);
            if(next.size()!=phones().size()){store.edit().putStringSet(PHONES,next).apply();android.util.Log.i("CustomSplitNotice","projection phone forgotten");}
        }catch(RuntimeException ignored){}
    }
    /** Drops phones no longer paired (removed while this process was not running). */
    private void prune(){
        try{
            android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            java.util.Set<android.bluetooth.BluetoothDevice> bonded=bt==null?null:bt.getBondedDevices();
            if(bonded==null || store==null)return;
            java.util.HashSet<String> paired=new java.util.HashSet<String>();
            for(android.bluetooth.BluetoothDevice d:bonded)if(d!=null && d.getAddress()!=null)paired.add(d.getAddress().toUpperCase(java.util.Locale.ROOT));
            for(String e:phones()){int bar=e.indexOf('|');if(bar>0 && !paired.contains(e.substring(0,bar)))forget(e.substring(0,bar));}
        }catch(Exception | LinkageError ignored){}
    }





    static boolean carPlayPhone(String device){
        try{
            android.bluetooth.BluetoothAdapter bt=android.bluetooth.BluetoothAdapter.getDefaultAdapter();
            if(bt==null || device==null)return false;
            java.util.Set<android.bluetooth.BluetoothDevice> bonded=bt.getBondedDevices();
            if(bonded==null)return false;
            java.io.File f=new java.io.File("/data/data/com.daudio.app.dipo/shared_prefs/pref_dipo.xml");
            if(!f.canRead() || f.length()>65536)return false;
            byte[] raw=new byte[(int)f.length()];
            java.io.FileInputStream in=new java.io.FileInputStream(f);
            try{int off=0;while(off<raw.length){int n=in.read(raw,off,raw.length-off);if(n<0)break;off+=n;}}finally{in.close();}
            String xml=new String(raw,"UTF-8").toUpperCase(java.util.Locale.ROOT);
            for(android.bluetooth.BluetoothDevice d:bonded){
                if(d==null || !device.equals(d.getName()) || d.getAddress()==null)continue;
                if(xml.contains("NAME=\""+d.getAddress().toUpperCase(java.util.Locale.ROOT)+"\" VALUE=\"TRUE\""))return true;
            }
        }catch(Exception | LinkageError ignored){}
        return false;
    }
    private void rememberProjectionPhone(String device){
        try{
            if(store==null || projectionPhone(device))return;
            java.util.HashSet<String> next=new java.util.HashSet<String>(store.getStringSet("projection_phones",java.util.Collections.<String>emptySet()));
            next.add(device);store.edit().putStringSet("projection_phones",next).apply();
            android.util.Log.i("CustomSplitNotice","projection phone learned");
        }catch(RuntimeException ignored){}
    }
    /** Camera state unknown: how often it is asked again, and the time a card needs to come up and be confirmed. */
    static final long AGAIN_MS=150,DRAW_MS=500;
    /** The longest a connected card of this process waits for it; then the stock OSD comes. */
    static final long LOCAL_HOLD_MS=5000;
    /** How long a Bluetooth disconnect waits for the connection that may follow it. */
    static final long DISCONNECT_HOLD_MS=3000;
    /** Beside the text while start() runs: the stock's sentence as it was, for the ccNC look; null when it is the same or not known. */
    private String wholeText,heldWhole;
    private String heldText;private int heldIcon;private byte[] heldNonce;private boolean releasingHeld;
    private final Runnable releaseHeld=new Runnable(){public void run(){
        String text=heldText;heldText=null;
        if(text==null)return;
        byte[] n=new byte[16];new java.security.SecureRandom().nextBytes(n);
        releasingHeld=true;wholeText=heldWhole;
        try{start(n,null,StockNoticeKind.BLUETOOTH,text,false,SystemClock.elapsedRealtime()+1500,heldIcon);}
        finally{releasingHeld=false;wholeText=null;}
    }};

    StockNoticeHost(Map<StockNoticeKind,Integer> senderUids,Handler ui,Handler worker,Evidence evidence,
            BluetoothConnectionNotice notice,Action action){
        super(null);
        if(senderUids==null || ui==null || worker==null || evidence==null || notice==null)throw new IllegalArgumentException();
        this.senderUids=new EnumMap<StockNoticeKind,Integer>(StockNoticeKind.class);
        for(Map.Entry<StockNoticeKind,Integer> e:senderUids.entrySet())
            if(e.getKey()!=null && e.getValue()!=null && e.getValue()>=0)this.senderUids.put(e.getKey(),e.getValue());
        this.ui=ui;this.worker=worker;this.evidence=evidence;this.notice=notice;this.action=action;
    }
    @Override protected void onReceiveResult(int code,Bundle data){
        // Created with a null Handler: Binder identity is still the remote caller here.
        final int callerUid=Binder.getCallingUid();
        if(data==null)return;
        try{
            byte[] raw=data.getByteArray("nonce");if(raw==null || raw.length!=16)return;
            final byte[] nonce=raw.clone();
            if(code==2){
                if(!senderUids.containsValue(callerUid))return;
                synchronized(this){remember(cancelled,nonce);}
                ui.post(()->cancel(nonce));return;
            }
            if(code!=1)return;
            final StockNoticeKind kind=StockNoticeKind.parse(data.getString("event"));
            Integer expected=kind==null?null:senderUids.get(kind);
            if(expected==null || expected!=callerUid)return;
            Object replyValue=data.getParcelable("reply");if(!(replyValue instanceof ResultReceiver))return;
            final ResultReceiver reply=(ResultReceiver)replyValue;
            final String text=data.getString("text");
            final boolean autoOpen=data.getBoolean("auto_open",false);
            final boolean requested=data.getBoolean("projection_requested",false);
            final int icon=data.getInt("icon",0);
            final String whole=data.getString("whole");
            final long expires=data.getLong("expires",0),now=SystemClock.elapsedRealtime();
            if(text==null || text.trim().length()==0 || text.length()>StockNoticeKind.MAX_TEXT
                    || expires<=now || expires-now>2000){send(reply,0,nonce,0);return;}
            synchronized(this){
                if(contains(cancelled,nonce) || contains(seen,nonce)){send(reply,0,nonce,0);return;}
                remember(seen,nonce);
            }
            ui.post(()->{projectionRequested=requested;wholeText=whole;try{start(nonce,reply,kind,text,autoOpen,expires,icon);}finally{projectionRequested=false;wholeText=null;}});
        }catch(RuntimeException | LinkageError ignored){}
    }
    private void start(final byte[] nonce,final ResultReceiver reply,StockNoticeKind kind,String text,boolean autoOpen,final long expiry){
        start(nonce,reply,kind,text,autoOpen,expiry,0);
    }
    private void start(final byte[] nonce,final ResultReceiver reply,StockNoticeKind kind,String text,boolean autoOpen,final long expiry,int icon){
        synchronized(this){if(contains(cancelled,nonce)){send(reply,0,nonce,0);return;}}
        long now=SystemClock.elapsedRealtime();final BluetoothNoticeHost.State state=snapshot();
        if(state!=null && state.later){
            // Nobody has said yet whether the camera is on (car start). Look again while a card can still be drawn in time.
            if(now+AGAIN_MS+DRAW_MS<=expiry){
                final boolean requested=projectionRequested,released=releasingHeld;final String whole=wholeText;
                ui.postDelayed(()->{
                    projectionRequested=requested;releasingHeld=released;wholeText=whole;
                    try{start(nonce,reply,kind,text,autoOpen,expiry,icon);}finally{projectionRequested=false;releasingHeld=false;wholeText=null;}
                },AGAIN_MS);
                return;
            }
            android.util.Log.i("CustomSplitNotice","host declined "+kind+": camera state unknown");
            send(reply,0,nonce,0,true);return;
        }
        if(now>=expiry || state==null || !state.permitted || state.layout==null || !state.layout.valid()){
            android.util.Log.i("CustomSplitNotice","host declined "+kind+": late="+(now>=expiry)+" state="+(state!=null)+" permitted="+(state!=null&&state.permitted)+" layout="+(state!=null&&state.layout!=null&&state.layout.valid()));
            send(reply,0,nonce,0);return;
        }
        if(kind==StockNoticeKind.BLUETOOTH && now-carplayAt<=CARPLAY_FOLD_MS){
            // Accept without drawing: the stock Bluetooth OSD stays hidden.
            send(reply,1,nonce,expiry);return;
        }
        if(kind==StockNoticeKind.BLUETOOTH && !releasingHeld){
            // A newer Bluetooth notice takes the place of the one that still waits.
            if(heldText!=null){heldText=null;ui.removeCallbacks(releaseHeld);}
            if(text.contains("해제")){
                // A disconnect is told, but not the short one while phones change over or a phone goes on to CarPlay /
                // Android Auto: it waits a moment, and the connection that follows takes its place (A-24).
                heldText=text;heldWhole=wholeText;heldIcon=icon;heldNonce=nonce;
                send(reply,1,nonce,expiry);
                ui.postDelayed(releaseHeld,projectionRequested || projectionPhone(deviceName(text))?BT_HOLD_MS:DISCONNECT_HOLD_MS);
                return;
            }
        }
        String device=kind==StockNoticeKind.BLUETOOTH && !text.contains("해제")?deviceName(text):null;
        if(device!=null){lastBtDevice=device;lastBtAt=now;}
        if(device!=null && !releasingHeld && (projectionRequested || projectionPhone(device))){
            // This phone came up as CarPlay / Android Auto before (learned): its Bluetooth card would be

            // Any other phone's Bluetooth card shows at once.
            heldText=text;heldWhole=wholeText;heldIcon=icon;heldNonce=nonce;
            send(reply,1,nonce,expiry);
            ui.removeCallbacks(releaseHeld);ui.postDelayed(releaseHeld,BT_HOLD_MS);
            return;
        }
        if(kind==StockNoticeKind.CARPLAY_CONNECTED || kind==StockNoticeKind.ANDROID_AUTO_CONNECTED){
            carplayAt=now;
            if(heldText!=null){heldText=null;ui.removeCallbacks(releaseHeld);}
            if(lastBtDevice!=null && now-lastBtAt<=LEARN_MS)rememberProjectionPhone(lastBtDevice,kind);
        }
        // A projection card replaces the phone's Bluetooth card instead of stacking under it.
        boolean replaces=activeKind==StockNoticeKind.BLUETOOTH && (kind==StockNoticeKind.CARPLAY_CONNECTED || kind==StockNoticeKind.ANDROID_AUTO_CONNECTED);
        // In the ccNC look a notice lies over the one before, also one of the same kind (CcncShape.enter).
        BluetoothConnectionNotice next=activeNonce!=null && answered && (activeKind!=kind || BluetoothConnectionNotice.stock()) && !replaces && notice.showing()?notice.another():null;
        if(activeNonce!=null && !answered)fail();
        else if(next!=null){
            // Different notice while one is up: leave that card on its own timer and stack the new one below.
            notice=next;activeGeneration++;activeNonce=null;activeReply=null;activeLayout=null;answered=false;
        }else clear();
        activeKind=kind;
        final long generation=++activeGeneration;
        activeNonce=nonce;activeReply=reply;activeLayout=state.layout;answered=false;
        BluetoothConnectionNotice.Listener listener=new BluetoothConnectionNotice.Listener(){
            @Override public void onVisible(){
                if(generation!=activeGeneration || activeNonce==null || answered)return;
                BluetoothNoticeHost.State current=snapshot();
                if(SystemClock.elapsedRealtime()>=expiry || current==null || !current.permitted || current.layout==null){fail();return;}
                notice.validate(true,current.layout);
                if(!notice.showing()){fail();return;}
                answered=true;send(reply,1,nonce,expiry);
            }
            @Override public void onUnavailable(){if(generation==activeGeneration)fail();}
        };
        Runnable tap=null;
        if(kind==StockNoticeKind.CARPLAY_CONNECTED && !autoOpen && action!=null){
            tap=()->{clear();try{action.openCarPlay();}catch(RuntimeException | LinkageError ignored){}};
        }
        boolean stock=BluetoothConnectionNotice.stock();
        boolean shown=notice.showStock(true,state.layout,kind,StockNoticeKind.heading(kind),stock && wholeText!=null?wholeText:text,icon,
                tap==null?null:stock?CcncShape.GO:"열기",tap,listener);
        if(!shown){fail();return;}
        ui.postDelayed(()->{if(generation==activeGeneration && !answered)fail();},Math.max(0,expiry-now));
    }
    private byte[] localNonce;private java.util.concurrent.atomic.AtomicBoolean localDone;
    /**
     * UI thread. Same card for a stock OSD raised inside this process. The
     * fallback runs (once) when the card cannot be drawn in time.
     */
    void showLocal(StockNoticeKind kind,String text,boolean autoOpen,final Runnable fallback){showLocal(kind,text,autoOpen,SystemClock.elapsedRealtime()+LOCAL_HOLD_MS,fallback);}
    /** until: the end of the whole wait, for a call that has already waited for this host (ConnectedWait). */
    void showLocal(StockNoticeKind kind,String text,boolean autoOpen,long until,final Runnable fallback){
        if(kind==null || text==null || text.trim().length()==0 || text.length()>StockNoticeKind.MAX_TEXT){if(fallback!=null)fallback.run();return;}
        final byte[] nonce=new byte[16];new java.security.SecureRandom().nextBytes(nonce);
        final java.util.concurrent.atomic.AtomicBoolean done=new java.util.concurrent.atomic.AtomicBoolean();
        ResultReceiver reply=new ResultReceiver(null){@Override protected void onReceiveResult(int code,Bundle data){
            if(!done.compareAndSet(false,true))return;
            if(code!=1 && fallback!=null)ui.post(fallback);
        }};
        localNonce=nonce;localDone=done;
        synchronized(this){remember(seen,nonce);}
        // Right after the car starts the camera's state may still be on its way: then the card waits as long as a relayed one.
        BluetoothNoticeHost.State state=snapshot();long usual=SystemClock.elapsedRealtime()+1500;
        start(nonce,reply,kind,text,autoOpen,state!=null && state.later?Math.max(usual,until):usual);
    }
    /** UI thread: stock cancel of the in-process OSD. */
    void clearLocal(){
        byte[] nonce=localNonce;localNonce=null;
        if(nonce==null)return;
        localDone.set(true);   // over: neither a card that still waits for the camera nor the stock copy may follow
        synchronized(this){remember(cancelled,nonce);}
        cancel(nonce);
    }
    /** UI thread: call whenever priority, settings or geometry may change. */
    void validate(){
        BluetoothNoticeHost.State state=snapshot();
        BluetoothConnectionNotice.validateAll(state!=null && state.permitted && state.layout!=null && state.layout.valid(),state==null?null:state.layout);
        if(activeNonce==null)return;
        if(state==null || !state.permitted || state.layout==null || !state.layout.valid()){
            if(answered)clear();else fail();return;
        }
        activeLayout=state.layout;
        notice.validate(true,state.layout);
    }
    void clear(){activeGeneration++;activeNonce=null;activeReply=null;activeLayout=null;answered=false;notice.clear();}
    private void cancel(byte[] nonce){if(activeNonce!=null && Arrays.equals(activeNonce,nonce))clear();}
    private void fail(){
        ResultReceiver reply=activeReply;byte[] nonce=activeNonce;boolean needsReply=!answered;clear();
        if(needsReply && reply!=null && nonce!=null)send(reply,0,nonce,0);
    }
    private BluetoothNoticeHost.State snapshot(){try{return evidence.snapshot();}catch(RuntimeException | LinkageError ignored){return null;}}
    private void send(ResultReceiver reply,int code,byte[] nonce,long expiry){send(reply,code,nonce,expiry,false);}
    /** later: refused only for now, the sender may ask again. */
    private void send(final ResultReceiver reply,final int code,final byte[] nonce,final long expiry,final boolean later){
        if(reply==null || nonce==null)return;
        boolean queued=worker.post(()->{
            int result=code;
            if(result==1 && (expiry<=0 || SystemClock.elapsedRealtime()>=expiry))result=0;
            Bundle ack=new Bundle();ack.putByteArray("nonce",nonce.clone());if(later)ack.putBoolean("later",true);
            try{reply.send(result,ack);}catch(RuntimeException | LinkageError ignored){result=0;}
            if(code==1 && result==0)ui.post(()->unanswered(nonce));
        });
        if(!queued && code==1)ui.post(()->unanswered(nonce));
    }
    /** The sender did not get its yes in time and shows the stock notice: neither the card nor one still held may follow. */
    private void unanswered(byte[] nonce){
        if(heldText!=null && Arrays.equals(heldNonce,nonce)){heldText=null;ui.removeCallbacks(releaseHeld);}
        cancel(nonce);
    }
    private static boolean contains(ArrayList<byte[]> values,byte[] candidate){for(byte[] v:values)if(Arrays.equals(v,candidate))return true;return false;}
    private static void remember(ArrayList<byte[]> values,byte[] value){if(contains(values,value))return;if(values.size()>=32)values.remove(0);values.add(value.clone());}
}
