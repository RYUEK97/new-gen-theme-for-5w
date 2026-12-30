/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * The media home (MEDIA pressed long, in the program of the stock's media window) and the split process. The page says when it is
 * up; as long as it is, it does not count as a departure from what was in front, so that the card and the climate bar over the map
 * stay as they are, and it is told where they stand. UI thread of the split process.
 */
public final class MediaHomeSide {
    public static final String GATE="com.hkmc.av.app.mediagate",SPLIT="com.mobis.splitscreen.right";
    /** Page to split: "up" true or false. Split to page: "strip" 0 or 76, "left" where the first thing at the right end begins, 1920 when there is none, "margin" 0 or 76: a climate bar at the left end (RailSides). */
    public static final String UP="neevc5g.theme.MEDIA_HOME",SIDE="neevc5g.theme.MEDIA_HOME_SIDE";
    private boolean up;private int strip,left,margin;private boolean told;
    public void page(boolean up){this.up=up;told=false;}
    public boolean up(){return up;}
    /** Whether the map is in front: over our page the answer of before still counts. */
    public Boolean front(String top,Boolean answer,Boolean before){return up&&GATE.equals(top)?before:answer;}
    /** {strip, left} when the page has to be told, else null. card: the card's box or null. */
    public int[] look(boolean strip,int[] card){return look(strip,card,0);}
    /** {strip, left, margin}. */
    public int[] look(boolean strip,int[] card,int margin){
        if(!up)return null;
        int s=strip?NaviLook.STRIP:0,l=card!=null?card[0]:1920-s;
        if(told&&s==this.strip&&l==left&&margin==this.margin)return null;
        told=true;this.strip=s;left=l;this.margin=margin;
        return new int[]{s,l,margin};
    }
}
