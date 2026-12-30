/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;

/**
 * Takes windows out of sight without closing them, and brings each back as it was. The camera's window lies below the split and
 * the climate bar: at the word that it comes, all of ours has to be gone in the same moment, not when it is built down. UI thread.
 */
final class SeeThrough {
    interface Windows { void update(View window,WindowManager.LayoutParams p); }
    private static final int DEAF=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
    private final Windows windows;
    private final java.util.LinkedHashMap<View,float[]> kept=new java.util.LinkedHashMap<View,float[]>();
    private boolean on;
    SeeThrough(Windows windows){this.windows=windows;}
    boolean on(){return on;}
    /** Also again while it lasts: a window that has come up since, or was laid out anew, goes too. */
    void hide(Iterable<View> all){
        on=true;
        for(View v:all){
            WindowManager.LayoutParams p=params(v);
            if(p==null || v.getParent()==null)continue;
            if(!kept.containsKey(v))kept.put(v,new float[]{p.alpha,(p.flags&DEAF)!=0?1:0});
            else if(p.alpha==0f && (p.flags&DEAF)!=0)continue;
            p.alpha=0f;p.flags|=DEAF;
            try{windows.update(v,p);}catch(RuntimeException gone){kept.remove(v);}
        }
    }
    void back(){
        on=false;
        for(java.util.Map.Entry<View,float[]> e:kept.entrySet()){
            WindowManager.LayoutParams p=params(e.getKey());
            if(p==null)continue;
            // Also for a window that is off the screen: the stock app may show it again with the same values.
            p.alpha=e.getValue()[0];if(e.getValue()[1]==0)p.flags&=~DEAF;
            if(e.getKey().getParent()!=null)try{windows.update(e.getKey(),p);}catch(RuntimeException gone){}
        }
        kept.clear();
    }
    private static WindowManager.LayoutParams params(View v){
        ViewGroup.LayoutParams p=v==null?null:v.getLayoutParams();
        return p instanceof WindowManager.LayoutParams?(WindowManager.LayoutParams)p:null;
    }
}
