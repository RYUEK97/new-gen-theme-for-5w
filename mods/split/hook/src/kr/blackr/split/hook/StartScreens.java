/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.view.WindowManager;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Locale;
import java.util.TimeZone;
import kr.blackr.split.core.GreetingLine;
import kr.blackr.split.core.GreetingRule;
import kr.blackr.split.core.StartGuard;
import kr.blackr.split.core.StartWords;

/**
 * Start screens in the look of the ccNC: the stock's consent screen in other colours and places (StartConsent), the stock's
 * status band dark with it (StartBand), its language window (StartLanguage) and a greeting afterwards (StartGreeting). Only
 * with 테마 설정 > 스타일 > "시작 화면 스타일" ccNC; without it nothing is hooked. The consent stays the stock's: nothing here
 * agrees, chooses, hides, waits for or shortens anything. The first thing that fails puts the whole stock look back, and it
 * stays until SystemUI starts again; two starts that did not last 30 s, until the head unit does.
 */
final class StartScreens {
    static final String TAG="StartScreens",PACKAGE="com.android.systemui",LOOK="start_ccnc",GREETING="start_greeting",ENTRANCE="start_entrance";
    private static final String STOCK="com.android.systemui.consentscreen.E",BAND="com.android.systemui.statusbar.avn.AvnStatusBarWindowView",MARK="sys.c5g.start";
    private static ModContext mod;private static StartGuard guard;private static Stock stock;private static final Handler UI=new Handler(Looper.getMainLooper());
    private static Context systemUi;private static boolean off,making,consentShown,entered;private static StartEntrance entrance;private static StartConsent consent;private static StartBand band;private static StartGreeting greeting;
    private StartScreens(){}
    static void say(String line){try{android.util.Log.i(TAG,line);if(mod!=null)mod.log("start screens: "+line);}catch(RuntimeException | LinkageError ignored){}}
    static boolean english(){return !"ko".equals(Locale.getDefault().getLanguage());}

    /** The members of the stock's consent screen that are used, looked up before anything is hooked. */
    private static final class Stock{
        /** Where the stock sets or takes away its own ten seconds; null when this one has none. */
        Method wait,agreed;Field handler,closing;
        final Class<?> type;final Method make,choose,enable,close,language;private final java.util.Map<String,Field> fields=new java.util.HashMap<String,Field>();
        Stock(ClassLoader in)throws ReflectiveOperationException{
            type=Class.forName(STOCK,false,in);
            make=method("dv",ViewGroup.class);choose=method("f",void.class,int.class,boolean.class);enable=method("dK",void.class);close=method("dD",void.class);language=method("dH",void.class);
            field("dg",int.class);field("qd",int.class);field("qf",String[].class);field("pv",ViewGroup.class);field("pw",ViewGroup.class);field("pV",android.app.AlertDialog.class);field("mContext",Context.class);
            for(String f:new String[]{"pM","pC","pD","qb","pE","pA","dE","pG","pF"})field(f,boolean.class);
            try{wait=type.getDeclaredMethod("dR");wait.setAccessible(true);handler=type.getDeclaredField("mHandler");handler.setAccessible(true);}catch(ReflectiveOperationException none){wait=null;}
            try{agreed=type.getDeclaredMethod("confirm");agreed.setAccessible(true);closing=type.getDeclaredField("py");closing.setAccessible(true);}catch(ReflectiveOperationException none){agreed=null;}
            for(String f:new String[]{"dz","pu","df"}){Field x=type.getDeclaredField(f);x.setAccessible(true);fields.put(f,x);}
        }
        private Method method(String name,Class<?> result,Class<?>... args)throws ReflectiveOperationException{
            Method m=type.getDeclaredMethod(name,args);if(m.getReturnType()!=result)throw new NoSuchMethodException(name);m.setAccessible(true);return m;
        }
        private void field(String name,Class<?> of)throws ReflectiveOperationException{
            Field f=type.getDeclaredField(name);if(!of.isAssignableFrom(f.getType()))throw new NoSuchFieldException(name);f.setAccessible(true);fields.put(name,f);
        }
        Object get(Object e,String name)throws ReflectiveOperationException{return fields.get(name).get(e);}
        int number(Object e,String name)throws ReflectiveOperationException{return fields.get(name).getInt(e);}
        boolean is(Object e,String name)throws ReflectiveOperationException{return fields.get(name).getBoolean(e);}
    }
    private abstract static class Step extends MethodHook{
        private final String name;Step(String name){this.name=name;}
        void before(Object e)throws Exception{}
        void after(Object e,Param p)throws Exception{}
        @Override protected final void beforeHookedMethod(Param p){if(!off)try{before(p.thisObject);}catch(Exception | LinkageError failed){failed(name,failed);}}
        @Override protected final void afterHookedMethod(Param p){if(!off&&p.getThrowable()==null)try{after(p.thisObject,p);}catch(Exception | LinkageError failed){failed(name,failed);}}
    }
    /** Everything stock again, and nothing more is tried in this process. */
    static void failed(String where,Throwable why){
        off=true;say("stock look because of "+where+": "+why);
        whole("stock look");
        if(consent!=null){consent.undress();consent=null;}
        if(band!=null)band.stock();
        if(greeting!=null){greeting.gone("stock look");greeting=null;}StartArt.forget();
    }

    static void install(ModContext m,LoadedApp app){
        if(stock!=null||!PACKAGE.equals(app.processName))return;
        try{
            mod=m;
            if(!m.enabled()||!m.settingBoolean(LOOK,false))return;
            guard=new StartGuard(new StartGuard.Store(){
                @Override public String get(){return property("get",MARK,"");}
                @Override public void set(String value){property("set",MARK,value);}
            });
            if(!guard.allowed()){say("stock look until the next start of the head unit: two short starts");return;}
            // The keyguard is the first package in SystemUI's process, and the engine tells only of the first. Held on to: Android
            // keeps the loaded package only as long as someone does, and its services have to find these very classes.
            systemUi=PACKAGE.equals(app.packageName)?app.context:app.context.createPackageContext(PACKAGE,Context.CONTEXT_INCLUDE_CODE|Context.CONTEXT_IGNORE_SECURITY);
            ClassLoader in=systemUi.getClassLoader();
            Stock s=new Stock(in);Method seen=Class.forName(BAND,false,in).getDeclaredMethod("onAttachedToWindow");
            prepare();
            hook(s);
            Bridge.hookMethod(seen,new Step("status band"){@Override void after(Object e,Param p){
                if(band==null||!band.of(e)){if(band!=null)band.stock();band=new StartBand((ViewGroup)e);}
                if(consentShown&&consent!=null)band.dark();
            }});
            stock=s;say("ready");
        }catch(ReflectiveOperationException | android.content.pm.PackageManager.NameNotFoundException | RuntimeException | LinkageError other){off=true;say("stock look, another SystemUI: "+other);}
    }
    private static void prepare(){
        final Context ui=systemUi;
        StartArt.prepare(new Runnable(){@Override public void run(){try{StartConsent.names(ui.getResources());StartConsent.rehearse(ui);}catch(RuntimeException | LinkageError later){say("not prepared: "+later);}}});
    }
    private static String property(String what,String name,String value){
        try{
            Class<?> p=Class.forName("android.os.SystemProperties");
            Object r=p.getMethod(what,String.class,String.class).invoke(null,name,value);return r==null?"":(String)r;
        }catch(ReflectiveOperationException refused){throw new IllegalStateException(what,refused);}
    }
    private static void hook(final Stock s){
        Bridge.hookMethod(s.make,new Step("consent screen"){
            @Override void before(Object e){making=true;whole("made anew");}
            @Override void after(Object e,Param p)throws Exception{making=false;made(s,e,(ViewGroup)p.getResult());}
        });
        // Someone was chosen, or a call or driving began or ended: the stock has set the persons anew.
        Bridge.hookMethod(s.choose,new Step("persons"){
            private int who;
            @Override void before(Object e)throws Exception{who=s.number(e,"dg");}
            @Override void after(Object e,Param p)throws Exception{
                // Another one was chosen while the first was still coming: the views have other parts to play now.
                if(!making&&who!=s.number(e,"dg"))whole("another one chosen");
                if(!making&&consent!=null&&consent.of(s.get(e,"pw"))){consent.persons(s.number(e,"dg"));fill(s,e);restLater(s,e,150);}
            }
        });
        // The stock goes on by itself ten seconds after the last thing that happened: shown in the button, as the ccNC does.
        if(s.wait!=null)Bridge.hookMethod(s.wait,new Step("seconds"){@Override void after(Object e,Param p)throws Exception{
            if(consent==null)return;
            Handler h=(Handler)s.handler.get(e);
            consent.count(h!=null&&h.hasMessages(1)?android.os.SystemClock.uptimeMillis()+StartArt.Login.WAIT_MS:0);
        }});
        if(s.agreed!=null)Bridge.hookMethod(s.agreed,new Step("agreed"){@Override void after(Object e,Param p)throws Exception{
            if(consent!=null&&s.closing.getBoolean(e))consent.busy();
        }});
        // The consent can be answered from here on; the greeting gets ready behind it a little later.
        Bridge.hookMethod(s.enable,new Step("greeting"){@Override void after(final Object e,Param p){
            enter(s,e);
            UI.postDelayed(new Runnable(){@Override public void run(){if(!off)try{ready(s,e);}catch(Exception | LinkageError failed){failed("greeting",failed);}}},300);
        }});
        Bridge.hookMethod(s.close,new Step("end of the consent"){
            private GreetingRule.Facts known;private StartGreeting.Look look;
            @Override void before(Object e)throws Exception{
                whole("the consent ends");
                known=null;if(greeting==null){say("closed without a greeting");return;}
                known=facts(s,e);look=look(s,e);fill(s,e);
                if(consent!=null&&GreetingRule.against(known)==null){if(!greeting.hasRest()||restOf!=known.driver)greeting.rest(consent.rest(known.driver));}
            }
            @Override void after(Object e,Param p)throws Exception{
                // The stock has done everything it does; only now the greeting may come.
                consentShown=false;consent=null;StartGreeting g=greeting;greeting=null;
                String no=g==null?"off":GreetingRule.against(known);if(no==null)no=look.against();
                if(no!=null){if(g!=null){say("no greeting: "+no);g.gone(no);}over();return;}
                g.show(look,new Runnable(){@Override public void run(){over();}});look=null;
            }
        });
        Bridge.hookMethod(s.language,new Step("language window"){@Override void after(Object e,Param p)throws Exception{
            whole("language window");if(consent!=null)consent.count(0);
            android.app.AlertDialog d=(android.app.AlertDialog)s.get(e,"pV");if(consent!=null&&d!=null&&d.isShowing())StartLanguage.dress(d);
        }});
    }
    /** The entrance, should it still run, is over and every view is whole. */
    private static void whole(String why){StartEntrance e=entrance;entrance=null;if(e!=null)e.end(why);}
    /**
     * The screen is let through to the eye (the stock's enableScreen): once per start of SystemUI the one who drove last comes
     * the ccNC's way. Not with reverse, a call, driving, an emergency call, valet or a consent that is not the one of a start;
     * whatever goes wrong here costs only the entrance, the consent stays dressed.
     */
    private static void enter(Stock s,Object e){
        if(entered||off||consent==null)return;
        entered=true;
        try{
            if(!mod.settingBoolean(ENTRANCE,true))return;
            int who=s.number(e,"dg");
            String no=s.number(e,"qd")!=0?"start "+s.number(e,"qd"):who<0||who>2?"driver "+who:s.is(e,"dE")||s.is(e,"pA")?"reverse":s.is(e,"pC")||s.is(e,"pD")||s.is(e,"qb")?"call"
                    :s.is(e,"pM")?"driving":s.is(e,"pE")?"emergency":s.is(e,"pG")?"valet":!s.is(e,"pF")?"power off":!consent.of(s.get(e,"pw"))?"another screen":null;
            if(no==null){entrance=StartEntrance.begin((ViewGroup)s.get(e,"pv"),consent.parts(who));if(entrance==null)no="not laid out";}
            say(no==null?"entrance of driver "+who:"no entrance: "+no);
        }catch(Exception | LinkageError failed){whole("failed");say("no entrance: "+failed);}
    }
    private static void made(Stock s,Object e,ViewGroup screen)throws Exception{
        long t=System.nanoTime();
        if(screen==null)return;
        if(!guard.begin()){failed("guard",new IllegalStateException("no mark"));return;}
        boolean first=s.get(e,"pw")==null;
        consent=StartConsent.dress(screen,s.number(e,"dg"),new Runnable(){@Override public void run(){failed("notice",new IllegalStateException("too long"));}});
        if(consent==null){off=true;if(band!=null)band.stock();if(greeting!=null){greeting.gone("stock look");greeting=null;}return;}
        consentShown=true;if(band!=null)band.dark();
        // Another language: the greeting that is ready behind it speaks it too.
        fill(s,e);
        if(first)UI.postDelayed(new Runnable(){@Override public void run(){guard.alive();}},StartGuard.ALIVE_MS);
        say("dressed in "+(System.nanoTime()-t)/1000+" us");
    }
    /** Neither consent nor greeting: the band is the stock's again. */
    private static void over(){if(consentShown)return;if(band!=null)band.stock();StartArt.forget();}
    private static void ready(Stock s,Object e)throws Exception{
        String no=greeting!=null?"there already":!consentShown?"no consent":s.get(e,"pw")==null?"no screen":s.number(e,"qd")!=0?"start "+s.number(e,"qd"):!mod.settingBoolean(GREETING,true)?"switched off":null;
        if(no!=null){say("greeting not made: "+no);return;}
        Context c=(Context)s.get(e,"mContext");greeting=StartGreeting.under(c,(WindowManager)c.getSystemService(Context.WINDOW_SERVICE),(android.view.View)s.get(e,"pv"),new Runnable(){@Override public void run(){
            consentShown=false;consent=null;greeting=null;over();
        }});
        fill(s,e);know();restLater(s,e,150);
    }
    /** What the second line may speak of: read beside the main thread, waited for by nobody. Until it is there the line is the usual one. */
    private static volatile GreetingLine.Known[] news;private static final int DICE=new java.util.Random().nextInt();
    private static void know(){
        final Context c=systemUi;
        Thread t=new Thread("start-known"){@Override public void run(){
            try{
                GreetingLine.Known[] all=StartKnown.read();news=all;tell();
                // The thermometer takes a moment: the rest does not wait for it. Without weather it has nothing to say.
                if(all[0].weather!=null){double t=StartKnown.outside(c);for(GreetingLine.Known k:all)k.outside=t;tell();}
                long notice=StartKnown.notice(c);if(notice>=0){for(GreetingLine.Known k:all)k.notice=notice;tell();}
            }catch(RuntimeException | LinkageError none){say("nothing known: "+none);}
        }};
        t.setPriority(Thread.MIN_PRIORITY);t.start();
    }
    private static void tell(){UI.post(new Runnable(){@Override public void run(){StartGreeting g=greeting;if(g!=null)g.speak();}});}
    /** Without whom that was drawn. */
    private static int restOf=-1;
    /** What fades behind the chosen one is drawn while the consent still covers it: nothing is missing in the first picture after it. */
    private static void restLater(final Stock s,final Object e,long ms){
        UI.postDelayed(new Runnable(){@Override public void run(){
            if(off||greeting==null||consent==null)return;
            if(entrance!=null&&entrance.running()){UI.postDelayed(this,100);return;}
            try{int who=s.number(e,"dg");if(who>=0&&who<=2){greeting.rest(consent.rest(who));restOf=who;}}catch(Exception | LinkageError failed){say("nothing to fade: "+failed);}
        }},ms);
    }
    private static void fill(Stock s,Object e)throws Exception{
        final int who=s.number(e,"dg");if(greeting==null||consent==null||who<0||who>2)return;
        final boolean korean=!english();final String name=who==0?null:((String[])s.get(e,"qf"))[who];
        greeting.fill(new StartGreeting.Words(){
            @Override public String first(){return StartWords.first(hour(),name,korean);}
            @Override public String second(){GreetingLine.Known[] all=news;return korean?GreetingLine.of(all==null?null:all[who],hour()==StartWords.UNKNOWN?0:System.currentTimeMillis(),zone(),DICE):StartWords.second(false);}
        },consent.face(who),consent.middle(who));
    }
    private static GreetingRule.Facts facts(Stock s,Object e)throws Exception{
        GreetingRule.Facts f=new GreetingRule.Facts();
        f.start=s.number(e,"qd");f.driver=s.number(e,"dg");f.reverse=s.is(e,"dE")||s.is(e,"pA");f.call=s.is(e,"pC")||s.is(e,"pD")||s.is(e,"qb");
        f.driving=s.is(e,"pM");f.emergency=s.is(e,"pE");f.valet=s.is(e,"pG");f.powerOff=!s.is(e,"pF");
        Object profiles=s.get(e,"df");f.password=profiles==null||((Number)profiles.getClass().getMethod("isNeededFrsOrPassword",int.class).invoke(profiles,f.driver)).intValue()!=0
                ||consent!=null&&f.driver>=0&&f.driver<=2&&consent.adding(f.driver);
        f.update=new java.io.File("/storage/upgrade/update.cfg").exists();f.ready=greeting!=null&&greeting.isReady();
        return f;
    }
    /** Asked again while the greeting is shown; the stock's own sources, taken before it lets go of them. */
    private static StartGreeting.Look look(Stock s,Object e)throws Exception{
        final Object gear=s.get(e,"dz"),rules=s.get(e,"pu");
        if(gear==null||rules==null)throw new IllegalStateException("no gear or driving state");
        final Method reverse=gear.getClass().getMethod("requestReverseStatus"),status=rules.getClass().getMethod("getStatus");
        return new StartGreeting.Look(){@Override public String against(){
            try{return Boolean.TRUE.equals(reverse.invoke(gear))?"reverse":((Number)status.invoke(rules)).intValue()==1?"driving":null;}
            catch(ReflectiveOperationException unknown){return "not known: "+unknown;}
        }};
    }
    /**
     * The hour on the clock, or -1 while the time is not known: the head unit counts from 2015 after every start until the net or
     * the satellites tell it the time. By the zone the car has stored; the one of this process may still be UTC, where the evening
     * of Seoul is a morning.
     */
    private static int hour(){
        long now=System.currentTimeMillis();TimeZone kept=zone();boolean set=timeSet();int hour=StartWords.hour(now,set,kept);
        String how="hour "+hour+", clock "+(set?"set":"not set")+", zone "+kept.getOffset(now)/60000+", process "+TimeZone.getDefault().getOffset(now)/60000;
        if(!how.equals(hourSaid)){hourSaid=how;say(how);}
        return hour;
    }
    private static String hourSaid="";
    private static TimeZone zone(){return StartWords.zone(property("get","persist.sys.timezone",""));}
    /** What the stock's clock asks before it shows a time; without an answer the year alone has to do. */
    private static Object clock;
    private static boolean timeSet(){
        try{
            if(clock==null)clock=Class.forName("com.hkmc.time.TimePolicyManager",false,systemUi.getClassLoader()).getConstructor(Context.class).newInstance(systemUi);
            return !Boolean.FALSE.equals(clock.getClass().getMethod("isRealTimeSet").invoke(clock));
        }catch(Exception | LinkageError unknown){return true;}
    }
}
