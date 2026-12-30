/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;













final class CarPlayCallKey {
    private boolean inputOpen, dropPending;
    synchronized void inputOpened(){inputOpen=true;}
    synchronized void inputClosed(){inputOpen=false;}
    synchronized void sessionEnded(){inputOpen=false;dropPending=false;}
    /** @return true when this HookSwitch edge has to be sent as Drop. The release follows its own press. */
    synchronized boolean dropInstead(String key,boolean down,boolean phoneCallHeld){
        if(!"HookSwitch".equals(key))return false;
        if(down){dropPending=inputOpen && phoneCallHeld;return dropPending;}
        boolean drop=dropPending;dropPending=false;return drop;
    }
}
