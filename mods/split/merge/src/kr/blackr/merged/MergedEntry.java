/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.merged;

import dalvik.system.DexClassLoader;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import hmgapi.hook.ModEntry;
import hmgapi.hook.Points;
import java.io.File;
import kr.blackr.split.media.StockDipo;












public final class MergedEntry extends ModEntry {
    private static final String[][] PARTS={
        {"split","split.jar","kr.blackr.split.hook.StockPanelEntry",null},
        {"mutepause","mutepause.jar","kr.ioniq5.mutepause.MutePause","mute_pause_enabled"},
        {"warmer","warmer.jar","kr.ioniq5.warmerhook.WarmerHook",null}};
    /** The optional points of mod.json, written there by merge/build-merged.sh. */
    static final String[] MUTE_POINTS={"framework.hkmc_loader.automotive_service","framework.window_manager_service.intercept_key"};
    static final String DIPO="com.daudio.app.dipo",DIPO_FILE="/system/app/HKMC_DiPO.odex";
    /** MD5 of the CarPlay app's file in 260902 and in 261103: mutepause.jar knows the DipoService members of these two. */
    static final String[] DIPO_MD5={"3b26cdcbf3c43f75623311f2bdfc3471","68149781ee02dda1bb1fd3ee5d9f999a"};
    private final ModEntry theme;
    private final ModEntry[] parts=new ModEntry[PARTS.length];
    private final boolean[] tried=new boolean[PARTS.length];

    public MergedEntry(){
        ModEntry t=null;
        try{t=(ModEntry)Class.forName("dev.neev.ccnc_media.UniversalEntry").newInstance();}
        catch(Throwable failure){android.util.Log.e("CcncMerged","theme entry unavailable: "+failure);}
        theme=t;
    }
    private ModEntry part(int i,ModContext mod,LoadedApp app){
        if(tried[i])return parts[i];
        tried[i]=true;
        String name=PARTS[i][0];
        try{
            if(PARTS[i][3]!=null && !mod.settingBoolean(PARTS[i][3],true)){android.util.Log.i("CcncMerged",name+" switched off in settings");return null;}
            String missing="mutepause".equals(name)?missingPoint():null;
            if(missing!=null){mod.log(name+" off: this car's map has no "+missing);return null;}
            File jar=new File(mod.dir,PARTS[i][1]);
            if(!jar.isFile()){android.util.Log.w("CcncMerged",name+" jar missing");return null;}
            File cache=app==null?new File("/data/hmgapi/dalvik-cache/"+mod.id+"-"+name)
                    :new File(app.context.getDir("hmgapi-dex",0),mod.id+"-"+name);
            if(!cache.isDirectory())cache.mkdirs();
            ClassLoader parent=MergedEntry.class.getClassLoader().getParent();
            DexClassLoader loader=new DexClassLoader(jar.getPath(),cache.getPath(),null,parent);
            parts[i]=(ModEntry)loader.loadClass(PARTS[i][2]).newInstance();
            android.util.Log.i("CcncMerged",name+" hooks loaded");
        }catch(Throwable failure){android.util.Log.e("CcncMerged",name+" hooks unavailable: "+failure);parts[i]=null;}
        return parts[i];
    }

    private static String missingPoint(){
        try{for(String p:MUTE_POINTS)if(!Points.has(p))return p;}
        catch(RuntimeException | LinkageError old){return null;}
        return null;
    }
    /** False in the CarPlay app when its file is not the one the mute-pause part was written for. */
    private static boolean fits(int i,ModContext mod,LoadedApp app){
        if(!"mutepause".equals(PARTS[i][0]) || app==null || !DIPO.equals(app.packageName))return true;
        String md5=ModContext.md5(DIPO_FILE),stock=StockDipo.of(md5);
        for(String known:DIPO_MD5)if(known.equals(stock))return true;
        mod.log("mutepause off: "+DIPO_FILE+" is "+md5+", not one of "+java.util.Arrays.toString(DIPO_MD5));
        return false;
    }
    @Override public void zygoteInit(ModContext mod) throws Throwable {
        if(theme!=null)try{theme.zygoteInit(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","theme zygoteInit: "+t);}
        // "NAV 버튼으로 검색을 열 때 음성인식": stands before the theme part's press on the microphone button
        if(theme!=null)NavVoice.install(mod);
        for(int i=0;i<PARTS.length;i++){
            ModEntry e=part(i,mod,null);
            if(e!=null)try{e.zygoteInit(mod);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" zygoteInit: "+t);}
        }
    }
    @Override public void appLoaded(ModContext mod,LoadedApp app) throws Throwable {
        // SystemUI's process under the name of its first package: only the split part has something for it (StartScreens).
        boolean shell=app!=null&&"com.android.keyguard".equals(app.packageName);
        if(theme!=null&&!shell)try{theme.appLoaded(mod,app);}catch(Throwable t){android.util.Log.e("CcncMerged","theme appLoaded: "+t);}
        for(int i=0;i<PARTS.length;i++){
            if(shell&&i>0)break;
            ModEntry e=part(i,mod,app);
            if(e!=null)try{if(fits(i,mod,app))e.appLoaded(mod,app);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" appLoaded: "+t);}
        }
    }
    @Override public void onSettingsChanged(ModContext mod) throws Throwable {
        if(theme!=null)try{theme.onSettingsChanged(mod);}catch(Throwable t){android.util.Log.e("CcncMerged","theme settings: "+t);}
        for(int i=0;i<PARTS.length;i++)if(parts[i]!=null)try{parts[i].onSettingsChanged(mod);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" settings: "+t);}
    }
    @Override public void onEnabled(ModContext mod,boolean enabled) throws Throwable {
        if(theme!=null)try{theme.onEnabled(mod,enabled);}catch(Throwable t){android.util.Log.e("CcncMerged","theme enabled: "+t);}
        for(int i=0;i<PARTS.length;i++)if(parts[i]!=null)try{parts[i].onEnabled(mod,enabled);}catch(Throwable t){android.util.Log.e("CcncMerged",PARTS[i][0]+" enabled: "+t);}
    }
}
