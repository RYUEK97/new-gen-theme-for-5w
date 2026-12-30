/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * What the stock's media window shows: its own cells, read as they stand there. The order, the names and which of them can be
 * started are the stock's; a press on a tile is a press on the cell (MediaHome).
 */
final class MediaHomeGrid {
    /** One cell. mode: the number the stock starts it with, -1 when it does not say. icon: the stock's own picture, 0 when it does not say. */
    static final class Entry {
        final View cell;final int mode,icon;final String name;final boolean on;
        Entry(View cell,int mode,int icon,String name,boolean on){this.cell=cell;this.mode=mode;this.icon=icon;this.name=name;this.on=on;}
        boolean looks(Entry o){return o!=null&&mode==o.mode&&icon==o.icon&&on==o.on&&name.equals(o.name);}
    }
    private final int grid,text;
    MediaHomeGrid(int grid,int text){this.grid=grid;this.text=text;}

    /** The view that holds the cells: the one child of the stock's pager. Null: this is not the window we know. */
    ViewGroup cells(View root){
        View pager=root.findViewById(grid);
        View in=pager instanceof ViewGroup&&((ViewGroup)pager).getChildCount()==1?((ViewGroup)pager).getChildAt(0):null;
        return in instanceof ViewGroup?(ViewGroup)in:null;
    }
    /** The stock makes all cells anew at every change. */
    static boolean same(ViewGroup cells,List<Entry> read){
        int n=cells.getChildCount();if(n!=read.size())return false;
        for(int i=0;i<n;i++){boolean has=false;View cell=cells.getChildAt(i);for(Entry e:read)has|=e.cell==cell;if(!has)return false;}
        return true;
    }
    List<Entry> read(ViewGroup cells){
        List<Entry> all=new ArrayList<Entry>();
        for(int i=0;i<cells.getChildCount();i++){
            View cell=cells.getChildAt(i);Object info=cell.getTag();
            View name=cell.findViewById(text);
            String s=name instanceof TextView&&((TextView)name).getText()!=null?((TextView)name).getText().toString():"";
            all.add(new Entry(cell,number(info,"mModeType",-1),number(info,"mIconEnable",0),s.replaceAll("\\s+"," ").trim(),cell.hasOnClickListeners()));
        }
        return shown(all);
    }
    /** In the order they are shown (MediaHomePlaces.order). */
    static List<Entry> shown(List<Entry> stock){
        int[] modes=new int[stock.size()];for(int i=0;i<modes.length;i++)modes[i]=stock.get(i).mode;
        List<Entry> all=new ArrayList<Entry>();for(int at:MediaHomePlaces.order(modes))all.add(stock.get(at));
        return all;
    }
    /** From the stock's data class, whose field names are kept as they are because it is written to a file. */
    private static int number(Object from,String field,int other){
        if(from==null)return other;
        try{Field f=from.getClass().getDeclaredField(field);f.setAccessible(true);return f.getInt(from);}
        catch(Exception | LinkageError e){return other;}
    }
}
