/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

/**
 * Whether the stock navigation has a route now: its turn boxes then stand at the right end of the whole map, and the notices'
 * ccNC look uses only its small card there (CcncShape). The car maker's ccNC lets the boxes go left of the card instead; nothing
 * we may use tells this navigation to. The navigation answers the question its own voice service asks,
 * and the theme's bar asks it every second during guidance; this one only listens, and asks by itself when no answer came for
 * a while. Nothing is asked in another look of the notices, nor beside the whole map. UI thread only.
 */
final class RouteWatch {
    interface Port { void listen(boolean on); void ask(); }
    static final long QUIET_MS=4000;
    private final Port port;
    private boolean on,route;
    private long heard;
    RouteWatch(Port port){this.port=port;}
    /** Each scan. */
    void want(boolean wanted,long now){
        if(wanted!=on){
            on=wanted;if(!on)route=false;
            try{port.listen(on);}catch(RuntimeException | LinkageError ignored){}
            heard=now-QUIET_MS;
        }
        if(!on || now-heard<QUIET_MS)return;
        heard=now;
        try{port.ask();}catch(RuntimeException | LinkageError ignored){}
    }
    void answer(boolean has,long now){if(on){route=has;heard=now;}}
    boolean route(){return route;}

    private static final String INFO="com.hkmc.intent.action.",DESTINATION="_Info_Destination";
    static RouteWatch of(final android.content.Context context,final android.os.Handler ui){
        final RouteWatch[] watch=new RouteWatch[1];
        return watch[0]=new RouteWatch(new Port(){
            private android.content.BroadcastReceiver receiver;
            @Override public void listen(boolean on){
                if(on==(receiver!=null))return;
                if(!on){android.content.BroadcastReceiver old=receiver;receiver=null;context.unregisterReceiver(old);return;}
                receiver=new android.content.BroadcastReceiver(){@Override public void onReceive(android.content.Context c,android.content.Intent i){
                    watch[0].answer(i.getIntExtra("has_dest",0)>0,android.os.SystemClock.uptimeMillis());
                }};
                context.registerReceiver(receiver,new android.content.IntentFilter(INFO+"Response"+DESTINATION),null,ui);
            }
            @Override public void ask(){
                context.sendBroadcast(new android.content.Intent(INFO+"Request"+DESTINATION).setPackage("com.mnsoft.navi")
                    .addFlags(android.content.Intent.FLAG_RECEIVER_REGISTERED_ONLY));
            }
        });
    }
}
