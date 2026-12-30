/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.content.ContentProviderClient;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.os.RemoteException;









// The same as kr.blackr.split.hook.ConfigLink: this part has a class loader of its own.
final class ConfigLink {
    static final Uri CONFIG=Uri.parse("content://kr.blackr.customsplit.config");
    private final Context context;
    private ContentProviderClient client;
    ConfigLink(Context context){this.context=context;}
    /**
     * Like ContentResolver.call: may throw, null when the provider died during the call; the next call opens it again. One that
     * died while nobody asked is noticed only now: it is opened again at once, as ContentResolver.call would have done.
     */
    Bundle call(String method,Bundle extras){
        boolean kept=client!=null;
        for(;;){
            if(!ConfigGate.up(context)){close();return null;}   // its program is gone: not waited for inside Android (ProviderUp)
            try{
                if(client==null){
                    client=context.getContentResolver().acquireUnstableContentProviderClient(CONFIG);
                    if(client==null)throw new IllegalArgumentException("Unknown URI "+CONFIG);
                }
                try{return client.call(method,null,extras);}
                catch(RemoteException gone){close();if(!kept)return null;kept=false;}
            }finally{ConfigGate.done();}
        }
    }
    void close(){
        ContentProviderClient open=client;client=null;
        if(open!=null)try{open.release();}catch(RuntimeException ignored){}
    }
}
