/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerhook;
import java.lang.reflect.Method;
import java.util.Arrays;
import kr.ioniq5.warmerui.StockNames;
/** NOT WIRED TO UI. Candidate rear cache and setter mapping from exact OEM.
 * A stable Binder cache is not a fresh hardware status or an actuator ACK. */
final class RearSeatCandidate {
 private static final String[] REMOTE={"getRearSeatHeat_LeftOption","getRearSeatHeat_RightOption","getRearSeatHeat_LeftState","getRearSeatHeat_RightState"};
 private final Object owner,service;private final AndroidCacheSource source;
 RearSeatCandidate(Object o,Object s,AndroidCacheSource c){owner=o;service=s;source=c;}
 private static int[] values(Object o,Class<?> c,String[] names)throws Exception{int[] v=new int[names.length];for(int i=0;i<names.length;i++){Method m=Methods.of(c,names[i]);if(m.getReturnType()!=Integer.TYPE)throw new IllegalStateException();v[i]=((Integer)m.invoke(o)).intValue();}return v;}
 int[] stableCache(){try{if(!(service instanceof AndroidCacheSource.Token)||!source.unchanged(service))return null;AndroidCacheSource.Token t=(AndroidCacheSource.Token)service;
  int[] local=values(owner,owner.getClass(),StockNames.now().rear()),remote=values(t.remote,t.type,REMOTE);
  return source.unchanged(service)&&Arrays.equals(local,remote)?local:null;
 }catch(Throwable ignored){return null;}}
 /** The caller has read stableCache() a moment ago and knows the step to be one of this seat's. */
 boolean send(boolean left,int target){try{if(!(service instanceof AndroidCacheSource.Token)||!source.unchanged(service))return false;
  AndroidCacheSource.Token t=(AndroidCacheSource.Token)service;Method m=Methods.of(t.type,left?"setRearSeatHeatLeftStep":"setRearSeatHeatRightStep",Integer.TYPE);if(m.getReturnType()!=Void.TYPE)return false;m.invoke(t.remote,target);return source.unchanged(service);
 }catch(Throwable ignored){return false;}}
}
