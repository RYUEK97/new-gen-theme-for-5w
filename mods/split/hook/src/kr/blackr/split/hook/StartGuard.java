/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.SharedPreferences;
import android.os.Handler;

/** Two starts of a part in one boot that did not live for half a minute: the part stays away until the next boot. */
final class StartGuard{
    private final SharedPreferences kept;private final Handler ui;private final String tag;
    StartGuard(SharedPreferences kept,Handler ui,String tag){this.kept=kept;this.ui=ui;this.tag=tag;}
    boolean begin(){
        String boot="";
        try{java.io.BufferedReader in=new java.io.BufferedReader(new java.io.FileReader("/proc/sys/kernel/random/boot_id"));try{boot=String.valueOf(in.readLine());}finally{in.close();}}catch(java.io.IOException unknown){}
        int deaths=boot.equals(kept.getString("boot",null))?kept.getInt("deaths",0)+(kept.getBoolean("begun",false)?1:0):0;
        boolean may=deaths<2;
        kept.edit().putString("boot",boot).putInt("deaths",deaths).putBoolean("begun",may).commit();
        if(may)ui.postDelayed(survived,30000);else android.util.Log.w(tag,"stays away in this boot: the split died twice right after it came");
        return may;
    }
    private final Runnable survived=new Runnable(){public void run(){kept.edit().putBoolean("begun",false).putInt("deaths",0).apply();}};
    void off(){ui.removeCallbacks(survived);kept.edit().putBoolean("begun",false).apply();}
}
