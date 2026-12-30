/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;








public final class ProviderUp {
    public static final String APP="kr.blackr.customsplit",FILE="/data/data/"+APP+"/files/provider-up";
    /** Starts the app's process without waiting for it. */
    public static final String WAKE=APP+".action.WAKE",RECEIVER="kr.blackr.split.WakeReceiver";
    public static final int UNKNOWN=-1,DOWN=0,UP=1;
    private ProviderUp(){}

    /** marker: what the file says, null when it cannot be read. name: the program with that number now, null when there is none. */
    public static int state(String marker,String name){
        int pid=number(marker);
        if(pid<=0)return UNKNOWN;                       // an app that writes none, or a file we may not read: asked as ever
        return APP.equals(name)?UP:DOWN;
    }
    public static int number(String marker){
        if(marker==null)return 0;
        String s=marker.trim();if(s.length()==0||s.length()>9)return 0;
        for(int i=0;i<s.length();i++)if(s.charAt(i)<'0'||s.charAt(i)>'9')return 0;
        return Integer.parseInt(s);
    }
    public static int now(){return now(FILE,"/proc");}
    public static int now(String file,String proc){
        String marker=text(new File(file));int pid=number(marker);
        return state(marker,pid>0?text(new File(proc,pid+"/cmdline")):null);
    }
    /** The app, once it has been published. */
    public static boolean write(File file,int pid){
        try{
            File dir=file.getParentFile();if(dir!=null)dir.mkdirs();
            File fresh=new File(file.getPath()+".new");
            FileOutputStream out=new FileOutputStream(fresh);
            try{out.write(Integer.toString(pid).getBytes("US-ASCII"));}finally{out.close();}
            fresh.setReadable(true,false);
            return fresh.renameTo(file);
        }catch(Exception e){return false;}
    }
    /** Up to the first zero or line end: a program's name in /proc ends with zeros. */
    static String text(File file){
        FileInputStream in=null;
        try{
            in=new FileInputStream(file);byte[] b=new byte[96];int n=in.read(b),end=0;
            while(end<n&&b[end]!=0&&b[end]!='\n')end++;
            return new String(b,0,end,"US-ASCII");
        }catch(Exception e){return null;}
        finally{if(in!=null)try{in.close();}catch(Exception ignored){}}
    }
}
