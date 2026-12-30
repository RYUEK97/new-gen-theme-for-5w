/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

import android.graphics.Typeface;
import java.io.File;








public final class Fonts {
    private Fonts(){}
    public static final int REGULAR=0,MEDIUM=1,SEMIBOLD=2,BOLD=3;
    /** Where the package's files are (core.sh add: mods/<id>, readable by all). */
    public static String dir="/data/ngcore/mods/new-gen-theme-for-5w/fonts/";
    /** Kept by the settings app while the choice is 순정 (FontChoice); no file: Asta Sans. */
    public static String stockMark="/data/data/kr.blackr.customsplit/files/font-stock";
    private static final String[] FILES={"AstaSans-Regular.ttf","AstaSans-Medium.ttf","AstaSans-SemiBold.ttf","AstaSans-Bold.ttf"};
    private static final Typeface[] faces=new Typeface[4];
    private static final long[] tried=new long[4];
    private static boolean on=true;private static long asked;

    /** Asta Sans is chosen. Looked up at most once in two seconds, so a draw may ask every time. */
    public static synchronized boolean on(){
        long now=System.nanoTime()/1000000L;
        if(asked==0||now-asked>2000){asked=now==0?1:now;try{on=!new File(stockMark).exists();}catch(RuntimeException e){on=true;}}
        return on;
    }
    /** Chosen and its regular face can be read: fake bold and the like may then be left to the real weights. */
    public static boolean ours(){return face(REGULAR,null)!=null;}
    public static Typeface regular(Typeface stock){return face(REGULAR,stock);}
    public static Typeface medium(Typeface stock){return face(MEDIUM,stock);}
    public static Typeface semibold(Typeface stock){return face(SEMIBOLD,stock);}
    public static Typeface bold(Typeface stock){return face(BOLD,stock);}
    /** The strong weight where the place had "bold" (ccNC's own strong text is nearer SemiBold than Bold), else regular. */
    public static Typeface pick(boolean strong,Typeface stock){return face(strong?SEMIBOLD:REGULAR,stock);}

    public static synchronized Typeface face(int weight,Typeface stock){
        if(weight<0||weight>=FILES.length||!on())return stock;
        Typeface t=faces[weight];
        if(t==null){
            long now=System.nanoTime()/1000000L;
            if(tried[weight]!=0&&now-tried[weight]<5000)return stock;   // a missing file is not asked for at every draw
            tried[weight]=now==0?1:now;
            try{File f=new File(dir+FILES[weight]);if(f.isFile()&&f.length()>100000)t=Typeface.createFromFile(f.getPath());}
            catch(RuntimeException | LinkageError unreadable){t=null;}
            faces[weight]=t;
        }
        return t!=null?t:stock;
    }
    /**
     * The font has every sign of this text. Asta Sans lacks two of ours (next and previous track: see MISSING; the car's own face lacks them too), and Android 4.4
     * would then take the sign from the system face by itself; this is for the places that must know the width beforehand.
     */
    public static boolean covers(CharSequence text){
        if(text==null)return true;
        for(int i=0;i<text.length();i++)if(MISSING.indexOf(text.charAt(i))>=0)return false;
        return true;
    }

    public static String MISSING="\u23ed\u23ee";
}
