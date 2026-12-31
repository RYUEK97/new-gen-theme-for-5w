/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;

import java.io.File;










public final class StockDipo {
    /** Firmware, md5. */
    public static final String[][] KNOWN={{"260902","3b26cdcbf3c43f75623311f2bdfc3471"},{"261103","68149781ee02dda1bb1fd3ee5d9f999a"}};
    /** Only the desktop tests change it. */
    public static String danpung="/data/nemesis/apps/danpung";
    private StockDipo(){}
    /** The md5 itself; with Danpung on the car, for a file nobody knows, that of the stock file of this firmware. */
    public static String of(String md5){
        for(String[] k:KNOWN)if(k[1].equals(md5))return md5;
        String product=product();
        // Kia K7, 2026-12-31: the K7 (YGPE) has its own file with the same names, and LivePatch packages (carplay-aa, Korea TBT)
        // change that file again: known by the car and its firmware, not by the hash.
        boolean k7=k7(product);
        if(!k7 && (md5==null || !new File(danpung).isDirectory()))return md5;
        for(String[] k:KNOWN)if(product.endsWith("."+k[0]))return k[1];
        return md5;
    }
    /** Kia K7 (YGPE), firmware 260902. */
    public static boolean k7(){return k7(product());}
    private static boolean k7(String product){return product.startsWith("YGPE.") && product.endsWith(".260902");}
    private static String product(){
        try{return String.valueOf(Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,"ro.build.product"));}
        catch(Exception | LinkageError failure){return "";}
    }
}
