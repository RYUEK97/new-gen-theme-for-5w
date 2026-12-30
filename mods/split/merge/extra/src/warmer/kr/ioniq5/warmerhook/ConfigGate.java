/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import kr.blackr.split.core.ProviderUp;

/**
 * (The same as kr.blackr.split.hook.ConfigGate: this part is built on its own.)
 * Before the settings app's provider is asked (ProviderUp says why): while its program is known to be gone nobody waits for
 * it inside Android. It is woken instead, which does not wait, and the question counts as unanswered, as when the provider
 * dies during a call. One whose mark cannot be trusted (still "gone" after GIVE_UP_MS) is asked again as ever, by one
 * thread of this program at a time.
 */
final class ConfigGate {
    static final long WAKE_MS=2000,GIVE_UP_MS=30000;
    private static long goneSince=-1,woken=-WAKE_MS;private static boolean asking;
    private ConfigGate(){}

    /** True: ask. After a true answer done() has to follow when it came from a mark that is not trusted (taken()). */
    static boolean up(Context context){return up(context,ProviderUp.now(),SystemClock.elapsedRealtime());}
    static synchronized boolean up(Context context,int state,long now){
        if(state!=ProviderUp.DOWN){goneSince=-1;return true;}
        if(goneSince<0)goneSince=now;
        if(now-woken>=WAKE_MS){woken=now;wake(context);}
        if(now-goneSince<GIVE_UP_MS||asking)return false;
        asking=true;return true;
    }
    static synchronized void done(){asking=false;}
    private static void wake(Context context){
        try{
            context.sendBroadcast(new Intent(ProviderUp.WAKE).setComponent(new ComponentName(ProviderUp.APP,ProviderUp.RECEIVER))
                    .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES|Intent.FLAG_RECEIVER_FOREGROUND));
        }catch(RuntimeException early){}   // before Android takes broadcasts, or no such app
    }
    /** Like ContentResolver.call on the settings app's provider; null when its program is not up. */
    static Bundle call(Context context,String method,Bundle extras){
        if(!up(context))return null;
        try{return context.getContentResolver().call(ConfigLink.CONFIG,method,null,extras);}
        finally{done();}
    }
}
