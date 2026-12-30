/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package android.content;
import java.util.*;
public class Context {
    public final Map<BroadcastReceiver,IntentFilter> receivers=new HashMap<>(); public final List<String> asked=new ArrayList<>();
    public Context getApplicationContext(){return this;}
    public Intent registerReceiver(BroadcastReceiver r,IntentFilter f){receivers.put(r,f);return null;}
    public void unregisterReceiver(BroadcastReceiver r){receivers.remove(r);}
    /** The app's own requests are only written down; deliver() plays the navigation. */
    public void sendBroadcast(Intent i){asked.add(i.getAction());}
    public void deliver(Intent i){for(Map.Entry<BroadcastReceiver,IntentFilter> e:new ArrayList<>(receivers.entrySet()))if(e.getValue().actions.contains(i.getAction()))e.getKey().onReceive(this,i);}
}
