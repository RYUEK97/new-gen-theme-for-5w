/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class RouteClock {
    /** The navigation speaks its times: at a full hour it leaves the minutes out ("오후 3 시"). */
    private static final Pattern TIME=Pattern.compile("(?:(AM|PM|오전|오후)\\s*)?(\\d{1,2})\\s*(?:(?::|시)\\s*(\\d{1,2})분?|시)\\s*(AM|PM|오전|오후)?",Pattern.CASE_INSENSITIVE);
    /** Minute of the day, -1 when the text is no time. */
    static int parse(String raw){
        String value=raw==null?"":raw.replaceAll("\\s+","");
        if(value.matches("[0-9]{4}"))value=value.substring(0,2)+":"+value.substring(2);
        Matcher m=TIME.matcher(value);
        if(m.matches()){
            int hour=Integer.parseInt(m.group(2)),minute=m.group(3)==null?0:Integer.parseInt(m.group(3));
            String period=m.group(1)!=null?m.group(1):m.group(4);
            if(minute<60 && hour<24 && (period==null || hour>=1 && hour<=12)){
                if(period!=null)hour=hour%12+(period.equalsIgnoreCase("PM")||period.equals("오후")?12:0);
                return hour*60+minute;
            }
        }
        return -1;
    }
    static String format(String raw){return format(parse(raw));}
    static String format(int time){
        if(time<0)return "";
        int h=time/60,m=time%60;
        return String.format(Locale.US,"%d:%02d %s",h%12==0?12:h%12,m,h<12?"AM":"PM");
    }
}
