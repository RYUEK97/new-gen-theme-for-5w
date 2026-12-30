/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Handler;
import android.os.SystemClock;
import android.view.View;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/** Single-hook integration candidate wired behind a disabled StockPanelEntry flag.
 * Before enabling it, remove the theme's q.w() hook and the diagnostic observer,
 * and verify fresh configuration, priority evidence and the real OSD window.
 */
final class MediaOffNoticeHook {
    interface Evidence { Snapshot read(); }
    static final class Snapshot {
        final boolean enabled,priorityVerified,rounded,light;
        final int railWidth,panelHeight,color;
        final View osdWindow;
        Snapshot(boolean enabled,boolean priorityVerified,View osdWindow,int railWidth,
                int panelHeight,boolean rounded,boolean light,int color) {
            this.enabled=enabled;this.priorityVerified=priorityVerified;this.osdWindow=osdWindow;
            this.railWidth=railWidth;this.panelHeight=panelHeight;this.rounded=rounded;this.light=light;this.color=color;
        }
    }
    private final Handler ui;
    private final MediaOffNoticeRunner runner;
    private boolean installed;

    MediaOffNoticeHook(final ModContext mod,Handler ui,final Evidence evidence,final Method showing) {
        if(mod==null || ui==null || evidence==null || showing==null)throw new IllegalArgumentException();
        this.ui=ui;
        final MediaOffNoticeCandidate candidate=new MediaOffNoticeCandidate(ui);
        runner=new MediaOffNoticeRunner(new MediaOffNoticeRunner.Scheduler(){
            public long now(){return SystemClock.elapsedRealtime();}
            public void post(Runnable work){MediaOffNoticeHook.this.ui.post(work);}
            public void postDelayed(Runnable work,long delay){MediaOffNoticeHook.this.ui.postDelayed(work,delay);}
        },new MediaOffNoticeRunner.Driver(){
            private Snapshot current;
            public boolean permitted(){current=evidence.read();return mod.enabled() && current!=null && current.enabled && current.priorityVerified;}
            public Boolean showing(Object owner){
                try {Object state=showing.invoke(owner);return state instanceof Boolean?(Boolean)state:null;}
                catch(Exception | LinkageError ignored){return null;}
            }
            public void update(Object owner){
                candidate.update(current.enabled,current.priorityVerified,owner,current.osdWindow,current.railWidth,
                        current.panelHeight,current.rounded,current.light,current.color);
            }
            public void clear(){candidate.clear();}
        });
    }
    /** The stock media off panel, only when it, its own notice and their base class all fit. */
    private static Class<?> stock(ClassLoader loader){
        Class<?> panel=StockShape.get("media-off",loader);
        return panel==null || StockShape.get("media-osd",loader)==null || StockShape.get("media-view",loader)==null?null:panel;
    }
    static MediaOffNoticeHook create(ModContext mod,LoadedApp app,Handler ui,Evidence evidence) {
        if(app==null || !"com.mobis.splitscreen.right".equals(app.packageName))return null;
        try {
            Class<?> owner=stock(app.classLoader);
            if(owner==null)return null;
            Method showing=owner.getMethod("isOsdShowing");
            if(showing.getReturnType()!=Boolean.TYPE || Modifier.isStatic(showing.getModifiers()))return null;
            return new MediaOffNoticeHook(mod,ui,evidence,showing);
        } catch(Exception | LinkageError ignored){return null;}
    }
    boolean install(ModContext mod,LoadedApp app) {
        if(installed || app==null || !"com.mobis.splitscreen.right".equals(app.packageName))return false;
        try {
            Class<?> owner=stock(app.classLoader);
            if(owner==null)return false;
            Method show=owner.getDeclaredMethod("w");
            if(show.getReturnType()!=Void.TYPE || Modifier.isStatic(show.getModifiers()))return false;
            show.setAccessible(true);
            Bridge.hookMethod(show,new MethodHook(){
                @Override protected void afterHookedMethod(Param p){
                    if(mod.enabled() && !p.hasThrowable() && p.thisObject!=null)runner.afterStockShow(p.thisObject);
                }
            });
            installed=true;return true;
        } catch(Exception | LinkageError ignored){return false;}
    }
    void stop(){ui.post(()->runner.stop());}
}
