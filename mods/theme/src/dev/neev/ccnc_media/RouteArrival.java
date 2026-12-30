/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

/**
 * What the bar knows about the destination while guidance goes on. The stock answer is asked for once a second, but the
 * navigation's one engine thread answers it: after a reroute on a long way it is silent for seconds, and its position
 * broadcast with it. Then the last thing told stays for a while instead of a dash. Times are minutes of the day, "now"
 * is elapsedRealtime.
 */
final class RouteArrival {
    /**
     * The arrival is the navigation's clock plus whole remaining minutes, so what one silent minute can change is about
     * what the text rounds away anyway. The remaining distance is up to 2 km too long by then, so not longer.
     */
    static final long KEEP=60000;
    private static final int DAY=1440;
    private String place="",distance="";
    /** The arrival of the last readable answer, and the one the last position broadcast stands for; the clock when each was told. */
    private int answered=-1,answeredClock,counted=-1,countedClock,meters=-1;
    /** When the last answer came, 0 while there is no route to tell of. */
    private long at;
    private long answeredAt,countedAt,metersAt;

    void clear(){place="";distance="";answered=-1;counted=-1;meters=-1;at=0;answeredAt=0;countedAt=0;metersAt=0;}

    /** A stock answer; without a destination the route is gone, and with another one nothing of the old may stay. */
    void answer(boolean has,String place,String distance,String arrival,int clock,long now){
        if(!has||!place.equals(this.place))clear();
        if(!has)return;
        this.place=place;this.distance=distance;at=now;
        int time=RouteClock.parse(arrival);
        if(time<0)return;
        answered=time;answeredClock=clock;answeredAt=now;
    }
    /** The position broadcast: metres and minutes to the destination, -1 for what it does not tell. Clock plus minutes is how the stock answer is made too. */
    void position(int meters,int minutes,int clock,long now){
        if(at==0)return;
        if(meters>=0){this.meters=meters;metersAt=now;}
        if(minutes>=0&&minutes<=10080){counted=(clock+minutes)%DAY;countedClock=clock;countedAt=now;}
    }
    private static boolean kept(long since,long now){return since>0&&now>=since&&now-since<KEEP;}
    private static int until(int time,int clock){
        int left=((time-clock)%DAY+DAY)%DAY;
        // The minute turned over between the answer and this clock.
        return left>=DAY-2?0:left;
    }
    /** The clock moved on past the arrival; the car sets it now and then, so a step back of a minute or two is none. */
    private static boolean past(int time,int told,int clock){
        int gone=(clock-told+DAY)%DAY;
        return gone<DAY-2&&gone>until(time,told);
    }
    String place(long now){return kept(at,now)?place:"";}
    String distance(long now){return kept(at,now)?distance:"";}
    /** The remaining metres of the last position broadcast, -1 when the answer's own distance is the newer word or there is none. */
    int meters(long now){return kept(metersAt,now)&&!overtaken()?meters:-1;}
    /** The answers went on without the broadcast, or the last one tells another distance and does not just round the same one. */
    private boolean overtaken(){
        if(distance.isEmpty()||at<=metersAt)return false;
        return !RouteProgress.fresh(metersAt,at)||!distance.replace(" ","").equals(rounded(meters).replace(" ",""));
    }
    /** The distance as the stock answer writes it (HNavigationUtilProxy::convertDistanceToString in the navigation). */
    static String rounded(int meters){
        if(meters<300)return meters/10*10+" m";
        if(meters<950)return (meters+50)/100*100+" m";
        int tenths=(meters+50)/100;
        return meters<99950?tenths/10+"."+tenths%10+" km":(meters+500)/1000+" km";
    }
    /** Arrival to show, -1 for a dash: the answer; when that is late, what was told last, until the clock is past it. */
    int time(int clock,long now){
        if(answered>=0&&RouteProgress.fresh(answeredAt,now))return answered;
        boolean later=countedAt>=answeredAt;
        int time=later?counted:answered;
        if(time<0||!kept(later?countedAt:answeredAt,now))return -1;
        int told=later?countedClock:answeredClock;
        return past(time,told,clock)&&!(later&&RouteProgress.fresh(countedAt,now))?-1:time;
    }
    /** Remaining minutes for the other page of the bar when only the arrival is known. */
    int minutes(int clock,long now){
        int time=time(clock,now);
        return time<0?-1:until(time,clock);
    }
}
