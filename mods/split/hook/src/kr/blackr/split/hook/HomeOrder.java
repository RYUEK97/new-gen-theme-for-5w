/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;







final class HomeOrder {
    static final int LONGEST=6000;
    private HomeOrder(){}
    static String key(HomeTiles.Tile t,List<HomeTiles.Icon> icons){
        if(t.kind!=HomeTiles.OTHER||t.icon<0||t.icon>=icons.size())return "k"+t.kind;
        HomeTiles.Icon i=icons.get(t.icon);return (i.pack+"/"+i.screen).replace(',','_');
    }
    private static List<String> words(String saved){
        List<String> out=new ArrayList<String>();
        if(saved!=null)for(String w:saved.split(","))if(!w.isEmpty()&&!out.contains(w))out.add(w);
        return out;
    }
    /** tiles as they are without an order, in the saved order. */
    static List<HomeTiles.Tile> apply(List<HomeTiles.Tile> tiles,List<HomeTiles.Icon> icons,String saved){
        List<String> order=words(saved);if(order.isEmpty())return tiles;
        int n=tiles.size();String[] keys=new String[n];final int[] rank=new int[n];
        List<Integer> out=new ArrayList<Integer>();
        for(int i=0;i<n;i++){keys[i]=key(tiles.get(i),icons);rank[i]=order.indexOf(keys[i]);}
        for(int i=0;i<n;i++)if(rank[i]>=0){int w=0;while(w<out.size()&&rank[out.get(w)]<=rank[i])w++;out.add(w,i);}
        for(int i=0;i<n;i++)if(rank[i]<0){int w=i==0?0:out.indexOf(i-1)+1;out.add(w,i);}
        List<HomeTiles.Tile> made=new ArrayList<HomeTiles.Tile>(n);for(int i:out)made.add(tiles.get(i));
        return made;
    }
    /** The order to save after the tile at from of the shown ones was put at to. */
    static String moved(List<HomeTiles.Tile> shown,List<HomeTiles.Icon> icons,int from,int to,String saved){
        List<String> now=new ArrayList<String>();for(HomeTiles.Tile t:shown)now.add(key(t,icons));
        if(from<0||from>=now.size())return saved==null?"":saved;
        now.add(Math.max(0,Math.min(now.size()-1,to)),now.remove(from));
        // those that are away now stay behind the one they stood behind
        List<String> old=words(saved);
        for(int i=0;i<old.size();i++){String k=old.get(i);if(now.contains(k))continue;now.add(i==0?0:now.indexOf(old.get(i-1))+1,k);}
        StringBuilder b=new StringBuilder();for(String k:now){if(b.length()+k.length()+1>LONGEST)break;if(b.length()>0)b.append(',');b.append(k);}
        return b.toString();
    }
    // ---- where the cards stand: six columns a page; the map takes three of them, the media two, every other card one ----
    static int span(int kind){return kind==HomeTiles.MAP?3:kind==HomeTiles.MEDIA?2:1;}
    /**
     * The place (page * 6 + column) of every card: one after the other. A wide one that no longer fits on a page begins the next;
     * what it leaves free is filled by the next narrow ones, so that no page but the last has a gap.
     */
    static int[] places(List<HomeTiles.Tile> cards){
        int wide=HomeTiles.PER_PAGE;List<boolean[]> pages=new ArrayList<boolean[]>();int[] at=new int[cards.size()];
        for(int i=0;i<at.length;i++){
            int span=span(cards.get(i).kind);at[i]=-1;
            for(int p=0;at[i]<0;p++){
                if(p==pages.size())pages.add(new boolean[wide]);
                boolean[] taken=pages.get(p);
                for(int c=0;c+span<=wide&&at[i]<0;c++){
                    boolean free=true;for(int k=0;k<span;k++)free&=!taken[c+k];
                    if(!free)continue;
                    for(int k=0;k<span;k++)taken[c+k]=true;
                    at[i]=p*wide+c;
                }
            }
        }
        return at;
    }
    static int leaf(int place){return place/HomeTiles.PER_PAGE;}
    static int column(int place){return place%HomeTiles.PER_PAGE;}
    static int pages(int[] places){int most=-1;for(int p:places)most=Math.max(most,leaf(p));return most+1;}
    /** The places while the card at from is held over the one at to, each by its own number of now. */
    static int[] places(List<HomeTiles.Tile> cards,int from,int to){
        List<HomeTiles.Tile> then=new ArrayList<HomeTiles.Tile>(cards);then.add(to,then.remove(from));
        int[] p=places(then),out=new int[p.length];
        for(int i=0;i<out.length;i++)out[i]=p[i==from?to:slot(i,from,to)];
        return out;
    }
    /** Which one in the row a lifted card becomes when it is let go with its left edge over a column (a part of one, too) of a page. */
    static int goal(List<HomeTiles.Tile> cards,int from,int page,float column){
        int best=from;float least=Float.MAX_VALUE;
        for(int to=0;to<cards.size();to++){
            int p=places(cards,from,to)[from];
            float far=Math.abs(leaf(p)-page)*100+Math.abs(column(p)-column)+Math.abs(to-from)*1e-4f;
            if(far<least){least=far;best=to;}
        }
        return best;
    }
    /** The number of a card while one is lifted: they close up behind the lifted one and make room at its goal. */
    static int slot(int i,int lifted,int goal){if(lifted<0||i==lifted)return i==lifted?goal:i;int s=i<lifted?i:i-1;return s>=goal?s+1:s;}
}
