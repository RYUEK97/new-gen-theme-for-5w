/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import android.app.Activity;
import android.content.Intent;
import android.os.Handler;
import android.os.SystemClock;
import java.util.Calendar;

/** Drives the bar's RouteFeed with the navigation's own broadcasts (route-android/ stands in for Android). */
public final class RouteFeedTest {
    static final Activity nav=new Activity();
    static final RouteBarView bar=new RouteBarView();
    static int clock(){Calendar c=Calendar.getInstance();return c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);}
    /** As ExSLUtility::convertTimeStringForSpeech writes it, with nothing for zero minutes. */
    static String spoken(int time){time%=1440;int h=time/60;return (h<12?"오전 ":"오후 ")+(h%12==0?12:h%12)+" 시"+(time%60==0?"":" "+time%60+" 분");}
    static void answer(boolean has,String place,String time){answer(has,place,"12.0km",time);}
    static void answer(boolean has,String place,String distance,String time){
        nav.deliver(new Intent("com.hkmc.intent.action.Response_Info_Destination").putExtra("has_dest",has?1:0).putExtra("poi",place).putExtra("address","").putExtra("remain_dist",has?distance:"").putExtra("arrival_time",time));
    }
    static void position(int meters,int minutes){
        String g="com.hkmc.telematics.gis.extra.";
        nav.deliver(new Intent("com.hkmc.telematics.gis.action.NAVI_GPS_CHANGED").putExtra(g+"DestDistanceType",2).putExtra(g+"DestDistance",meters).putExtra(g+"DestRemainTimeType",1).putExtra(g+"DestRemainTime",minutes));
    }
    static void wait(int ms){Handler.runUntil(SystemClock.now+ms);}
    /** The bar changes its page every 10 s of guidance; go on to the wanted one, saying nothing meanwhile. */
    static void page(boolean second){for(int i=0;i<11&&bar.second!=second;i++)wait(1000);if(bar.second!=second)throw new AssertionError("page");}
    static int wrong;
    static void check(String what,String got,String... want){
        for(String w:want)if(got.equals(w)){System.out.println("  ok   "+what+": "+got);return;}
        wrong++;System.out.println("  FAIL "+what+": "+got+", expected "+String.join(" or ",want));
    }
    /** The clock may turn over while the test runs. */
    static String[] in(String before,int minutes){int c=clock();return new String[]{before+RouteClock.format(spoken(c+minutes)),before+RouteClock.format(spoken(c+minutes+1)),before+RouteClock.format(spoken(c+minutes+1439))};}
    static String distance(){return bar.shown.split("　")[0];}
    static void guidance(boolean on){GuidanceProxy.set(on);wait(1000);}

    public static void main(String[] args){
        RouteFeed feed=new RouteFeed(nav,bar,new AppSlot());
        guidance(true);feed.start();
        answer(true,"집","오후 3 시 5 분");position(12000,25);
        check("answer",bar.shown,"12.0 km　3:05 PM");
        answer(true,"집","오후 3 시");
        check("full hour",bar.shown,"12.0 km　3:00 PM");
        if(!nav.asked.contains("com.hkmc.intent.action.Request_Info_Destination"))throw new AssertionError("never asked");

        // The answer stays away, the position keeps coming.
        answer(true,"집",spoken(clock()+70));
        for(int i=0;i<6;i++){wait(1000);position(12000-i*20,67);}
        check("answer late, minutes known",bar.shown,in("11.9 km　",67));check("place",bar.place,"집");

        // Nothing comes at all.
        guidance(false);guidance(true);answer(true,"집",spoken(clock()+70));position(12000,70);
        wait(7000);check("nothing for 7 s",bar.shown,in("12.0 km　",70));check("place",bar.place,"집");
        page(true);check("nothing for 9 s, other page",bar.shown,"—　1시간 10분","—　1시간 9분");
        page(false);check("nothing for 20 s",bar.shown,in("12.0 km　",70));
        wait(45000);page(false);check("nothing for more than a minute",bar.shown,"—　—");check("place",bar.place,"");

        // Nothing of an earlier drive.
        guidance(false);guidance(true);answer(true,"집",spoken(clock()+70));position(12000,70);
        answer(false,"","");check("the route is gone",bar.shown,"12.0 km　—");check("place",bar.place,"");
        answer(true,"집",spoken(clock()+70));position(12000,70);
        guidance(false);check("guidance over",bar.shown,"");
        guidance(true);check("new guidance, no answer yet",bar.shown,"—　—");
        answer(true,"집",spoken(clock()+70));position(12000,70);wait(500);position(40000,95);wait(6000);
        check("silent after a reroute",bar.shown,in("40.0 km　",95));check("place",bar.place,"집");
        answer(true,"회사",spoken(clock()+95));position(40000,95);check("another place",bar.shown,in("40.0 km　",95));check("place",bar.place,"회사");

        // The position broadcast stops, the answers go on: 20 m less every second, and the bar goes with them.
        guidance(false);guidance(true);answer(true,"집","12.0 km",spoken(clock()+30));position(12000,30);
        String frozen="";int seen=0;
        for(int i=1;i<=75;i++){
            wait(1000);String now=String.format(java.util.Locale.US,"%.1f km",(12000-20*i)/1000.0);
            answer(true,"집",now,spoken(clock()+30));
            if(i<4||bar.second)continue;
            seen++;if(!distance().equals(now)&&frozen.isEmpty())frozen=i+" s: "+distance()+" instead of "+now;
        }
        check("position stops, answers go on",seen<30?"looked "+seen+" times":frozen,"");
        position(10480,29);page(false);position(10470,29);answer(true,"집","10.5 km",spoken(clock()+29));
        check("the position is back",distance(),"10.5 km");
        // Near the end and on a long way the answer is the coarser one: no jumping between the two while both come.
        position(812,2);wait(400);answer(true,"집","800 m",spoken(clock()+2));check("both come, near",distance(),"812 m");
        guidance(false);guidance(true);
        answer(true,"집","397 km",spoken(clock()+260));position(397200,260);wait(400);answer(true,"집","397 km",spoken(clock()+260));
        check("both come, far",distance(),"397.2 km");
        wait(6000);check("both silent, the answer rounds the position",distance(),"397.2 km");
        // Both silent, and the last answer already tells the new way (or the last position does, above).
        guidance(false);guidance(true);answer(true,"집","3.0 km",spoken(clock()+6));position(3000,6);wait(400);answer(true,"집","3.7 km",spoken(clock()+8));
        wait(6000);check("both silent, the answer was last",bar.shown,in("3.7 km　",8));
        feed.stop();
        if(wrong>0)throw new AssertionError(wrong+" wrong");
        System.out.println("RouteFeedTest ok");
    }
}
