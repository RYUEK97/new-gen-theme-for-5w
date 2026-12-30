/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Handler;
import android.os.SystemClock;
import android.view.View;






final class MediaOffNoticeCandidate {
    private final Handler ui;
    private final MediaOffNoticeLease lease;
    private MediaOffStockOriginal observed;
    private int railWidth,panelHeight,color;
    private boolean rounded,light;

    MediaOffNoticeCandidate(Handler ui) {
        if(ui==null)throw new IllegalArgumentException("UI handler required");
        this.ui=ui;
        lease=new MediaOffNoticeLease(new MediaOffNoticeLease.Scheduler(){
            public long now(){return SystemClock.elapsedRealtime();}
            public void postDelayed(Runnable task,long delay){ui.postDelayed(task,delay);}
        });
    }

    /**
     * Explicit enable and current priority/configuration evidence are mandatory.
     * A failed attempt is not retried until that particular OEM view has ended.
     */
    void update(boolean explicitlyEnabled,boolean priorityAndConfigVerified,Object off,View window,
            int requestedRailWidth,int requestedPanelHeight,boolean requestedRounded,boolean requestedLight,int requestedColor) {
        if(!explicitlyEnabled || !priorityAndConfigVerified) { clear();return; }
        MediaOffStockOriginal next=MediaOffStockOriginal.identify(off,window);
        if(next==null) { clear();return; }
        if(observed!=null && observed.same(next)) {
            if(railWidth!=requestedRailWidth || panelHeight!=requestedPanelHeight || rounded!=requestedRounded
                    || light!=requestedLight || color!=requestedColor) {
                // Do not repeatedly attach while the same OEM OSD is still alive.
                lease.clear();return;
            }
            lease.validate(true);return;
        }
        lease.clear();observed=next;
        railWidth=requestedRailWidth;panelHeight=requestedPanelHeight;rounded=requestedRounded;
        light=requestedLight;color=requestedColor;
        MediaOffNoticeSurface surface=new MediaOffNoticeSurface(next.host(),ui,railWidth,panelHeight,rounded,light,color);
        lease.start(surface,next);
    }

    void clear(){lease.clear();observed=null;}
}
