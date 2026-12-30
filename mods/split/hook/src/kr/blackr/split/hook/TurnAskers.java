/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Bundle;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;

/**
 * In the navigation: who asked for the turns. The home's map card and the split widget's page "내비 안내" may be seen at the
 * same time, so more than one is kept; each is told until a while after its own last question (HomeTurnRelay.LEASE_MS).
 * Not safe by itself: the caller holds its own lock.
 */
final class TurnAskers {
    private static final int ROOM=4;
    private final Messenger[] to=new Messenger[ROOM];
    private final long[] asked=new long[ROOM];
    /** The same asker again: its time only. A new one takes an empty place or the place of the one silent longest. */
    void asked(IBinder binder,long now){
        for(int i=0;i<ROOM;i++)if(to[i]!=null && binder.equals(to[i].getBinder())){asked[i]=now;return;}
        int at=0;
        for(int i=0;i<ROOM;i++){
            if(to[i]==null){at=i;break;}
            if(asked[i]<asked[at])at=i;
        }
        to[at]=new Messenger(binder);asked[at]=now;
    }
    boolean none(){for(Messenger m:to)if(m!=null)return false;return true;}
    void send(int what,Bundle data,long now){
        for(int i=0;i<ROOM;i++){
            if(to[i]==null)continue;
            if(now-asked[i]>HomeTurnRelay.LEASE_MS){to[i]=null;continue;}
            Message m=Message.obtain(null,what);m.setData(new Bundle(data));
            try{to[i].send(m);}catch(RemoteException gone){to[i]=null;}
        }
    }
}
