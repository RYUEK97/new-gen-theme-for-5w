/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

/** Runs on the JVM against android.jar stubs only where no Android call is made. */
public final class UiStyleTest {
    static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    /** One line as the reader of NavResume takes it. */
    static void hear(String line,long now){NavResume.line(line,2734,now);NavResume.map(line,2734,now);}
    public static void main(String[] a){
        check(UiStyle.CCNC_RADIUS==10f && UiStyle.PLEOS_RADIUS==24f,"panel radii");
        check(UiStyle.PLEOS_VOLUME_RADIUS==32f,"volume radius");
        check(UiStyle.CCNC_SMALL==10f && UiStyle.PLEOS_SMALL==14f,"small radii");
        check(!UiStyle.parse(null),"missing reply is ccNC, as on a first install");
        check(UiStyle.parseDrawer(null),"drawer of a first install is Pleos");
        check(AppSlotSheet.opens(120,70,0,372)&&!AppSlotSheet.opens(120,50,2,372),"a short flick past 60 opens");
        check(AppSlotSheet.opens(600,124,0,372)&&!AppSlotSheet.opens(600,123,0,372),"a slow pull stays up from a third on");
        check(!AppSlotSheet.opens(600,300,-1,372)&&AppSlotSheet.opens(600,60,1,372),"the last speed decides");
        check(AppSlotSheet.closes(120,70,0,372)&&AppSlotSheet.closes(600,130,0,372)&&!AppSlotSheet.closes(600,100,0,372)&&!AppSlotSheet.closes(600,200,1,372),"and the same down");
        check(AppSlotSheet.pages(0)==1 && AppSlotSheet.pages(10)==1 && AppSlotSheet.pages(11)==2 && AppSlotSheet.pages(20)==2 && AppSlotSheet.pages(21)==3,"page count");
        check(!UiStyle.parseNotice(null),"no reply: the volume window as before");
        check(UiStyle.parseMode(null)==UiStyle.MODE_AUTO,"missing mode is auto");
        check(UiStyle.applyMode(0x11,UiStyle.MODE_AUTO)==0x11,"auto keeps day");
        check(UiStyle.applyMode(0x11,UiStyle.MODE_BLACK)==0x21,"black forces night");
        check(UiStyle.applyMode(0x21,UiStyle.MODE_WHITE)==0x11,"white forces day");
        check(UiStyle.applyMode(0x23,UiStyle.MODE_WHITE)==0x13,"type bits kept");
        java.util.List<String> keys=java.util.Arrays.asList("a","b","c","d");
        check(AppSlotSheet.applyOrder(keys,null).toString().equals("[0, 1, 2, 3]"),"default order");
        check(AppSlotSheet.applyOrder(keys,"c\nx\na").toString().equals("[2, 0, 1, 3]"),"saved order, unknown dropped, new appended");
        java.util.List<Integer> order=AppSlotSheet.applyOrder(keys,null);AppSlotSheet.move(order,0,3);
        check(order.toString().equals("[1, 2, 3, 0]"),"move forward");
        AppSlotSheet.move(order,3,1);check(order.toString().equals("[1, 0, 2, 3]"),"move back");
        check(AppSlotSheet.serialize(order,keys).equals("b\na\nc\nd"),"serialize");
        check(UiStyle.pleosColor(0xff24282d,true)==0xff313236,"volume dark card");
        check(UiStyle.pleosColor(0xff45545f,false)==0xfff0f0f3,"volume white card");
        check(UiStyle.pleosColor(0xfff1f5f8,false)==0xff141414,"ink on white");
        check(UiStyle.pleosColor(0xff63d6f6,true)==0xff35a8ed,"accent");
        check(UiStyle.pleosColor(0xff123456,true)==0xff123456,"other colors kept");
        System.out.println("UiStyleTest ok");
        // NavResume: stale render mode after voice recognition
        String vr="12-16 17:10:17.370  2734  4294 I ExSL    : [4294][mBool SessionInteraction::upda: 1591] SystemApp Changed Navi to System. Keep Navi's Scene[Map_Normal]";
        String toVr="12-16 17:10:17.370  2734  4294 I ExSL    : [4294][mBool SessionInteraction::upda: 1553] top app updated: change app. screen(1), prev(3), cur(7)";
        String back="12-16 17:10:24.920  2734  4294 I ExSL    : [4294][mBool SessionInteraction::upda: 1553] top app updated: change app. screen(1), prev(0), cur(3)";
        long base=NavResume.time("12-16 17:10:00.000",System.currentTimeMillis());
        check(NavResume.decide(1,base),"mode 1 is the map");
        check(!NavResume.decide(4,base+17000),"VR mode hides");
        NavResume.line(vr,2734,base+17400);NavResume.line(toVr,2734,base+17400);
        check(!NavResume.decide(4,base+20000),"VR on top hides");
        NavResume.line(back,9999,base+25000);
        check(!NavResume.decide(4,base+25000),"other pid ignored");
        NavResume.line(back,2734,base+25000);
        check(NavResume.decide(4,base+25200),"stale mode after VR shows the bar");
        check(!NavResume.decide(6,base+30000),"a later mode change hides again");
        check(NavResume.decide(1,base+31000),"map again");
        check(!NavResume.decide(6,base+32000),"menu after map hides");
        NavResume.line(vr.replace("Map_Normal","Search_Main"),2734,base+33000);NavResume.line(toVr,2734,base+33000);NavResume.line(back,2734,base+34000);
        check(!NavResume.decide(6,base+35000),"not from the map: stays hidden");
        // The media button's picker: navigation is paused without an app change and says nothing on its return.
        String say="12-16 17:20:%s  2734  4294 I ExSL    : [4294][mVoid ";
        String still="CMapControl::setScrollMo: 14920] [MC] setScrollMode session(Front), activity(Mainview), _bScrollMode(0) END!",moved=still.replace("Mode(0) END","Mode(1) END");
        String over="CMapControl::isOverviewW: 55973] [MC] checkOverviewWhileStop session(Front) activity(Mainview), whileStop(1), isGuide(0), isOnRoute(0)";
        String scene="SessionInteraction::upda: 1337] top scene updated: screen(1), prevScene(Map_Normal), curScene(Route_Preview), foregroundStatus(0)";
        String refresh="SessionInteraction::upda: 1920] top app updated: refresh app. screen(1), cur(3)",away="SessionInteraction::upda: 1553] top app updated: change app. screen(1), prev(3), cur(26)";
        long t=NavResume.time("12-16 17:21:00.000",System.currentTimeMillis());
        check(NavResume.scene==null&&NavResume.scroll==null,"nothing heard yet");
        hear(String.format(say,"01.000")+still,t);hear(String.format(say,"01.100").replace(" 2734 "," 9999 ")+over,t);
        check(NavResume.scene==null&&Boolean.FALSE.equals(NavResume.scroll),"still, scene not known, other program not heard");
        hear(String.format(say,"02.000")+over,t);hear(String.format(say,"03.000")+refresh,t);
        check(Boolean.FALSE.equals(NavResume.scene)&&Boolean.FALSE.equals(NavResume.scroll),"the picker keeps map and still");
        hear(String.format(say,"04.000")+moved,t);check(Boolean.TRUE.equals(NavResume.scroll),"moved behind the picker");
        hear(String.format(say,"05.000")+still,t);hear(String.format(say,"06.000")+scene,t);hear(String.format(say,"07.000")+over,t);
        check(Boolean.TRUE.equals(NavResume.scene)&&Boolean.FALSE.equals(NavResume.scroll),"a route screen stays one");
        hear(String.format(say,"08.000")+scene.replace("(Route_Preview)","(Map_Normal)"),t);check(Boolean.FALSE.equals(NavResume.scene),"normal map again");
        // Another app, and back: navigation has a moment to say it anew, then what it said last counts.
        hear(String.format(say,"09.000")+away,t);check(!NavResume.settled(System.nanoTime()+NavResume.SAYS_ANEW_NS)&&NavResume.lastScene()==null&&NavResume.lastScroll()==null,"another app: not used");
        hear(String.format(say,"10.000")+away.replace("prev(3), cur(26)","prev(26), cur(3)"),t);
        check(!NavResume.settled(NavResume.topSince+NavResume.SAYS_ANEW_NS-1)&&NavResume.settled(NavResume.topSince+NavResume.SAYS_ANEW_NS)&&NavResume.lastScene()==null,"just back");
        NavResume.topSince-=NavResume.SAYS_ANEW_NS;
        check(Boolean.FALSE.equals(NavResume.lastScene())&&Boolean.FALSE.equals(NavResume.lastScroll()),"back and silent: as before");
        hear(String.format(say,"11.000")+moved,t);check(NavResume.lastScroll()==null&&Boolean.FALSE.equals(NavResume.lastScene()),"a map that is being moved waits for its word");

        java.util.List<String> blue=new java.util.ArrayList<>(java.util.Arrays.asList("kr.blackr.customsplit","kr.blackr.wirelessadb","com.paytondev.precondition"));
        for(Object[] app:AppSlotSheet.PleosIcon.APPS){
            boolean ours=blue.remove(app[0]);
            for(int i=2;i<4;i++){
                int c=(Integer)app[i];float hue=java.awt.Color.RGBtoHSB(c>>16&255,c>>8&255,c&255,null)[0]*360;
                check(hue<60||hue>=195,app[0]+" is neither green nor teal: "+Integer.toHexString(c));
                if(ours)check(hue<225,app[0]+" is blue: "+Integer.toHexString(c));
            }
        }
        check(blue.isEmpty(),"icons missing: "+blue);
    }
}
