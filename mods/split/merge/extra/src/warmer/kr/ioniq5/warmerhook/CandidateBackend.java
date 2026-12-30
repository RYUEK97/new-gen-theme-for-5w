/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;

import android.content.Context;
import android.view.View;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import kr.ioniq5.warmerui.CallbackRegistry;
import kr.ioniq5.warmerui.ResearchOverlay;

/** Experimental CP candidate. Dipo foreground is an approximation, not a
 * verified CarPlay session; visible Android window is not proof of GPU z-order. */
final class CandidateBackend implements AsyncUiOpener.Backend,CandidateController.Proof {
 private final ModContext mod; private final FailClosedModeState.Access mode;
 private final AndroidCacheSource source;private final CallbackRegistry registry;private final Method stock;private final AndroidDipoSession dipo;
 private volatile ClimateModeObserver options;
 private volatile String gateReason="not_checked";
 void reportGate(String async){try{mod.log("WARMER_GATE async="+async+" last_worker_reason="+gateReason);}catch(Throwable ignored){}}
 private static final class Session {
  final Object owner,service,modeService,dipoService;final boolean allScreens;
  /** One per held-back stock popup: a recovery works once, and this session lives for many presses of the button. */
  private StockRecovery recovery;
  synchronized StockRecovery held(boolean next){if(next)recovery=new StockRecovery(owner,this,this);return recovery;}
  Session(Object owner,Object service,Object modeService,Object dipoService,boolean allScreens){this.owner=owner;this.service=service;this.modeService=modeService;this.dipoService=dipoService;this.allScreens=allScreens;}
 }
 CandidateBackend(ModContext m,FailClosedModeState.Access a,AndroidCacheSource s,CallbackRegistry r,Method original){mod=m;mode=a;source=s;registry=r;stock=original;dipo=new AndroidDipoSession(original.getDeclaringClass().getClassLoader());}
 void setOptions(ClimateModeObserver value){options=value;}
 private boolean allScreens(){ClimateModeObserver value=options;return value!=null&&value.allScreens();}
 // Read-only mode probe, called only by the dedicated foreground worker.
 Boolean foreground(Object owner){
  try{if(!enabled()||owner==null)return null;if(allScreens())return Boolean.TRUE;Object token=mode.service();
   if(token==null||!mode.alive(token)||!mode.sameService(token))return null;
   Boolean shown=mode.flag(token,"isForegroundActivity",FailClosedModeState.DIPO);
   return mode.alive(token)&&mode.sameService(token)?shown:null;
  }catch(Throwable ignored){return null;}
 }
 /** For the popup in the ccNC look: it leaves at once, without a stock popup after it. */
 boolean yields(Object owner){return owner!=null&&FailClosedModeState.yields(mode,owner);}
 /** For the band: nothing on the screen goes before it. */
 boolean free(Object owner){return owner!=null&&FailClosedModeState.diagnostic(mode,owner,false)==0;}
 boolean listenerForOwner(Object listener,Object owner){return registry.listenerForOwner(listener,owner);}
 boolean enabled(){try{ClimateModeObserver value=options;String selected=value==null?null:value.mode();return mod.enabled()&&(selected==null?mod.settingBoolean("experimentalOverlay",false):value.allScreens());}catch(Throwable e){return false;}}
 public Object session(Object owner){
  try{if(!enabled()){gateReason="disabled";return null;}
   if(registry.snapshot(owner)==null){gateReason="snapshot_missing";return null;}
   boolean general=allScreens();
   int modeGate=FailClosedModeState.diagnostic(mode,owner,!general);if(modeGate!=0){gateReason="mode_"+modeGate;return null;}
   Object service=source.open(),modeService=mode.service(),dipoService=general?null:dipo.open();
   if(service==null){gateReason="climate_service_missing";return null;}
   if(modeService==null){gateReason="mode_service_missing";return null;}
   if(!general&&dipoService==null){gateReason="dipo_service_missing";return null;}
   if(!general&&!dipo.active(dipoService)){gateReason="dipo_not_active";return null;}
   if(!source.unchanged(service)||!mode.alive(modeService)||!mode.sameService(modeService)){gateReason="service_changed";return null;}
   Session s=new Session(owner,service,modeService,dipoService,general);
   CandidateController c=new CandidateController(owner,s,service,registry,source,this);
   ResearchOverlay.Snapshot snap=c.snapshot();if(snap==null||!c.snapshotValidated(snap)){gateReason="snapshot_invalid";return null;}
   gateReason="ready";return s;
  }catch(Throwable e){gateReason="exception";return null;}
 }
 public Context climateContext(Object owner){try{Field f=owner.getClass().getDeclaredField("mContext");if(f.getType()!=Context.class)return null;f.setAccessible(true);return (Context)f.get(owner);}catch(Throwable e){return null;}}
 public ResearchOverlay.Controller controller(Object owner,Object session){if(!(session instanceof Session)||((Session)session).owner!=owner)return null;return new CandidateController(owner,session,((Session)session).service,registry,source,this);}
 public boolean safe(Object owner,Object session){try{if(!(session instanceof Session))return false;Session s=(Session)session;return enabled()&&s.owner==owner&&s.allScreens==allScreens()&&(s.allScreens||dipo.active(s.dipoService))&&source.unchanged(s.service)&&mode.alive(s.modeService)&&mode.sameService(s.modeService)&&FailClosedModeState.diagnostic(mode,owner,!s.allScreens)==0;}catch(Throwable e){return false;}}
 boolean recoverySafeWorker(Object owner,Object session){try{if(!(session instanceof Session)||!enabled())return false;Session s=(Session)session;return s.owner==owner&&s.allScreens==allScreens()&&mode.alive(s.modeService)&&mode.sameService(s.modeService)&&FailClosedModeState.diagnostic(mode,owner,!s.allScreens)==0;}catch(Throwable e){return false;}}
 public boolean visible(View root){try{return root!=null&&root.getWindowToken()!=null&&root.isShown();}catch(Throwable e){return false;}}
 public boolean overlayAllowed(Object o,Object s){return safe(o,s);}
 public boolean recoveryAllowed(Object o,Object s){return safe(o,s);}
 public void committed(Object owner,Object session){if(session instanceof Session){Session s=(Session)session;if(!s.held(true).suppressionCommitted(owner,s,s))mod.log("WARMER_EXPERIMENT recovery_commit_failed=1");}}
 void recoverVia(final Object owner,final Object session,final StockRecovery.Safety gate){if(!(session instanceof Session))return;final Session s=(Session)session;final StockRecovery held=s.held(false);
  StockRecovery.Outcome result=held==null?StockRecovery.Outcome.NONE:held.unexpectedLoss(owner,s,s,gate,new StockRecovery.Invoker(){public void invoke(Object o)throws Throwable{stock.invoke(o);}});
  mod.log("WARMER_EXPERIMENT stock_recovery="+result.name());
 }
 public boolean panelOpens(Object owner){return true;}
 public void recoverOnce(final Object owner,final Object session){recoverVia(owner,session,new StockRecovery.Safety(){public boolean mayShowStockNow(Object o,Object ignored){return safe(o,session);}});}
}
