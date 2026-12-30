/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;

import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;








public final class CarPlayHint {
    private static volatile CarPlayHint current;
    private final Method service,active;private final Field shown;
    CarPlayHint(ClassLoader loader,String shownField)throws Exception{
        Class<?> d=Class.forName("com.daudio.app.dipo.service.DipoService",false,loader);
        service=d.getDeclaredMethod("bC");service.setAccessible(true);
        active=d.getDeclaredMethod("er");active.setAccessible(true);
        shown=d.getDeclaredField(shownField);shown.setAccessible(true);
        if(active.getReturnType()!=boolean.class || shown.getType()!=boolean.class)throw new NoSuchFieldException(shownField);
    }
    public static void install(ModContext mod,LoadedApp app){
        try{
            CarPlayBuild build=CarPlayBuild.of(StockDipo.of(ModContext.md5("/system/app/HKMC_DiPO.odex")));
            if(build==null){mod.log("CarPlay voice hint: unsupported DiPO build");return;}
            current=new CarPlayHint(app.classLoader,build.hinted);mod.log("CarPlay voice hint ready");
        }catch(Exception | LinkageError e){mod.log("CarPlay voice hint unavailable: "+e);}
    }
    /** True when the hint just posted is to be dropped: no CarPlay is running. False also when that cannot be told. */
    public static boolean early(){CarPlayHint now=current;return now!=null && now.heldBack();}
    boolean heldBack(){
        try{
            Object s=service.invoke(null);
            if(s==null || (Boolean)active.invoke(s))return false;
            shown.setBoolean(s,false);return true;
        }catch(Exception | LinkageError unknown){return false;}
    }
}
