/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import java.util.ArrayList;
import java.util.List;








final class HomeTiles {
    static final int EV=1,N=2,PROJECTION=3,CLIMATE=4,MEMO=5,SEAT=6,CAM=7,VALET=8,PAY=9,CAR_TO_HOME=10,BLUELINK=11,SETUP=12,
            SLEEP=22,OTHER=30,NOTICE=40,MANUAL=41;
    /** Not tiles: on the first page, or part of another tile. */
    static final int MAP=-1,PHONE=-2,MEDIA=-3,MUSIC=-4,HEAT=-5;
    static final int PER_PAGE=6;
    /** An icon of the stock home, in the stock's order. */
    static final class Icon {
        final String pack,screen,name;final boolean dim;
        Icon(String pack,String screen,String name,boolean dim){this.pack=pack==null?"":pack;this.screen=screen==null?"":screen;this.name=name==null?"":name;this.dim=dim;}
    }
    static final class Tile {
        final int kind;final String name;final boolean dim;
        /** The stock icon whose click this tile performs; -1: our own N page. */
        final int icon;
        Tile(int kind,String name,boolean dim,int icon){this.kind=kind;this.name=name;this.dim=dim;this.icon=icon;}
        @Override public String toString(){return kind+":"+name+(dim?"(dim)":"")+"@"+icon;}
    }
    private HomeTiles(){}

    /** What an icon is, by the program it starts (the same in every language). */
    static int kind(Icon i){
        String p=i.pack,s=i.screen;
        if(p.equals("com.mnsoft.navi"))return MAP;
        if(p.equals("com.hkmc.bluetooth"))return PHONE;
        if(p.startsWith("com.hkmc.av.app.radio")||p.equals("com.daudio.av.app.dmb")||p.equals("com.daudio.av.app.usbmusic")||p.equals("com.daudio.av.app.usbvideo")
                ||p.equals("com.hkmc.av.app.naturesound")||p.equals("mediagate")||s.contains("MediaGate")||p.contains("mediagate"))return MEDIA;
        if(p.startsWith("com.daudio.app.musicstreaming"))return MUSIC;
        if(p.equals("com.hkmc.telematics.service.apps.climate"))return s.endsWith("SWRCFrontSeatHeatVentControl")?HEAT:s.endsWith(".UIClimate")?CLIMATE:OTHER;
        if(p.equals("com.hkmc.daudio.app.ev")||p.equals("com.hkmc.daudio.app.ev3"))return EV;
        if(p.equals("PhoneProjection_PackageName"))return PROJECTION;
        if(p.equals("com.daudio.app.voicememo"))return MEMO;
        if(s.endsWith(".SeatArrangementSettings"))return SEAT;
        if(p.equals("com.daudio.app.dvrs"))return CAM;
        if(p.equals("valetmode"))return VALET;
        if(p.equals("carpay"))return PAY;
        if(p.equals("com.hkmc.telematics.apps.iot"))return CAR_TO_HOME;
        if(p.equals("com.android.settings"))return s.endsWith(".Settings")?SETUP:s.contains("Manual")?MANUAL:OTHER;
        if(p.equals("notification"))return NOTICE;
        if(s.endsWith(".BluelinkUvoMenu"))return BLUELINK;
        if(p.equals("com.android.rear_care")&&s.endsWith(".RearCareModeMainActivity"))return SLEEP;
        return OTHER;
    }
    /**
     * quick: our quick control is on (it has the card of the rear seats' sleep mode). n: our N page is on. mediaHome: the media
     * card of the first page opens the media home, where the music services are, too.
     */
    static List<Tile> tiles(List<Icon> icons,boolean quick,boolean n,boolean mediaHome){
        List<Tile> known=new ArrayList<Tile>(),rest=new ArrayList<Tile>(),last=new ArrayList<Tile>();
        boolean climate=false;
        for(Icon i:icons)if(kind(i)==CLIMATE)climate=true;
        for(int at=0;at<icons.size();at++){
            Icon i=icons.get(at);int k=kind(i);
            if(i.name.isEmpty()||k==MAP||k==PHONE||k==MEDIA||k==MUSIC&&mediaHome||k==HEAT&&climate||k==SLEEP&&quick)continue;
            if(k==MUSIC||k==HEAT)k=OTHER;
            Tile t=new Tile(k,i.name,i.dim,at);
            if(k<=SETUP){int w=0;while(w<known.size()&&known.get(w).kind<=k)w++;known.add(w,t);}
            else if(k>=NOTICE){int w=0;while(w<last.size()&&last.get(w).kind<=k)w++;last.add(w,t);}
            else rest.add(t);
        }
        if(n){int w=0;while(w<known.size()&&known.get(w).kind<=EV)w++;known.add(w,new Tile(N,"N",false,-1));}
        known.addAll(rest);known.addAll(last);return known;
    }
    /** What the phone projection's tile stands for now. The stock itself gives its icon the name of what is connected, and its own again after. */
    static final int NONE=0,CARPLAY=1,ANDROID_AUTO=2;
    /** carplay, auto: the stock's own two names. */
    static int projected(Tile t,String carplay,String auto){
        if(t.kind!=PROJECTION)return NONE;
        return t.name.equalsIgnoreCase(carplay)?CARPLAY:t.name.equalsIgnoreCase(auto)?ANDROID_AUTO:NONE;
    }
    /** Where a name too long for one line is broken: at the last blank before the letters that fit, else after them. fits: how many do. */
    static int cut(String s,int fits){
        if(fits>=s.length())return s.length();
        int blank=s.lastIndexOf(' ',fits);return blank>0?blank:Math.max(1,fits);
    }
    static int pages(int tiles){return (tiles+PER_PAGE-1)/PER_PAGE;}
}
