/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * Where the climate bar over the ccNC map stands: at the right end (as always), at the left end, or one at each end. Each bar
 * is 76 wide and stands above the navigation's own bar (0..630). A bar at the right moves the card, the turn boxes and the clock 76 to the left (RightSide);
 * a bar at the left moves the navigation's left column, and everything else that begins at the left end, 76 to the right.
 * With RIGHT nothing here is used: no window, no word and no place differs from before.
 */
public final class RailSides {
    public static final int RIGHT=0,LEFT=1,BOTH=2,WIDTH=NaviLook.STRIP;
    /** Said to everybody (no package), only when a bar can stand at the left: extras left (0 or 76), at, ms, run, time. */
    public static final String WORD="neevc5g.theme.LEFT";
    private RailSides(){}

    public static int of(String name){return "left".equals(name)?LEFT:"both".equals(name)?BOTH:RIGHT;}
    /** What a bar that is shown takes of the right end, and of the left end. */
    public static int right(int side,boolean shown){return shown && side!=LEFT?WIDTH:0;}
    public static int left(int side,boolean shown){return shown && side!=RIGHT?WIDTH:0;}

    // --- two bars: the driver's things at the left, the passenger's and those of the whole car at the right
    private static final java.util.List<String> DRIVER=java.util.Arrays.asList("auto","temperature","fan","wheel");

    public static String[] items(int side,boolean leftBar,String[] order){return items(side,leftBar,order,false);}

    private static final String[] OTHER={"passenger","sync","outlet","ac","heater"};

    public static String[] items(int side,boolean leftBar,String[] order,boolean usual){
        if(side!=BOTH || order==null)return order;
        if(usual && !leftBar)return OTHER.clone();
        java.util.ArrayList<String> mine=new java.util.ArrayList<String>();

        if(leftBar){for(String id:DRIVER)if(java.util.Arrays.asList(order).contains(id))mine.add(id);return mine.toArray(new String[0]);}
        for(String id:order)if(!DRIVER.contains(id))mine.add(id);
        return mine.toArray(new String[0]);
    }

    // --- places on the screen (1920 wide), for one side chosen, a bar shown or not, a card up or not
    /** {left, right} of the bar at the left and at the right; null where none stands. */
    public static int[][] bars(int side,boolean shown){
        return new int[][]{left(side,shown)>0?new int[]{0,WIDTH}:null,right(side,shown)>0?new int[]{1920-WIDTH,1920}:null};
    }
    /** The card: only a bar at the right moves it. */
    public static int[] card(int side,boolean shown){return NaviLook.card(right(side,shown)>0);}
    /** Right end of the turn boxes and lists: 16 from the screen's end or the bar, and 16 left of the card. */
    public static int boxEnd(int side,boolean shown,boolean card){return card?card(side,shown)[0]-16:1920-16-right(side,shown);}
    /** Right end of the clock's digits as the navigation is told to draw them. */
    public static int clockEnd(int side,boolean shown){return 1900-right(side,shown);}
    /** Left end of the navigation's left column (its buttons are 104 wide and stand 17 from the end). */
    public static int column(int side,boolean shown){return 17+left(side,shown);}
    /** {left, right} of what is left for the map's own things between the bars. */
    public static int[] free(int side,boolean shown){return new int[]{left(side,shown),1920-right(side,shown)};}

    // --- what stands at the left now, for whoever draws in the same process (home, media home, N page, notices ..)
    private static volatile int leftNow;
    private static volatile long leftAt;
    /** 0 or 76: how far from the left end a page has to begin. It is the place at the end of the way. */
    public static int leftMargin(){return leftNow;}
    /** When the way of 76 px to that place begins (SystemClock.uptimeMillis, RightMove.MS long); 0: it stands there. */
    public static long leftMarginAt(){return leftAt;}
    public static void stands(int left,long at){leftNow=left;leftAt=at;}

    /** When the others are told of the left end: at a change, and every two seconds as long as a bar stands there. */
    public static final class Told {
        private boolean known;private int left;private long told;
        /** Null: nothing to say. Else {left, at}; at 0: at once. */
        public long[] look(int left,long at,long now){
            boolean change=known?left!=this.left:left>0;
            boolean again=known && left>0 && (now-told>=RightSide.AGAIN_MS || now<told);
            if(!change && !again)return null;
            known=true;this.left=left;told=now;
            return new long[]{left,change && at>now?at:0};
        }
        /** Once a bar stood at the left the word goes on being added, also with 0. */
        public boolean known(){return known;}
        public void asked(){if(known)left=-1;}
    }
    /** The right end said again together with a new left end. */
    public static RightSide.Word again(RightSide.Word last){
        return last==null?new RightSide.Word(0,false,NaviLook.card(false),0):new RightSide.Word(last.strip,last.card,last.box,0);
    }
}
