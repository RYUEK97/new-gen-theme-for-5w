/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;
import java.lang.reflect.Field;
/** Fail open to stock if the platform call state cannot be determined. */
public final class StockCallGuard {
 private final Class<?> owner;
 public StockCallGuard(Class<?> owner){this.owner=owner;}
 public boolean stockRequired(){
  try {
   if(owner==null)return true;
   Field instance=StockShape.self(owner), status=owner.getDeclaredField("mCallStatus");
   if(instance==null||status.getType()!=Integer.TYPE)return true;
   status.setAccessible(true);Object home=instance.get(null);if(home==null||!owner.isInstance(home))return true;
   return status.getInt(home)!=0;
  }catch(Exception e){return true;}catch(LinkageError e){return true;}
 }
}
