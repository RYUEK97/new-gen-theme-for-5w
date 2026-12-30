/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * What stands at the right end of the ccNC map, and when the navigation has to be told: at every change, every two seconds as
 * long as something stands there (so that it does not keep the place for a program that is gone), once when the map comes to
 * the front, and when it asks. Its clock, turn boxes, pictures and the right end of its bar go by this. UI thread.
 */
public final class RightSide {
    public static final String WORD="neevc5g.theme.RIGHT",ASK="neevc5g.navi.RIGHT_ASK";
    public static final long AGAIN_MS=2000;
    /** One word. strip: how much of the right end the climate bar takes when all has moved, 0 or 76. box: the card's place then. at 0: at once. */
    public static final class Word {
        public final int strip;public final boolean card;public final int[] box;public final long at;
        Word(int strip,boolean card,int[] box,long at){this.strip=strip;this.card=card;this.box=box;this.at=at;}
        @Override public String toString(){return "strip="+strip+" card="+card+" box="+java.util.Arrays.toString(box)+(at==0?" at once":" at "+at);}
    }
    private boolean known,map,card;
    private int strip;
    private int[] box;
    private long told;
    /**
     * map: the ccNC map is in front. box: the card's place on the screen; null: the place the next one would have.
     * at: when the way of 76 px begins, 0 for at once. now: SystemClock.uptimeMillis(). Null: nothing to say.
     */
    public Word look(boolean map,boolean strip,boolean card,int[] box,long at,long now){
        int takes=map && strip?NaviLook.STRIP:0;boolean stands=map && card;
        int[] place=box!=null?box:NaviLook.card(takes>0);
        boolean change=!known?map:takes!=this.strip || stands!=this.card || map && !java.util.Arrays.equals(place,this.box) || map && !this.map;
        boolean again=known && (takes>0 || stands) && (now-told>=AGAIN_MS || now<told);
        this.map=map;
        if(!change && !again)return null;
        known=true;this.strip=takes;this.card=stands;this.box=place;told=now;
        return new Word(takes,stands,place,change && at>now?at:0);
    }
    /** The navigation asks, or came up anew: the next look says it again. */
    public void asked(){known=false;}
}
