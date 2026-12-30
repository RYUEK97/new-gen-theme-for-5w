/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;














public final class NaviCardRule {
    private NaviCardRule(){}
    public static final int PLACE=0,TURNS=1,END=2;
    /** The navigation tells its turn twice a second, the card asks again every five: older than this is of a way that is over. */
    public static final long FRESH_MS=12000;
    public static final int CARD_W=456,CARD_H=520;

    public static int view(boolean guiding,boolean turn,boolean mapInFront){
        if(!guiding)return PLACE;
        return turn && !mapInFront?TURNS:END;
    }
    public static boolean fresh(long toldAt,long now){return toldAt>0 && now-toldAt<=FRESH_MS && now-toldAt>=-1000;}
    /** The name of the car's place as ccNC writes it. */
    public static String place(String address){
        String a=address==null?"":address.trim();
        return a.isEmpty() || a.endsWith("부근")?a:a+" 부근";
    }
    /** "3.1 km" of the navigation, without the blank: as on the home card. */
    public static String rest(String said){return said==null?"":said.replace(" ","").trim();}
    /** The name of the crossing: nothing when the navigation gives none (blanks, or a line of dashes). */
    public static String crossing(String said){
        String s=said==null?"":said.trim();
        return s.isEmpty() || s.matches("[-_. ]+")?"":s;
    }
}
