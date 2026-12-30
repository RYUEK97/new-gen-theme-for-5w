/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.TimeZone;

/**
 * The second line of the greeting, by what the car knows by itself. Words, limits and order of the weather are those of the
 * ccNC's own weather program, the other sentences those of its other programs (LID = its number of the text). There every
 * program sends a card, a card that comes goes to the end of the list, and the last one gives the line; the parking camera's
 * is always put last. Here the camera is asked anew at every start, so its card is always among the last three that count; the
 * others go by the time their news came. One thing is different on purpose: what is dangerous on the road comes before
 * everything. The rest of the weather has the line only when there is no other card. Nothing known: the line as ever.
 */
public final class GreetingLine {
    private GreetingLine(){}
    public static final String NOTHING="안전 운전하십시오.";                       // LID1111201
    static final long HOUR=3600000L,NOW_FRESH=2*HOUR,DAYS_FRESH=14*HOUR,UPDATE_FRESH=86399000L;
    public static final int WON=1,DRAWN=2,LOST=3,NONE=Integer.MIN_VALUE;

    /** What was kept, one text per kind, and what the car says now. A text that is not ours says nothing. */
    public static final class Known{
        /** "given;temperature;hours ahead,icon,air;...;yyyymmdd,icon,highest,lowest;..." with empty places for what is not known. */
        public String weather;
        /** "given;minute of the day,..." of today's events, -1 for one without a time. */
        public String calendar;
        /** "came;start of the game;result;team" */
        public String sports;
        /** "came;name" of a World Cup, Olympic or golf event with a result. */
        public String event;
        /** When a new firmware of the head unit was first seen; 0: just now; -1: none. */
        public long update=-1;
        /** When the newest unread notice of the maker was written; 0: not known; -1: none. */
        public volatile long notice=-1;
        /** TO_OFFICE or TO_HOME by where the car stands; 0: neither, or not known. */
        public volatile int road;
        /** What the built-in camera counted while the car was parked. */
        public volatile int parked;
        /** What the car's own thermometer says now, in Celsius. */
        public volatile double outside=Double.NaN;
    }
    /** The card that came last. Those that came at the same time, or without a time: the later one in the order they are asked. */
    private static final class Last{
        final long now;long came=-1;String line;Last(long now){this.now=now;}
        void card(long at,String said){if(at>now)at=0;if(said!=null&&at>=came){came=at;line=said;}}
    }

    /** now: 0 while the car does not know the time. dice: thrown once for a greeting, so that asking again gives the same sentence. */
    public static String of(Known k,long now,TimeZone zone,int dice){
        if(k==null||zone==null)return NOTHING;
        String[] weather={null,null};
        try{weather=weather(k.weather,k.outside,now,zone);}catch(RuntimeException unreadable){}
        if(weather[0]!=null)return weather[0];
        if(k.parked>=1&&k.parked<=200||k.parked==252)return "주차 중 충격을 감지했습니다. 빌트인 캠을 확인해 보세요.";      // LID1113888; 252 is more than 200
        Last last=new Last(now);
        commute(last,k.road,zone,dice);
        if(k.notice>=0)last.card(k.notice,"새로운 공지사항이 있습니다. 확인해 보세요.");                                 // LID1113683
        if(k.update==0||k.update>0&&fresh(k.update,now,UPDATE_FRESH))
            last.card(k.update==0?now:k.update,pick(dice,"업데이트 소식이 있습니다. 한번 확인해 보세요.","다양한 기능들이 업데이트되었습니다. 확인해 보시겠어요?","많은 기능들이 업데이트되었어요."));   // LID1113680 to 1113682
        try{last.card(came(k.calendar),calendar(k.calendar,now,zone,dice));}catch(RuntimeException unreadable){}
        long game=0;
        try{last.card(game=came(k.sports),sports(k.sports,dice));}catch(RuntimeException unreadable){}
        // The ccNC sends the team's card and then at once the event's.
        try{last.card(Math.max(game,came(k.event)),event(k.event,dice));}catch(RuntimeException unreadable){}
        return last.line!=null?last.line:weather[1]!=null?weather[1]:NOTHING;
    }
    /** floor(random*10 % 3), as the welcome screen draws: 40, 30 and 30 of a hundred. */
    private static String pick(int dice,String... of){return of[(dice&0x7fffffff)%10%3];}
    /** The ccNC takes the second of the clock. Ours starts at the same moment every time the car does, so the dice give one. */
    private static String second(int dice,String... of){return of[(dice&0x7fffffff)%60%of.length];}
    private static long came(String kept){return kept==null?0:Long.parseLong(kept.substring(0,kept.indexOf(';')));}
    private static int number(String[] a,int i){return i<a.length&&!a[i].isEmpty()?Integer.parseInt(a[i]):NONE;}
    /** Not a number: not known; every comparison with that is false. */
    private static double exact(String[] a,int i){return i<a.length&&!a[i].isEmpty()?Double.parseDouble(a[i]):Double.NaN;}
    /** Given so long ago at the most; not in the future either: then one of the two clocks was wrong. */
    private static boolean fresh(long given,long now,long limit){return given>0&&now>=given&&now-given<=limit;}
    public static int day(long at,TimeZone zone){Calendar c=Calendar.getInstance(zone);c.setTimeInMillis(at);return c.get(Calendar.YEAR)*10000+(c.get(Calendar.MONTH)+1)*100+c.get(Calendar.DAY_OF_MONTH);}

    // ---- the weather: weatherhmi, generateWelcomeGreetingTTSPriority ----

    private static final String[] SKY={"맑고","구름이 조금 있고","구름이 많고","흐리고","흐린 후에 맑아지고","맑은 후에 흐려지고"};
    /** What is dangerous on the road, and else what there is to say of the weather; null for none. */
    private static String[] weather(String kept,double outside,long now,TimeZone zone){
        if(kept==null)return new String[2];
        String[] parts=kept.split(";");long given=Long.parseLong(parts[0]);
        double warm=fresh(given,now,NOW_FRESH)?exact(parts,1):Double.NaN,high=Double.NaN,low=Double.NaN;if(Double.isNaN(warm))warm=outside;
        // Now, in three and in six hours, as the ccNC asks: what has not passed yet and still belongs to today.
        List<Integer> icons=new ArrayList<Integer>(),air=new ArrayList<Integer>();int today=NONE;
        for(int i=2;i<parts.length;i++){
            String[] a=parts[i].split(",",-1);int first=number(a,0);
            if(first<=6){
                long at=given+first*HOUR;
                if(now>=given&&now<at+3*HOUR&&day(Math.max(at,now),zone)==day(now,zone)){if(number(a,1)!=NONE)icons.add(number(a,1));if(number(a,2)!=NONE)air.add(number(a,2));}
            }else if(first==day(now,zone)&&fresh(given,now,DAYS_FRESH)){today=number(a,1);high=exact(a,2);low=exact(a,3);}
        }
        // Heard on the drive before: of the hours nothing is left, but what was said of the whole day.
        if(icons.isEmpty()&&today!=NONE)icons.add(today);
        boolean snow=false,rain=false;for(int i:icons){snow|=i>=18&&i<=38;rain|=i>=7&&i<=17;}
        String danger=icons.contains(39)?"천둥 번개":icons.contains(40)?"안개":snow?"눈":rain?"비":null;               // LID1112271 to 1112274; snow also for what is rain or snow
        if(danger!=null)return new String[]{"오늘은 "+danger+" 예보가 있습니다. 안전운전 하세요.",null};
        // The ccNC speaks of the weather from five in the morning to six in the evening only; a warning is worth it at any hour.
        Calendar c=Calendar.getInstance(zone);c.setTimeInMillis(now);int hour=c.get(Calendar.HOUR_OF_DAY);if(hour<5||hour>=18)return new String[2];
        int icon=icons.isEmpty()?0:icons.get(0);String sky=icon>=1&&icon<=6?"오늘 날씨는 "+SKY[icon-1]:null;
        return new String[]{null,sky!=null&&air.contains(4)?sky+", 대기질은 매우 나쁩니다."                             // LID1112748 and following
                :sky!=null&&air.contains(3)?sky+", 대기질은 나쁩니다."                                                // LID1112276 and following
                :high>=33?"오늘 최고 기온은 "+degrees(high)+"입니다. 더위에 유의하세요."                                  // LID1112291
                :low<=-12?"오늘 최저 기온은 "+degrees(low)+"입니다. 추위에 유의하세요."                                   // LID1112292
                :Math.abs(warm-low)>=10?"오늘은 일교차가 큽니다. 최저 기온은 "+degrees(low)+", 현재 기온은 "+degrees(warm)+"예요."   // LID1112293
                :sky!=null&&air.contains(1)?sky+", 대기질이 좋은 날이에요"+(icon==1?"":".")                             // LID1112294 has no full stop, the others have
                :sky!=null&&high==high?sky+", 최고 기온은 "+degrees(high)+"예요.":null};                              // LID1112309 and following
    }
    /** As the ccNC rounds and says it: "영하 12도". */
    static String degrees(double t){long r=Math.round(Math.abs(t));return (t<0&&r>0?"영하 ":"")+r+"도";}

    // ---- the others: userprofilehmi, sportshmi ----
    /** An event of today that has not begun yet, however far off; one without a time began at midnight. */
    private static String calendar(String kept,long now,TimeZone zone,int dice){
        if(kept==null)return null;
        String[] parts=kept.split(";");long given=Long.parseLong(parts[0]);
        if(!fresh(given,now,24*HOUR)||day(given,zone)!=day(now,zone)||parts.length<2)return null;
        Calendar c=Calendar.getInstance(zone);c.setTimeInMillis(now);int minute=c.get(Calendar.HOUR_OF_DAY)*60+c.get(Calendar.MINUTE);
        for(String s:parts[1].split(","))if(Integer.parseInt(s)>minute)
            return pick(dice,"오늘 예정된 일정 잊지 않으셨죠?","오늘 예정된 일정이 있습니다. 한번 확인해 보세요.","곧 예정된 일정이 다가오네요.");   // LID1113665 to 1113667
        return null;
    }
    /** The ccNC does not ask how old a game is: what the maker's server still lists counts. */
    private static String sports(String kept,int dice){
        if(kept==null)return null;
        String[] a=kept.split(";",4);if(a.length<4||a[3].trim().isEmpty())return null;
        String team=a[3].trim();
        switch(Integer.parseInt(a[2])){
            case WON:return second(dice,team+" 팀의 기분 좋은 승리 소식이 있네요.",team+" 팀이 최근 경기에서 승리했네요.");                       // LID1113668, LID1113669
            case DRAWN:return second(dice,team+" 팀이 최근 경기에서 비겼네요.",team+" 팀의 최근 경기가 무승부로 끝났네요.");                      // LID1114284, LID1114285
            case LOST:return second(dice,team+" 팀의 아쉬운 경기 소식이 있어요.",team+" 팀이 최근 경기에서 졌습니다.",team+" 팀의 지난 경기 결과가 좋지 않네요.");   // LID1114286 to 1114288
            default:return null;
        }
    }
    private static String event(String kept,int dice){
        String name=kept==null?"":kept.substring(kept.indexOf(';')+1).trim();if(name.isEmpty())return null;
        return second(dice,name+" 팀의 최근 경기 소식이 업데이트되었어요.","최근 "+name+" 경기 결과를 확인해 보세요.",name+" 경기 결과가 업데이트되었습니다.");   // LID1113670 ("팀의" there too), 1113678, 1113679
    }

    // ---- the way to work and home ----
    public static final int TO_OFFICE=1,TO_HOME=2;
    /**
     * By the places of the stock navigation, {longitude,latitude} in 1/360000 of a degree, null for one that is not registered:
     * more than a kilometre away from the office, or beside it.
     */
    public static int road(int[] car,int[] home,int[] office){
        if(car==null||office==null)return 0;
        double north=(car[1]-office[1])/360000.0*111.2,east=(car[0]-office[0])/360000.0*111.2*Math.cos(Math.toRadians(office[1]/360000.0));
        return Math.sqrt(north*north+east*east)>1?TO_OFFICE:home!=null?TO_HOME:0;
    }
    /** The hours are our own, those of the ccNC's navigation are not known: Monday to Friday from 5 to 11 and from 16 to 23. The card comes when they begin: news since then goes before it. */
    private static void commute(Last last,int road,TimeZone zone,int dice){
        if(road==0||last.now<=0)return;
        Calendar c=Calendar.getInstance(zone);c.setTimeInMillis(last.now);int day=c.get(Calendar.DAY_OF_WEEK),hour=c.get(Calendar.HOUR_OF_DAY),from=road==TO_OFFICE?5:16;
        if(day==Calendar.SATURDAY||day==Calendar.SUNDAY||hour<from||hour>=(road==TO_OFFICE?11:23))return;
        c.set(Calendar.HOUR_OF_DAY,from);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
        last.card(c.getTimeInMillis(),road==TO_OFFICE?pick(dice,"즐거운 출근길 되시고 안전운전 하세요.","오늘도 힘차게 하루를 시작하세요.","행운이 가득한 하루가 되길 바래요.")          // LID1113659 to 1113661
                :pick(dice,"오늘 하루도 수고하셨습니다. 즐겁게 퇴근하세요.","행복한 퇴근길 되시고 안전운전 하세요.","가벼운 몸과 마음으로 퇴근하세요."));                                  // LID1113662 to 1113664
    }

    // ---- what is kept ----
    /** Empty for what is no temperature. */
    public static String exact(double t){return t>-60&&t<70?String.valueOf(t):"";}
    /** "10:00", "오후 3:30", "3:30 PM" as the minute of the day; -1 for anything else (all day). */
    public static int minute(String s){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("(\\d{1,2}):(\\d{2})").matcher(s==null?"":s);if(!m.find())return -1;
        int h=Integer.parseInt(m.group(1)),min=Integer.parseInt(m.group(2));if(h>23||min>59)return -1;
        String u=s.toUpperCase(java.util.Locale.US);
        if(u.contains("오후")||u.contains("PM"))h=h%12+12;else if(u.contains("오전")||u.contains("AM"))h%=12;
        return h*60+min;
    }
    /** "firmware;when it was first seen" to be kept now; null: nothing new. The very first one is no update. */
    public static String firmware(String kept,String is,long now){
        return is==null||is.isEmpty()||is.equals(name(kept))?null:is+";"+(kept==null?0:now);
    }
    /** For {@link Known#update}. */
    public static long update(String kept,String is){
        if(kept==null||is==null||is.isEmpty())return -1;
        if(!is.equals(name(kept)))return 0;
        try{long at=Long.parseLong(kept.substring(kept.indexOf(';')+1));return at>0?at:-1;}catch(NumberFormatException unreadable){return -1;}
    }
    private static String name(String kept){return kept==null?null:kept.split(";")[0];}
}
