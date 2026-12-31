/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;

/** Permission-restricted, one-shot commands; no replay or optimistic playback state. */
public final class CarPlayControlBridge {
 private static final String ACTION="kr.blackr.customsplit.CARPLAY_TOGGLE";
 private static final String PHONE="kr.blackr.customsplit.CARPLAY_PHONE";
 private static final int OPENED=1;
 private static final String DIPO="com.daudio.app.dipo";
 private static final String PERMISSION="android.permission.INJECT_EVENTS";
 private static boolean installed;
 private static long lastCommand;
 private CarPlayControlBridge(){}
 public static synchronized void install(final ModContext mod,LoadedApp app){
  if(installed||app==null||app.context==null||!DIPO.equals(app.packageName))return;
  try {
   CarPlayBuild build=CarPlayBuild.of(StockDipo.of(ModContext.md5("/system/app/HKMC_DiPO.odex")));
   if(build==null){mod.log("CarPlay control: unsupported DiPO build");return;}
   final CarPlayTransport transport=new CarPlayTransport(app.classLoader,build.playing);
   app.context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){
    if(!mod.enabled()||intent==null||!ACTION.equals(intent.getAction()))return;
    long now=SystemClock.elapsedRealtime(),sent=intent.getLongExtra("sent",-1);
    if(sent<0||sent>now||now-sent>1200||now-lastCommand<800)return;
    try{if(transport.toggle()){lastCommand=now;mod.log("CarPlay widget control requested");}}
    catch(Exception|LinkageError e){mod.log("CarPlay widget control unavailable");}
   }},new IntentFilter(ACTION),PERMISSION,new Handler(Looper.getMainLooper()));
   if(StockDipo.k7())app.context.registerReceiver(new BroadcastReceiver(){@Override public void onReceive(Context context,Intent intent){
    if(!mod.enabled()||intent==null||!PHONE.equals(intent.getAction())||!isOrderedBroadcast())return;
    try{
     if(!transport.active())return;
     // The stock's own phone key, handled by the DiPO app's own receiver: it opens CarPlay's phone.
     context.sendOrderedBroadcast(new Intent("com.hkmc.intent.action.PHONE_SHORTCUT").setPackage(DIPO).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY|Intent.FLAG_RECEIVER_FOREGROUND),null);
     setResultCode(OPENED);mod.log("CarPlay phone requested");
    }catch(Exception|LinkageError e){mod.log("CarPlay phone unavailable");}
   }},new IntentFilter(PHONE),PERMISSION,new Handler(Looper.getMainLooper()));
   installed=true;
  }catch(Exception|LinkageError e){mod.log("CarPlay widget control unavailable");}
 }
 /** The home page's phone card. Kia K7: its Bluetooth phone page closes itself during CarPlay, so CarPlay's phone opens then; otherwise bluetooth runs. */
 public static void phone(Context context,final Runnable bluetooth){
  if(!StockDipo.k7()){bluetooth.run();return;}
  try {
   context.sendOrderedBroadcast(new Intent(PHONE).setPackage(DIPO).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY|Intent.FLAG_RECEIVER_FOREGROUND),PERMISSION,new BroadcastReceiver(){@Override public void onReceive(Context c,Intent intent){
    if(getResultCode()!=OPENED)try{bluetooth.run();}catch(RuntimeException e){android.util.Log.w("CustomSplitMedia","phone page unavailable");}
   }},new Handler(Looper.getMainLooper()),0,null,null);
  }catch(RuntimeException e){bluetooth.run();}
 }
 public static void request(Context context){
  try {

   // The independently installed mute-pause mod may not be present.
   Intent manual=new Intent("kr.ioniq5.mutepause.MANUAL_MEDIA").setPackage(DIPO).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY);
   context.sendBroadcast(manual,PERMISSION);
   Intent intent=new Intent(ACTION).setPackage(DIPO).addFlags(Intent.FLAG_RECEIVER_REGISTERED_ONLY);
   intent.putExtra("sent",SystemClock.elapsedRealtime());context.sendBroadcast(intent,PERMISSION);
  }catch(RuntimeException e){android.util.Log.w("CustomSplitMedia","CarPlay control request unavailable");}
 }
}
