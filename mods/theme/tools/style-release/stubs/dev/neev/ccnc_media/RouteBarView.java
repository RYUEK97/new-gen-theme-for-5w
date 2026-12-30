/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;
class RouteBarView {
    enum Placement { STOCK, KEEP_ARROW, REPLACE_ARROW, RIGHT }
    String shown="",place="";
    boolean guidance,second,destination;
    public boolean isShown(){return true;}
    void configure(Placement mode,int symbol,String actionName){}
    void showRoute(boolean guidance,String arrival,String location,boolean battery,boolean destination){this.guidance=guidance;shown=arrival;place=location;second=battery;this.destination=destination;}
}
