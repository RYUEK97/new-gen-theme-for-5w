/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

import java.util.Calendar;
import java.util.TimeZone;

/**
 * The words of the greeting after the stock consent screen, those of the ccNC: by the hour of the day, with the name of the
 * chosen driver. A guest has no name. An hour outside 0..23 means that the car does not know the time yet.
 */
public final class StartWords {
    private StartWords(){}
    public static final int UNKNOWN=-1;
    /** 6-11, 12-17, 18-20, everything else. */
    static int part(int hour){return hour>=6&&hour<=11?0:hour>=12&&hour<=17?1:hour>=18&&hour<=20?2:3;}
    /**
     * The hour on a clock in that zone, whatever the process takes for its own. set: the stock says that the real time has come;
     * only without that nothing is known.
     */
    public static int hour(long now,boolean set,TimeZone zone){
        Calendar c=Calendar.getInstance(zone);c.setTimeInMillis(now);int year=c.get(Calendar.YEAR);
        return !set||year<2020||year>2037?UNKNOWN:c.get(Calendar.HOUR_OF_DAY);
    }
    private static final TimeZone KOREA=TimeZone.getTimeZone("GMT+09:00");
    /**
     * The zone the car has stored: "Mobis/UTC+09:00", which Java need not know, or "Asia/Seoul". For a name that is not known
     * Android makes GMT without a word, and no Korean car is there: +9 then.
     */
    public static TimeZone zone(String id){
        if(id==null)return KOREA;
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:UTC|GMT)([+-]\\d{2}:\\d{2})$").matcher(id);
        TimeZone z=TimeZone.getTimeZone(m.find()?"GMT"+m.group(1):id);return z.getRawOffset()==0?KOREA:z;
    }
    private static final String[] KOREAN={"좋은 아침입니다","좋은 오후입니다","좋은 저녁입니다","안녕하세요"},ENGLISH={"Good morning","Good afternoon","Good evening","Hello"};
    /** name: null or empty for a guest. */
    public static String first(int hour,String name,boolean korean){
        String hello=(korean?KOREAN:ENGLISH)[part(hour)],who=name==null?"":name.trim();
        return who.isEmpty()?hello+".":hello+", "+who+(korean?"님":"");
    }
    public static String second(boolean korean){return korean?"안전 운전하십시오.":"Please drive safely.";}
}
