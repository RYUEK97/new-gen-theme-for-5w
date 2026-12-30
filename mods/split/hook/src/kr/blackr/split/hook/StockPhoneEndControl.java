/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;
import java.lang.reflect.Field;
/** Uses the stock split phone listener; only command 0 (end call) is allowed. */
public final class StockPhoneEndControl {
 private final Class<?> owner;public StockPhoneEndControl(Class<?> owner){this.owner=owner;}
 private Object activeTarget()throws Exception{
  if(owner==null)return null;Field singleton=StockShape.self(owner),status=owner.getDeclaredField("mCallStatus");if(singleton==null||status.getType()!=Integer.TYPE)return null;status.setAccessible(true);Object target=singleton.get(null);if(target==null||!owner.isInstance(target)||status.getInt(target)!=2)return null;
  Field listener=listener();return listener==null||listener.get(target)==null?null:target;
 }
 private Field listener(){
  Field listener=null;for(Class<?> c=owner;c!=null;c=c.getSuperclass())for(Field f:c.getDeclaredFields())if("com.hkmc.splitaidl.ISplitBtPhoneListener".equals(f.getType().getName())){if(listener!=null)return null;listener=f;}if(listener!=null)listener.setAccessible(true);return listener;
 }
 public boolean canEnd(){try{return activeTarget()!=null;}catch(Exception e){return false;}catch(LinkageError e){return false;}}

 public boolean endActiveCall(){try{Object target=activeTarget();if(target==null)return false;
  // "ah" only where the whole row of command methods is the known one: its neighbours send the number to other apps.
  Class<?> base=StockShape.get("commands",owner.getClassLoader());
  if(base!=null&&base==owner.getSuperclass())owner.getMethod("ah",Integer.TYPE).invoke(target,0);
  else{Field to=listener();to.getType().getMethod("onDoCommand",Integer.TYPE).invoke(to.get(target),0);}
  return true;}catch(Exception e){return false;}catch(LinkageError e){return false;}}
}
