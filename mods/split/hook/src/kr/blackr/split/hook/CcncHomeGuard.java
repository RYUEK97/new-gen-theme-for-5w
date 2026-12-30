/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;

/**
 * Keeps a home app that dies in our look from doing so for ever. Before the look goes on, a file says so; after half a minute of
 * life it is taken away. Two starts in a row that did not live that long: the stock home for the rest of this boot.
 */
final class CcncHomeGuard {
    static final long ALIVE_MS=30000;
    private static final int DEATHS=2;
    private final File file;
    private final String boot;
    private final int before;
    private boolean begun;
    CcncHomeGuard(File file,String boot){this.file=file;this.boot=boot;before=read();}
    static String thisBoot(){return line(new File("/proc/sys/kernel/random/boot_id"));}
    /** May the look be put on in this life of the home app? */
    boolean allowed(){return !boot.isEmpty()&&before<DEATHS;}
    int deaths(){return before;}
    /** On the disk before the first change to the stock's page. False: it could not be written, and then nothing is changed. */
    boolean begin(){
        if(begun)return true;
        FileOutputStream out=null;
        try{
            out=new FileOutputStream(file);out.write((boot+" "+(before+1)).getBytes("US-ASCII"));out.getFD().sync();
            begun=true;return true;
        }catch(Exception e){return false;}
        finally{if(out!=null)try{out.close();}catch(Exception ignored){}}
    }
    void alive(){file.delete();}
    private int read(){
        String[] said=line(file).split(" ");
        if(said.length!=2||!said[0].equals(boot))return 0;
        try{return Math.max(0,Integer.parseInt(said[1]));}catch(NumberFormatException e){return DEATHS;}
    }
    private static String line(File file){
        BufferedReader in=null;
        try{in=new BufferedReader(new FileReader(file));String line=in.readLine();return line==null?"":line.trim();}
        catch(Exception e){return "";}
        finally{if(in!=null)try{in.close();}catch(Exception ignored){}}
    }
}
