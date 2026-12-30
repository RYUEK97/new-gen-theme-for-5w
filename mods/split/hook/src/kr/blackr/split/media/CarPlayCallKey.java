package kr.blackr.split.media;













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
