/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import java.util.ArrayList;
import java.util.List;
import kr.blackr.split.climate.ClimateGlyphs;

/**
 * The climate screen in the ccNC look (공조5N-모양.md, chapter 2): what it draws, what a finger does and what is sent for it.
 * No view and no activity here (ClimatePageView, ClimateScreenHook), so all of it runs on a computer too.
 * Points are those of the 1920x720 screen. What is lit is only ever what the car said; a press changes nothing by itself.
 */
public final class ClimatePage {
    public interface Car {
        ClimateValues read()throws Exception;
        /** setFrontClimateControl. */
        void send(int command,int value)throws Exception;
        /** side 0 is the driver. */
        void seat(int side,int state)throws Exception;
        void wheel(boolean down)throws Exception;
    }
    public interface Host {
        void redraw();
        /** Only the button of the air cleaning, whose arrows turn. */
        void redrawAir();
        void later(Runnable work,long ms);
        void never(Runnable work);
        long now();
        void click();
        void back();
        void menu();
        /** The stock page is to be shown instead, now and until it is opened again. */
        void giveUp(String why);
    }
    /** From the finger's touch to the second step, the shortest time between steps, and how long one waits for the car. */
    static final long HOLD_MS=500,STEP_MS=200,ANSWER_MS=2000;
    /** The popup's own times: a held steering wheel button is let go after this; a seat's answer is awaited this long. */
    static final long WHEEL_MS=500,SEAT_MS=2000;
    static final long CHOOSER_MS=3000;
    public static final int NOTHING=0,BACK=1,MENU=2,FAN_LESS=3,FAN_MORE=4,PICTURE=5,DIRECTION=6,AUTO=7,OFF=8,DRIVER_ONLY=9,AC=10,HEAT=11,SYNC=12,AIR=13,WHEEL=14,
            DRIVER_UP=15,DRIVER_DOWN=16,PASSENGER_UP=17,PASSENGER_DOWN=18,DRIVER_HEAT=19,DRIVER_VENT=20,PASSENGER_HEAT=21,PASSENGER_VENT=22,OUTSIDE=23,CELL=24;

    static final int[] OUTLETS={ClimateGlyphs.FACE,ClimateGlyphs.FACE_FEET,ClimateGlyphs.FEET,ClimateGlyphs.FEET_GLASS};
    private static final int LINE=0xff262626,FLOOR=0xff1f1f1f,FAN=0xffc8c8ca,PLATE=0xff181c20,CHOSEN=0xff1ab7ed;
    private static final int CELL_W=186,CELL_X=960-2*CELL_W,CELL_Y=528,CELL_H=92,PIC_X=748,PIC_Y=186,PIC_W=488,PIC_H=384;

    /** One place for a finger. */
    static final class Spot {
        final int what;final float left,top,right,bottom;
        Spot(int what,float left,float top,float right,float bottom){this.what=what;this.left=left;this.top=top;this.right=right;this.bottom=bottom;}
        boolean has(float x,float y){return x>=left&&x<right&&y>=top&&y<bottom;}
    }
    private final Host host;private final Car car;private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    /** The upper 90 points belong to the stock status bar: nothing of ours is there. */
    private final boolean strip;private final float corner;
    private final float fanY,arrowUp,number,arrowDown,lineTop,lineBottom,picture,outsideY;
    private final ClimateGlyphs.Glyph wheel,wayBack,fanSmall,fanBig,up0,up1,down0,down1;
    private final ClimateGlyphs.Glyph[] seats=new ClimateGlyphs.Glyph[4],directions=new ClimateGlyphs.Glyph[OUTLETS.length];
    private final ClimateGlyphs.Air air;private ClimateGlyphs.Glyph outlet;private int outletShown=-1;
    private Bitmap seatPicture;private int seatPictureOutlet=-1;
    private ClimateValues v;private String look="";private boolean live=true,chooser;
    private int pressed=NOTHING;private boolean inside;
    private boolean wheelDown;
    private final int[] seatAsked={-1,-1};private final long[] seatAt=new long[2];
    private int stepping=NOTHING;private String stepFrom;private long stepAt;

    private final Runnable closeChooser=new Runnable(){public void run(){if(chooser){chooser=false;host.redraw();}}};
    private final Runnable letGo=new Runnable(){public void run(){releaseWheel();}};
    private final Runnable repeat=new Runnable(){public void run(){
        if(!live||stepping==NOTHING)return;
        // The next step only after the car has taken the last one, as the stock page does; at the end of the range it takes none.
        long waited=host.now()-stepAt;
        if(!stepWord(stepping).equals(stepFrom))step(stepping);
        else if(waited>=ANSWER_MS){stepping=NOTHING;return;}
        if(live&&stepping!=NOTHING)host.later(this,STEP_MS);
    }};

    public ClimatePage(Host host,Car car,boolean strip,boolean rounded){
        this.host=host;this.car=car;this.strip=strip;corner=rounded?10:0;
        fanY=strip?140.5f:101.5f;arrowUp=strip?222:186;number=strip?384:363;arrowDown=strip?548:540.5f;
        lineTop=strip?190:150;lineBottom=strip?500:481;picture=strip?20:0;outsideY=strip?122:77;
        wheel=ClimateGlyphs.wheel(192,244,1);wayBack=ClimateGlyphs.back(73,675);
        fanSmall=ClimateGlyphs.fan(782,fanY,17.6f);fanBig=ClimateGlyphs.fan(1140,fanY,25.2f);
        up0=ClimateGlyphs.chevron(604.5f,arrowUp,true);down0=ClimateGlyphs.chevron(604.5f,arrowDown,false);
        up1=ClimateGlyphs.chevron(1318.5f,arrowUp,true);down1=ClimateGlyphs.chevron(1318.5f,arrowDown,false);
        for(int i=0;i<4;i++)seats[i]=ClimateGlyphs.seat(i%2==0?ClimateGlyphs.SEAT_HEAT:ClimateGlyphs.SEAT_VENT,i<2?192:1607,i%2==0?359:474,1,i>=2,2.9f);
        for(int i=0;i<OUTLETS.length;i++)directions[i]=ClimateGlyphs.vent(OUTLETS[i],CELL_X+i*CELL_W,CELL_Y,1);
        air=new ClimateGlyphs.Air(1642,268,50/58f);
    }
    /** Reads the car once more. False when the stock page has to take over. */
    public boolean refresh(){
        if(!live)return false;
        try{
            ClimateValues next=car.read();
            if(next.stay){live=false;host.giveUp("stock_only");return false;}
            for(int i=0;i<2;i++)if(seatAsked[i]>=0&&(next.seatState[i]==seatAsked[i]||host.now()-seatAt[i]>=SEAT_MS))seatAsked[i]=-1;
            v=next;String now=next.look();
            if(!now.equals(look)){look=now;host.redraw();}
            return true;
        }catch(Throwable failure){fail("read");return false;}
    }
    private void fail(String why){if(!live)return;stop();host.giveUp(why);}
    /** The screen is left, covered or switched off: nothing stays pressed and the steering wheel button is let go. */
    public void pause(){
        releaseWheel();stopSteps();pressed=NOTHING;inside=false;
        if(chooser){chooser=false;host.never(closeChooser);}
        if(live)host.redraw();
    }
    /** For good. */
    public void stop(){pause();live=false;seatPicture=null;}
    public boolean chooserOpen(){return chooser;}
    /** True while the arrows of the air cleaning turn. */
    public boolean turning(){return live&&v!=null&&v.airShown()&&v.airTurns()&&!chooser;}

    // ---- a finger
    /** Every place there is now, the first that has the point counts. */
    List<Spot> spots(){
        List<Spot> s=new ArrayList<Spot>();
        if(chooser){for(int i=0;i<OUTLETS.length;i++)s.add(new Spot(CELL+i,CELL_X+i*CELL_W,CELL_Y,CELL_X+(i+1)*CELL_W,CELL_Y+CELL_H));s.add(new Spot(OUTSIDE,0,0,1920,720));return s;}
        if(v==null)return s;
        s.add(new Spot(BACK,0,628,165,720));
        s.add(new Spot(AUTO,165,628,430,720));s.add(new Spot(OFF,430,628,700,720));if(v.zoneAndHeat)s.add(new Spot(DRIVER_ONLY,700,628,1060,720));
        s.add(new Spot(DIRECTION,1100,628,1344,720));s.add(new Spot(AC,1344,628,1508,720));if(v.zoneAndHeat)s.add(new Spot(HEAT,1508,628,1681,720));s.add(new Spot(SYNC,1681,628,1920,720));
        if(v.wheelThere)s.add(new Spot(WHEEL,192,244,312,329));
        for(int side=0;side<2;side++){
            float x=side==0?192:1607;
            if(v.seatHeats(side))s.add(new Spot(side==0?DRIVER_HEAT:PASSENGER_HEAT,x,359,x+120,444));
            if(v.seatVents(side))s.add(new Spot(side==0?DRIVER_VENT:PASSENGER_VENT,x,474,x+120,559));
        }
        if(v.airShown())s.add(new Spot(AIR,1607,244,1727,329));
        float top=strip?90:fanY-54;
        s.add(new Spot(FAN_LESS,700,top,880,fanY+54));s.add(new Spot(FAN_MORE,1042,top,1222,fanY+54));
        if(!strip)s.add(new Spot(MENU,1774,37,1904,137));
        for(int side=0;side<2;side++){
            float l=side==0?510:1230,r=side==0?700:1410;
            s.add(new Spot(side==0?DRIVER_UP:PASSENGER_UP,l,arrowUp-62,r,arrowUp+62));s.add(new Spot(side==0?DRIVER_DOWN:PASSENGER_DOWN,l,arrowDown-70,r,arrowDown+66));
        }
        s.add(new Spot(PICTURE,756,233+picture,1228,543+picture));
        return s;
    }
    private Spot at(float x,float y){for(Spot s:spots())if(s.has(x,y))return s;return null;}
    private Spot of(int what){for(Spot s:spots())if(s.what==what)return s;return null;}
    public void down(float x,float y){
        if(!live)return;
        Spot s=at(x,y);pressed=s==null?NOTHING:s.what;inside=s!=null;
        if(pressed==WHEEL)pressWheel();
        else if(command(pressed)!=0){host.click();step(pressed);if(live){stepping=pressed;host.never(repeat);host.later(repeat,HOLD_MS);}}
        if(live)host.redraw();
    }
    public void move(float x,float y){
        if(!live||pressed==NOTHING)return;
        Spot s=of(pressed);boolean now=s!=null&&s.has(x,y);
        if(now==inside)return;
        inside=now;if(!now)stopSteps();host.redraw();
    }
    public void up(float x,float y){
        if(!live)return;
        move(x,y);int what=inside?pressed:NOTHING;boolean wheelButton=pressed==WHEEL;
        pressed=NOTHING;inside=false;stopSteps();
        if(wheelButton){releaseWheel();what=NOTHING;}
        host.redraw();
        if(what!=NOTHING&&command(what)==0)act(what);
    }
    /** The finger was taken from us: nothing was meant. */
    public void cancel(){if(!live)return;releaseWheel();stopSteps();pressed=NOTHING;inside=false;host.redraw();}

    private void act(int what){
        if(v==null)return;
        if(chooser){
            chooser=false;host.never(closeChooser);host.redraw();
            if(what>=CELL&&what<CELL+OUTLETS.length){host.click();send(ClimatePort.OUTLET,OUTLETS[what-CELL]);}
            return;
        }
        host.click();
        switch(what){
            case BACK:host.back();break;
            case MENU:host.menu();break;
            case PICTURE:case DIRECTION:chooser=true;host.never(closeChooser);host.later(closeChooser,CHOOSER_MS);host.redraw();break;
            case AUTO:send(ClimatePort.AUTO,1);break;
            case OFF:if(v.power||v.smart)send(ClimatePort.OFF,1);break;
            case DRIVER_ONLY:send(ClimatePort.DRIVER_ONLY,v.driverOnly?0:1);break;
            case AC:send(ClimatePort.AC,v.ac?0:1);break;
            case HEAT:send(ClimatePort.HEAT,v.heat?0:1);break;
            case SYNC:send(ClimatePort.SYNC,v.sync?1:2);break;
            case AIR:send(ClimatePort.AIR,v.air==1?1:0);break;
            case DRIVER_HEAT:seat(0,true);break;
            case DRIVER_VENT:seat(0,false);break;
            case PASSENGER_HEAT:seat(1,true);break;
            case PASSENGER_VENT:seat(1,false);break;
            default:
        }
    }
    private void send(int command,int value){if(!live)return;try{car.send(command,value);}catch(Throwable failure){fail("command_"+command);}}
    /** One step at once and more while the finger stays: the four arrows and both fans. 1 is up, 2 is down. */
    private static int command(int what){
        switch(what){
            case FAN_LESS:case FAN_MORE:return ClimatePort.FAN;
            case DRIVER_UP:case DRIVER_DOWN:return ClimatePort.DRIVER_TEMPERATURE;
            case PASSENGER_UP:case PASSENGER_DOWN:return ClimatePort.PASSENGER_TEMPERATURE;
            default:return 0;
        }
    }
    private void step(int what){stepFrom=stepWord(what);stepAt=host.now();send(command(what),what==FAN_MORE||what==DRIVER_UP||what==PASSENGER_UP?1:2);}
    private String stepWord(int what){return v==null?"":command(what)==ClimatePort.FAN?v.fanText():v.temperatureText(command(what)==ClimatePort.DRIVER_TEMPERATURE?0:1);}
    private void stopSteps(){stepping=NOTHING;host.never(repeat);}
    private void seat(int side,boolean heat){
        // The same step twice would be a step too far: one at a time, until the car has said it or two seconds are over.
        if(seatAsked[side]>=0&&host.now()-seatAt[side]<SEAT_MS)return;
        int next=v.seatNext(side,heat);if(next<0)return;
        seatAsked[side]=next;seatAt[side]=host.now();
        try{car.seat(side,next);}catch(Throwable failure){fail("seat");}
    }
    private void pressWheel(){
        if(wheelDown)return;
        // Letting go is arranged before the press: whatever comes after it, the button does not stay down.
        wheelDown=true;host.never(letGo);host.later(letGo,WHEEL_MS);host.click();
        try{car.wheel(true);}catch(Throwable failure){releaseWheel();fail("wheel");}
    }
    private void releaseWheel(){
        if(!wheelDown)return;
        wheelDown=false;host.never(letGo);
        try{car.wheel(false);}catch(Throwable failure){fail("wheel_release");}
    }

    // ---- the picture
    private boolean held(int what){return pressed==what&&inside;}
    private int ink(int color,int what){return held(what)?ClimateGlyphs.faint(color,ClimateGlyphs.PRESSED):color;}
    private void button(Canvas c,int what,float x,float y,int steps,int lit,int color,ClimateGlyphs.Glyph picture){
        ClimateGlyphs.plate(c,paint,x,y,120,85,corner,held(what)?ClimateGlyphs.PLATE_PRESSED:ClimateGlyphs.PLATE);
        ClimateGlyphs.marks(c,paint,x+60,y+10,steps,lit,color,ClimateGlyphs.UNLIT,24,5,8,56);
        if(picture!=null)picture.draw(c,paint,ink(ClimateGlyphs.ICON,what));
    }
    private void word(Canvas c,int what,String text,float x,float size,int steps,int lit,int color){
        if(steps>0)ClimateGlyphs.marks(c,paint,x,649,steps,lit,color,ClimateGlyphs.UNLIT,24,5,6,38);
        ClimateGlyphs.text(c,paint,text,x,679,size,ink(ClimateGlyphs.INK,what),Paint.Align.CENTER);
    }
    private void temperature(Canvas c,int side){
        boolean faint=v.temperatureFaint(side);float share=faint?ClimateGlyphs.OFF:1;
        (side==0?up0:up1).draw(c,paint,ClimateGlyphs.faint(ink(ClimateGlyphs.UP,side==0?DRIVER_UP:PASSENGER_UP),share));
        (side==0?down0:down1).draw(c,paint,ClimateGlyphs.faint(ink(ClimateGlyphs.DOWN,side==0?DRIVER_DOWN:PASSENGER_DOWN),share));
        ClimateGlyphs.text(c,paint,v.temperatureText(side),side==0?604:1318,number,48,ClimateGlyphs.faint(ClimateGlyphs.INK,share),Paint.Align.CENTER);
    }
    /** The seat and the air in front of it have shades and cut edges: drawn once for a direction, then only copied. */
    private void seatPicture(Canvas c){
        int shown=v.power||v.smart?v.outlet:0;
        if(seatPicture==null||seatPictureOutlet!=shown){
            Bitmap b=Bitmap.createBitmap(PIC_W,PIC_H,Bitmap.Config.ARGB_8888);Canvas on=new Canvas(b);
            on.translate(-PIC_X,-PIC_Y);new ClimateGlyphs.Wind(shown).draw(on,paint);new ClimateGlyphs.BigSeat(948,233).draw(on,paint);
            seatPicture=b;seatPictureOutlet=shown;
        }
        paint.setShader(null);paint.setColor(0xffffffff);c.drawBitmap(seatPicture,PIC_X,PIC_Y+picture,paint);
    }
    public void draw(Canvas c){
        if(strip){paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(0xff000000);c.drawRect(0,90,1920,720,paint);}
        else c.drawColor(0xff000000);
        if(v==null)return;
        String outside=v.outsideText();
        if(outside!=null){
            ClimateGlyphs.text(c,paint,"OUTSIDE",131,outsideY,30,ClimateGlyphs.INK,Paint.Align.LEFT);
            ClimateGlyphs.text(c,paint,outside,131+paint.measureText("OUTSIDE")+14,outsideY,30,ClimateGlyphs.INK,Paint.Align.LEFT);
        }
        ClimateGlyphs.plate(c,paint,738,fanY-44.5f,446,89,44.5f,ClimateGlyphs.PLATE);
        fanSmall.draw(c,paint,ink(FAN,FAN_LESS));fanBig.draw(c,paint,ink(FAN,FAN_MORE));
        ClimateGlyphs.text(c,paint,v.fanText(),961,fanY-.5f,60,ClimateGlyphs.INK,Paint.Align.CENTER);
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);
        if(!strip){paint.setColor(ink(ClimateGlyphs.INK,MENU));for(int i=0;i<3;i++)c.drawRect(1824,76.5f+i*9.5f,1854,79.1f+i*9.5f,paint);}
        paint.setColor(LINE);c.drawRect(505,lineTop,506,lineBottom,paint);c.drawRect(1414,lineTop,1415,lineBottom,paint);
        paint.setColor(FLOOR);c.drawRect(20,620,1900,622,paint);
        temperature(c,0);temperature(c,1);
        seatPicture(c);
        if(v.wheelThere)button(c,WHEEL,192,244,1,v.wheelOn?1:0,ClimateGlyphs.HEAT,wheel);
        for(int side=0;side<2;side++){
            float x=side==0?192:1607;
            if(v.seatHeats(side))button(c,side==0?DRIVER_HEAT:PASSENGER_HEAT,x,359,v.seatSteps(side),v.seatLevel(side,true),ClimateGlyphs.HEAT,seats[side*2]);
            if(v.seatVents(side))button(c,side==0?DRIVER_VENT:PASSENGER_VENT,x,474,v.seatSteps(side),v.seatLevel(side,false),ClimateGlyphs.COOL,seats[side*2+1]);
        }
        ClimateGlyphs.plate(c,paint,20,638,122,74,corner,held(BACK)?ClimateGlyphs.PLATE_PRESSED:ClimateGlyphs.PLATE);wayBack.draw(c,paint,ink(ClimateGlyphs.INK,BACK));
        word(c,AUTO,"AUTO",282,32,3,v.autoLevel(),ClimateGlyphs.COOL);
        word(c,OFF,"OFF",554,30,0,0,0);
        if(v.zoneAndHeat)word(c,DRIVER_ONLY,"DRIVER ONLY",882,32,1,v.driverOnly?1:0,ClimateGlyphs.COOL);
        if(outlet==null||outletShown!=v.outlet){outletShown=v.outlet;outlet=ClimateGlyphs.vent(v.outlet,1154,628,1);}
        outlet.draw(c,paint,ink(ClimateGlyphs.INK,DIRECTION));
        word(c,AC,"A/C",1421,32,1,v.ac?1:0,ClimateGlyphs.COOL);
        if(v.zoneAndHeat)word(c,HEAT,"HEAT",1594,32,1,v.heat?1:0,ClimateGlyphs.HEAT);
        word(c,SYNC,"SYNC",1768,32,1,v.sync?1:0,ClimateGlyphs.SYNC);
    }
    /** The button of the air cleaning: drawn by itself, because its arrows turn once a second while the car cleans. */
    public void drawAir(Canvas c,float turned){
        if(v==null||!v.airShown())return;
        button(c,AIR,1607,244,1,v.airOn()?1:0,ClimateGlyphs.COOL,null);
        air.draw(c,paint,ink(v.airInk(),AIR),held(AIR)?0xff0e1113:PLATE,v.airTurns()?turned:0,v.airRinged());
    }
    /** Over everything else while a direction is chosen. */
    public void drawChooser(Canvas c){
        if(!chooser||v==null)return;
        paint.setShader(null);paint.setStyle(Paint.Style.FILL);paint.setColor(0xcc000000);c.drawRect(0,strip?90:0,1920,720,paint);
        ClimateGlyphs.plate(c,paint,CELL_X,CELL_Y,CELL_W*OUTLETS.length,CELL_H,corner,PLATE);
        for(int i=0;i<OUTLETS.length;i++)directions[i].draw(c,paint,ink(OUTLETS[i]==v.outlet?CHOSEN:ClimateGlyphs.INK,CELL+i));
    }
}
