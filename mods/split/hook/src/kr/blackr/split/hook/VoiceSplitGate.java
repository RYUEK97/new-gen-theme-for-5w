/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.IntentFilter;
import hmgapi.hook.Bridge;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Method;







final class VoiceSplitGate {
    static final String START="com.mobis.intent.action.VR_START",BEGIN="com.mobis.intent.action.VR_ACTIVITY_BEGIN",
            FINISH="com.mobis.intent.action.VR_FINISH",CMD="com.mobis.intent.action.VR_CMD",NEXT_GEN="isNextGenVUI";
    /** Original receiver -> its gate, so the stock unregisterReceiver(original) still finds it. */
    private static final java.util.Map<BroadcastReceiver,Gate> gates=java.util.Collections.synchronizedMap(new java.util.WeakHashMap<BroadcastReceiver,Gate>());
    private static boolean installed;
    private static Gate gate;
    /** Says whether the split may fold now, or keep its card; asked at VR_START on the UI thread. */
    interface Check{boolean mayFold();boolean mayHold();}
    private static volatile Check check;
    static void setCheck(Check c){check=c;}

    private VoiceSplitGate(){}

    static void install(final ModContext mod){
        if(installed)return;
        try{
            MethodHook hook=new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null||p.args.length<2||!(p.args[0] instanceof BroadcastReceiver)||!(p.args[1] instanceof IntentFilter))return;
                        IntentFilter f=(IntentFilter)p.args[1];
                        // Only SplitScreenHome's own VR receiver (START+FINISH+CMD). Other stock views also listen
                        // for VR_START (connectivity regulation) and unregister later; 1.0.12 wrapped those too

                        if(!f.hasAction(START)||!f.hasAction(CMD)||p.args[0] instanceof Gate)return;
                        BroadcastReceiver original=(BroadcastReceiver)p.args[0];
                        Gate g=gates.get(original);
                        if(g==null){g=new Gate(original);gates.put(original,g);}
                        p.args[0]=g;gate=g;
                    }catch(RuntimeException | LinkageError ignored){}
                }
            };
            Method two=ContextWrapper.class.getDeclaredMethod("registerReceiver",BroadcastReceiver.class,IntentFilter.class);
            Bridge.hookMethod(two,hook);
            try{
                Method four=ContextWrapper.class.getDeclaredMethod("registerReceiver",BroadcastReceiver.class,IntentFilter.class,String.class,android.os.Handler.class);
                Bridge.hookMethod(four,hook);
            }catch(NoSuchMethodException ignored){}
            Method unregister=ContextWrapper.class.getDeclaredMethod("unregisterReceiver",BroadcastReceiver.class);
            Bridge.hookMethod(unregister,new MethodHook(){
                @Override protected void beforeHookedMethod(Param p){
                    try{
                        if(p.args==null||p.args.length!=1||!(p.args[0] instanceof BroadcastReceiver)||p.args[0] instanceof Gate)return;
                        Gate g=gates.remove(p.args[0]);
                        if(g!=null){p.args[0]=g;if(gate==g)gate=null;}
                    }catch(RuntimeException | LinkageError ignored){}
                }
            });
            installed=true;
        }catch(Exception | LinkageError failure){
            try{mod.log("voice split gate unavailable: "+failure);}catch(RuntimeException | LinkageError ignored){}
        }
    }
    /** A stock voice screen is up (not the pill): the stock split makes room as before. True when something had been kept back. */
    static boolean release(){Gate g=gate;return g!=null && g.release();}
    static boolean holding(){Gate g=gate;return g!=null && g.hold.holding();}
    /** What is in front, asked at the time at. True when the messages went to the stock split now. */
    static boolean look(long at,boolean voice,boolean pill){Gate g=gate;return g!=null && g.look(at,voice,pill);}

    static final class Gate extends BroadcastReceiver{
        private static final int KEEP=16;
        final BroadcastReceiver original;
        final VoiceHold hold=new VoiceHold();
        /** Kept back, oldest first. */
        private final java.util.ArrayList<Intent> kept=new java.util.ArrayList<Intent>();
        private Context keptContext;
        private final VoiceFold fold=new VoiceFold();
        private final android.os.Handler ui=new android.os.Handler(android.os.Looper.getMainLooper());
        private Context foldContext;
        /** No voice screen came after the early fold: the stock split gets the end of voice, and opens again. */
        private final Runnable undo=new Runnable(){public void run(){
            if(!fold.overdue())return;
            android.util.Log.i("CustomSplitVoice","no voice screen: split given back");
            hold.finish();pass(foldContext,new Intent(FINISH));
        }};
        Gate(BroadcastReceiver original){this.original=original;}
        @Override public void onReceive(Context context,Intent intent){
            String action=intent==null?null:intent.getAction();
            if(START.equals(action)){
                kept.clear();
                if(hold.start(android.os.SystemClock.elapsedRealtime(),mayHold())){
                    keptContext=context;kept.add(intent);
                    android.util.Log.i("CustomSplitVoice","voice away from the map: the split keeps its card");return;
                }
            }
            if(BEGIN.equals(action)){
                boolean next=intent.getBooleanExtra(NEXT_GEN,false);
                ui.removeCallbacks(undo);fold.begin(next);
                if(hold.begin(next)){kept.add(intent);return;}
                handOver();
            }
            if(CMD.equals(action) && hold.holding()){if(kept.size()>=KEEP)kept.remove(kept.size()-1);kept.add(intent);return;}
            if(FINISH.equals(action)){
                ui.removeCallbacks(undo);fold.finish();kept.clear();
                if(hold.finish())return;
            }
            pass(context,intent);
            if(START.equals(action))foldEarly(context,intent);
        }
        private boolean mayHold(){
            try{Check c=check;return c!=null && c.mayHold();}catch(RuntimeException | LinkageError unknown){return false;}
        }
        /** The stock message that folds the split, 0.8 s before the voice app sends it. The real one still follows. */
        private void foldEarly(Context context,Intent start){
            try{
                Check c=check;
                if(!fold.start(start.getBooleanExtra(NEXT_GEN,false),c!=null&&c.mayFold()))return;
                foldContext=context;ui.removeCallbacks(undo);ui.postDelayed(undo,VoiceFold.WAIT_MS);
                pass(context,new Intent(BEGIN).putExtra(NEXT_GEN,true).putExtra("isVrFromNavi",start.getBooleanExtra("isVrFromNavi",false)));
                android.util.Log.i("CustomSplitVoice","split folded before the voice screen");
            }catch(RuntimeException failure){android.util.Log.w("CustomSplitVoice","early fold failed: "+failure);}
        }
        boolean release(){
            if(!hold.give())return false;
            android.util.Log.i("CustomSplitVoice","stock voice screen: the split makes room");
            handOver();return true;
        }
        boolean look(long at,boolean voice,boolean pill){
            VoiceHold.Look now=hold.look(at,voice,pill);
            if(now==VoiceHold.Look.DROP){kept.clear();android.util.Log.i("CustomSplitVoice","voice is gone: nothing handed over");}
            if(now!=VoiceHold.Look.GIVE)return false;
            android.util.Log.i("CustomSplitVoice","voice without the pill: the split makes room");
            handOver();return true;
        }
        /** As the stock split would have heard it, only later. */
        private void handOver(){
            java.util.ArrayList<Intent> all=new java.util.ArrayList<Intent>(kept);kept.clear();
            for(Intent i:all)pass(keptContext,i);
        }
        private void pass(Context c,Intent i){
            try{original.onReceive(c,i);}catch(RuntimeException ignored){}
        }
    }
}
