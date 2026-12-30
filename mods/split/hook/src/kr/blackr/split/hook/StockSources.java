/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.os.Bundle;
import android.os.IBinder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TimeZone;

/**
 * Where the stock split itself gets today's events and the favourite teams' games. Nobody in the car calls
 * updateCalendarSplitStatus or updateSportsSplitStatus (firmware 261224), and SportsSplitStatus writes nothing in its Parcel.
 * Calendar: SplitScreenViewCalendar hears a broadcast of the telematics calendar and asks for nothing. Sports: SplitScreenViewMCPSports
 * reads what the car's sports service holds. Only that reading is done here: SportsManager.getMyTeamsRealTimeInfo() is not
 * called, because it also starts a request to the centre every few minutes.
 */
final class StockSources {
    static final String CALENDAR="com.hkmc.telematics.apps.calendar.calendar_ss_widget_event";

    static final Object NONE=new Object();
    private static final int BASEBALL=1,SOCCER=2,BASKETBALL=3,VOLLEYBALL=4,BEFORE=1,ON=2,OVER=3,CALLED_OFF=4,LATE=5,MOST=12;
    private static final String[] SOCCER_PARTS={"","전반","후반","연장 전반","연장 후반","승부차기"};
    private StockSources(){}

    /** The CalendarSplitStatus of today (the list has today, then tomorrow); null while the calendar is still loading. */
    static Object today(String type,boolean link,boolean profile,List<?> days){
        if("loading".equals(type))return null;
        return link&&profile&&days!=null&&!days.isEmpty()&&days.get(0)!=null?days.get(0):NONE;
    }

    /** What the sports service holds (SportsRealTimeInfo); null where it holds nothing. */
    static Object held(Context context)throws Exception{
        ClassLoader l=context.getClassLoader();
        IBinder b=(IBinder)Class.forName("android.os.ServiceManager").getMethod("getService",String.class)
                .invoke(null,(String)Class.forName("com.hkmc.Service",false,l).getField("TELEMATICS_SPORTS_SERVICE").get(null));
        if(b==null)return null;
        Object service=Class.forName("com.hkmc.sports.communicator.ISportsService$Stub",false,l).getMethod("asInterface",IBinder.class).invoke(null,b);
        Object info=Class.forName("com.hkmc.sports.communicator.ISportsService",false,l).getMethod("getSportsRealTimeInfoData").invoke(service);
        return holds(info)?info:null;
    }
    /** The driver's favourites: the numbers of the teams, and of the leagues they were chosen in. */
    static void favourites(Context context,Set<String> teams,Set<String> leagues)throws Exception{
        Class<?> db=Class.forName("com.hkmc.sports.database.SportsDBHelper",false,context.getClassLoader());
        for(Object t:(List<?>)db.getMethod("getMyTeams").invoke(db.getMethod("getInstance",Context.class).invoke(null,context))){
            String id=text(t,"getMyTeamsID"),league=text(t,"getMyTeamsLeagueID");if(!id.isEmpty())teams.add(id);if(!league.isEmpty())leagues.add(league);
        }
    }
    /** The event the greeting may speak of, first that is true, as the ccNC's sports program: a World Cup with a game that is over, Asian or Olympic games or athletics with one, a favourite golf league that plays or has played. */
    static String event(Object info,Set<String> favourites)throws Exception{
        Map<?,?> leagues=(Map<?,?>)get(info,"getLiveLeagueInfo");if(leagues==null)return null;
        String cup=null,games=null,golf=null;
        for(Object l:leagues.values()){
            int type=l==null?0:number(l,"getSportsType");
            if(type==98){if(cup==null&&is(get(l,"getLiveSportsDetailInfo"),OVER,OVER))cup=text(l,"getLeagueName");}
            else if(type==96||type==97||type==99){Object e=get(l,"getLiveEventInfo");if(e!=null&&is(get(e,"getLiveEventDetailInfo"),OVER,OVER))games=text(l,"getLeagueName");}
            else if(type==5&&favourites.contains(text(l,"getLeagueID"))&&is(get(l,"getLiveGolfDetailInfo"),ON,OVER))golf=text(l,"getLeagueName");
        }
        return cup!=null?cup:games!=null?games:golf;
    }
    /** games: a list, or a map by their numbers. */
    private static boolean is(Object games,int from,int to)throws Exception{
        if(games!=null)for(Object g:games instanceof Map?((Map<?,?>)games).values():(List<?>)games)if(g!=null){int state=number(g,"getPlayState");if(state>=from&&state<=to)return true;}
        return false;
    }
    /** As SportsManager.isRealTimeDataExist() and the stock page have it: an update time and no error. */
    private static boolean holds(Object info)throws Exception{
        if(info==null||text(info,"getUpdateTime").isEmpty())return false;
        Object error=get(info,"getRealTimeErrorCode");return error==null||text(error,"getErrCode").isEmpty();
    }
    /** SportsRealTimeInfo → the fields of SportsSplitStatus that the page reads. */
    static Bundle games(Object info,Set<String> teams,TimeZone zone)throws Exception{
        if(!holds(info)||teams.isEmpty())return null;
        List<Object[]> found=new ArrayList<Object[]>();
        Map<?,?> leagues=(Map<?,?>)get(info,"getLiveLeagueInfo");
        if(leagues!=null)for(Object league:leagues.values()){
            Map<?,?> games=league==null?null:(Map<?,?>)get(league,"getLiveSportsDetailInfo");
            if(games!=null)for(Object g:games.values())
                if(g!=null&&(teams.contains(text(g,"getHomeTeamID"))||teams.contains(text(g,"getAwayTeamID"))))found.add(new Object[]{g,text(league,"getLeagueName"),text(g,"getStartTime")+" "+text(g,"getHomeTeamName")});
        }
        Collections.sort(found,new Comparator<Object[]>(){@Override public int compare(Object[] a,Object[] b){return ((String)a[2]).compareTo((String)b[2]);}});
        ArrayList<Bundle> out=new ArrayList<Bundle>();
        for(int i=0;i<found.size()&&i<MOST;i++)out.add(game(found.get(i)[0],(String)found.get(i)[1],teams,zone));
        Bundle newest=null;   // the page has no room for it, the greeting speaks of it
        for(int i=MOST;i<found.size();i++)if(number(found.get(i)[0],"getPlayState")==OVER)newest=game(found.get(i)[0],(String)found.get(i)[1],teams,zone);
        Bundle all=new Bundle();if(newest!=null)all.putBundle("newestOver",newest);all.putString("updateTime",text(info,"getUpdateTime"));all.putParcelableArrayList("sportsInfoDataArray",out);
        return all;
    }
    private static Bundle game(Object g,String league,Set<String> teams,TimeZone zone)throws Exception{
        int sport=number(g,"getSportsType"),state=number(g,"getPlayState"),part=number(g,"getInning");
        Bundle b=new Bundle();b.putInt("sportsType",sport);b.putInt("playState",state);b.putString("leagueName",league);
        b.putString("homeTeamName",text(g,"getHomeTeamName"));b.putString("awayTeamName",text(g,"getAwayTeamName"));
        b.putBoolean("homeTeamChecked",teams.contains(text(g,"getHomeTeamID")));b.putBoolean("awayTeamChecked",teams.contains(text(g,"getAwayTeamID")));
        String time=text(g,"getGameTime");b.putString("startTime",text(g,"getStartTime"));
        if(state==BEFORE)time=clock(text(g,"getStartTime"),zone);
        else if(state!=CALLED_OFF&&state!=LATE){
            int home=number(g,"getHomeScoreSum"),away=number(g,"getAwayScoreSum");
            if(sport==VOLLEYBALL){
                // The points of the set that is on; after the game the sets each team won.
                List<?> h=(List<?>)get(g,"getHomeScoreArray"),a=(List<?>)get(g,"getAwayScoreArray");int n=h==null||a==null?0:Math.min(h.size(),a.size());home=away=0;
                if(state==ON){if(n>0){home=(Integer)h.get(n-1);away=(Integer)a.get(n-1);}}
                else for(int i=0;i<n;i++){int d=(Integer)h.get(i)-(Integer)a.get(i);if(d>0)home++;else if(d<0)away++;}
            }
            b.putString("homeScore",String.valueOf(home));b.putString("awayScore",String.valueOf(away));
        }
        b.putString("gameTime",time);
        if(state==ON)b.putString("inning",part(sport,part,time));
        return b;
    }
    /** What part of the game is on, as the stock page counts it. */
    static String part(int sport,int n,String time){
        if(n<=0)return "";
        switch(sport){
            case BASEBALL:return n%2==0?n/2+"회말":n/2+1+"회초";
            case SOCCER:return n>5?"":n==5?SOCCER_PARTS[5]:(SOCCER_PARTS[n]+" "+time).trim();
            case BASKETBALL:return ((n<=4?n+"쿼터":"연장")+" "+time).trim();
            case VOLLEYBALL:return n+"세트";
            default:return "";
        }
    }
    /** "yyyyMMddHHmmss" of UTC → the clock here; empty where it is something else. */
    private static String clock(String utc,TimeZone zone){
        SimpleDateFormat in=new SimpleDateFormat("yyyyMMddHHmmss",Locale.US),out=new SimpleDateFormat("HH:mm",Locale.US);
        in.setTimeZone(TimeZone.getTimeZone("UTC"));out.setTimeZone(zone);
        try{return out.format(in.parse(utc));}catch(java.text.ParseException e){return "";}
    }
    private static Object get(Object o,String getter)throws Exception{return o.getClass().getMethod(getter).invoke(o);}
    private static String text(Object o,String getter)throws Exception{Object v=get(o,getter);return v==null?"":v.toString().trim();}
    private static int number(Object o,String getter)throws Exception{return (Integer)get(o,getter);}
}
