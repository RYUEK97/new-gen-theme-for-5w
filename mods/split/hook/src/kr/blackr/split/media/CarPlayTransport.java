/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Reflection adapter for the known 5W DiPO builds; execute only in its own process. */
final class CarPlayTransport {
 private final Method service,active,powerOff,mode,owners,currentMode,pendingIvr,telematics,siriFocus,phone,callStatus,speech,pause,play;
 private final Field playing;
 /** Kia K7 only, else null: CarPlay's session, its key call and the key "play/pause". */
 private Field session;
 private Method key;
 private Object playOrPause;
 CarPlayTransport(ClassLoader loader,String playingField) throws Exception {
  Class<?> d=Class.forName("com.daudio.app.dipo.service.DipoService",false,loader);
  service=method(d,"bC");active=method(d,"er");powerOff=method(d,"isPowerOff");
  mode=method(d,"fL");owners=method(d,"fM");
  currentMode=mode.getReturnType().getMethod("getCurrentMode");
  pendingIvr=method(d,"fX");telematics=method(d,"cN");siriFocus=method(d,"ch");
  callStatus=method(owners.getReturnType(),"getCallStatus");phone=method(owners.getReturnType(),"getPhoneCall");speech=method(owners.getReturnType(),"getSpeech");
  pause=method(d,"pause");play=method(d,"k",boolean.class);playing=d.getDeclaredField(playingField);playing.setAccessible(true);
  if(playing.getType()!=boolean.class)throw new NoSuchFieldException(playingField);
  if(StockDipo.k7())toggleKey(d,loader);
 }
 private static Method method(Class<?> owner,String name,Class<?>... args)throws Exception {Method m=owner.getDeclaredMethod(name,args);m.setAccessible(true);return m;}
 // Kia K7, 2026-12-31: the iPhone left the "Pause" of pause() unanswered (four presses in the log, wireless CarPlay): the toggle key instead.
 private void toggleKey(Class<?> d,ClassLoader loader){
  try {
   Class<?> consumer=Class.forName("com.daudio.app.dipo.telechips.CarPlayConsumer",false,loader);
   Field f=d.getDeclaredField("fH");f.setAccessible(true);
   Method m=method(f.getType(),"a",consumer,boolean.class);
   Object value=consumer.getField("PlayOrPause").get(null);
   if(value!=null){key=m;playOrPause=value;session=f;}
  }catch(Exception|LinkageError e){session=null;}
 }
 /** CarPlay is the active projection now. */
 boolean active() throws Exception {Object s=service.invoke(null);return s!=null && (Boolean)active.invoke(s);}
 boolean toggle() throws Exception {
  Object s=service.invoke(null);if(s==null || !(Boolean)active.invoke(s) || (Boolean)powerOff.invoke(s)
   || (Boolean)pendingIvr.invoke(s) || (Boolean)telematics.invoke(s) || (Boolean)siriFocus.invoke(s))return false;
  Object m=mode.invoke(s),owner=owners.invoke(s);
  if(m==null||owner==null||((Integer)currentMode.invoke(m))!=115||((Integer)callStatus.invoke(owner))!=0
   ||((Integer)phone.invoke(owner))==1||((Integer)speech.invoke(owner))==1)return false;
  if(session!=null){
   Object link=session.get(s);if(link==null)return false;
   // Down and up with the stock's own 10 ms between them (its steering wheel keys).
   key.invoke(link,playOrPause,true);
   try{Thread.sleep(10);}catch(InterruptedException e){Thread.currentThread().interrupt();}
   key.invoke(link,playOrPause,false);
   return true;
  }
  if(playing.getBoolean(s))pause.invoke(s);else play.invoke(s,true);
  return true;
 }
}
