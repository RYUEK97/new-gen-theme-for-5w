/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * The stock navigation in its ccNC look (mod navi-ccnc): its clock stands at the right end of the map and its
 * own bar starts at 630. Over that map everything of ours at the right side starts below the clock: the card, the handle of
 * the climate bar, the notices and the ringing call. Only the open climate bar goes over the whole height; the clock moves aside. The package says so with a system property before the navigation
 * starts; it is asked anew each time, because a switch takes effect at the navigation's next start. Anything else than "1"
 * is the stock look, and every place is the one of before.
 */
public final class NaviLook {
    public static final String PROPERTY="neevc5g.navi.ccnc";
    /** The clock ends at 66; the notices' own margin (22) then puts their top at 94, level with the card. */
    public static final int CLOCK=72;
    public static final int BAR=630;
    /**
     * How far left of their own place the notices and the ringing call stand on the whole map: from 316 to 908, between the
     * speed sign and the turn boxes (925 at their widest). At the right end they would cover the distance to the next turn.
     * Not in the notices' ccNC look: those have places of their own.
     */
    public static final int ASIDE=988;
    /**
     * The whole map, without our card. With the card up the turn boxes end left of it, and a notice belongs over the card.
     * A ringing call builds the card anew, at the moment its own notice comes: sinceCard, in ms, says how long no card was there.
     */
    public static boolean whole(boolean below,long sinceCard){return below && sinceCard>=2000;}
    /** How far left of their own place the notices stand. stock: the notices' ccNC look. */
    public static int aside(boolean whole,boolean stock){return whole && !stock?ASIDE:0;}
    private NaviLook(){}
    public static boolean on(){
        try{return "1".equals(Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,PROPERTY));}
        catch(Exception | LinkageError unavailable){return false;}
    }
    /**
     * Whether our windows stand below the clock now. mapInFront is null for a screen that says neither yes nor no.
     * A card that is up over the map keeps its place while the map leaves: it is folded away at the same moment.
     */
    public static boolean below(boolean on,Boolean mapInFront,boolean before,boolean cardUp){
        if(!on)return false;
        if(mapInFront==null)return before;
        return mapInFront.booleanValue() || before && cardUp;
    }
    /**
     * The card over that map: 456 x 520 (as ccNC's own split widgets) and always as large as that, whatever stands in it. Its left
     * end is that of the navigation's music part, 16 from the right end of the screen and from the bar; as much further left as the open climate bar is wide. The navigation's own pictures take the same place.
     */
    public static final int CARD_LEFT=1448,CARD_TOP=94,CARD_RIGHT=1904,CARD_BOTTOM=614,STRIP=76;
    /** {left, top, right, bottom} on the screen. */
    public static int[] card(boolean strip){
        int by=strip?STRIP:0;
        return new int[]{CARD_LEFT-by,CARD_TOP,CARD_RIGHT-by,CARD_BOTTOM};
    }
    /** Left end of the stock handle (80 wide) of the open split: it ends where the card begins. */
    public static int handle(boolean strip){return card(strip)[0]-80;}




    public static int[] rail(boolean below,boolean coversBar,int screen,int barTop){
        return new int[]{0,below?Math.min(screen,BAR):coversBar?screen:Math.min(screen,barTop)};
    }
    /** {top, height} of the handle that opens and closes it: 28% of the screen, but not into the stock handle under it. */
    public static int[] grip(boolean below,int screen,int stockTop){
        int height=screen*28/100;
        return below?new int[]{CLOCK,Math.max(80,Math.min(height,stockTop-CLOCK))}:new int[]{0,height};
    }
}
