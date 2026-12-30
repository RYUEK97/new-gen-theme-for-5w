/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * The theme settings need the whole screen: an open split covers their right third, with 하단바, 모드 and the 사용 switch.
 * Over the map the split closes by itself when the map is left; this closes it for every other screen, once each time
 * the settings come up. A split opened while the settings are already in front was asked for and stays.
 */
public final class SettingsPanelClose {
    private static final long WAIT_MS=3000;
    private long done;
    /** openedAt: when the settings came up, 0 for never. True: close the panel now, then say closed(). */
    public boolean due(long openedAt,long now,int split,boolean call){
        if(openedAt<=done||openedAt>now)return false;
        // The panel belongs to the call, and a split that was not open is not touched later.
        if(call||split==0||now-openedAt>WAIT_MS){done=openedAt;return false;}
        return split==1;
    }
    /** The touch reached the stock handle. Without this the next look tries again. */
    public void closed(long openedAt){done=Math.max(done,openedAt);}
}
