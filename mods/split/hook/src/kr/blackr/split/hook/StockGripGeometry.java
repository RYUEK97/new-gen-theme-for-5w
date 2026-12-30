/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

/** Match the stock handle's window, shifting the replacement left of the open rail. */
final class StockGripGeometry {
    static boolean atRightEdge(int screenWidth,int screenHeight,int left,int top,int width,int height){
        return width==80 && height==192 && left>=0 && left+width==screenWidth && top>=0 && top+height<=screenHeight;
    }
    private StockGripGeometry() {}
    static int width(boolean railOpen){return railOpen?40:80;}
    static int right(int screenWidth,int stockLeft,int stockWidth,int railWidth){
        return screenWidth-stockLeft-stockWidth+railWidth;
    }
    /** How far left of the open bar a touch still means the bar. Beyond it is the map, and the handles keep their own place. */
    static final int GUARD=24;
    /** The heights beside the open bar that no handle covers, as {top,height}: a touch there went to the map. */
    static int[][] guards(int topHandle,int stockTop,int stockHeight,int bottom){
        java.util.ArrayList<int[]> found=new java.util.ArrayList<int[]>();
        int from=topHandle;
        if(stockTop>from)found.add(new int[]{from,Math.min(stockTop,bottom)-from});
        from=Math.max(from,stockTop+stockHeight);
        if(bottom>from)found.add(new int[]{from,bottom-from});
        return found.toArray(new int[0][]);
    }
    /** A touch at this screen x means the key of the bar whose left side is at bar. */
    static boolean beside(float x,int bar){return x>=bar-GUARD&&x<bar;}
    /** The finger went on to the map: it was a drag of the map, not a press of the key. */
    static boolean dragged(float x,int bar){return x<bar-GUARD-8;}
    /** Across the bar's window, for a touch that landed beside it. */
    static float onRail(float x,int bar){return Math.max(1f,x-bar);}
}
