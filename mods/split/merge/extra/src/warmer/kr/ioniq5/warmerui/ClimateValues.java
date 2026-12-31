/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import java.util.Locale;
import kr.blackr.split.core.SeatCycle;

/**
 * One reading of the stock climate manager and what the climate screen says about it. The rules are the ones of the stock
 * page (NewClimateControl); nothing here is guessed or remembered from an earlier reading.
 */
public final class ClimateValues {
    /** The stock page stays: the wheel is on the right, the workshop's display is on, the car has no such page. */
    public boolean stay;
    /** DRIVER ONLY and HEAT are there. */
    public boolean zoneAndHeat=true;
    public boolean power,smart,driverOnly,ac,heat,sync,airThere,celsius=true,levelsUp,wheelThere,wheelOn;
    /** As the car numbers them. autoStep: 2 is the strongest, 4 the weakest; air: 1 off, 2 on; airSign and airColour: see ClimateGlyphs.airSigned. */
    public int fan,outlet,autoStep,air,airSign,airColour,outsideRaw=255;
    /** 0 is the driver, 1 the passenger. */
    public final int[] seatOption=new int[2],seatState=new int[2];
    public final float[] temperature=new float[2];public final boolean[] noTemperature=new boolean[2];
    public float outside=-40;

    /** Lit marks of AUTO, of three. */
    public int autoLevel(){return autoStep>=2&&autoStep<=4?5-autoStep:0;}
    public String fanText(){
        if(!power&&!smart)return "OFF";
        return fan>=2&&fan<=9?Integer.toString(fan-1):fan==10?"AUTO":smart&&fan==0?"0":"OFF";
    }
    /** Without the degree sign, as the real page writes it. */
    public String temperatureText(int side){
        if(noTemperature[side])return "OFF";
        float t=temperature[side];
        if(Float.isNaN(t)||Float.isInfinite(t))return "OFF";
        // DATC says 14.5 C or 57 F for LO and 141 C or 310 F for HI.
        if(celsius)return t<15?"LO":t>32.5f?"HI":String.format(Locale.US,"%.1f",t);
        return t<58?"LO":t>95?"HI":Integer.toString(Math.round(t));
    }
    /** Null while the car does not know it. */
    public String outsideText(){
        int floor=(int)Math.floor(outside);
        return outsideRaw==255||floor==-40?null:floor+(celsius?"°C":"°F");
    }
    public boolean temperatureFaint(int side){return !power||side==1&&driverOnly;}
    private boolean twoSteps(int side){int o=seatOption[side];return o==1||o==3||o==5;}
    public boolean seatHeats(int side){int o=seatOption[side];return o==1||o==2||o==5||o==6;}
    public boolean seatVents(int side){int o=seatOption[side];return o>=3&&o<=6;}
    public int seatSteps(int side){return twoSteps(side)?2:3;}
    public int seatLevel(int side,boolean heat){return SeatCycle.displayedLevel(seatOption[side],heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,seatState[side]);}
    /** What a press on a seat button asks for, -1 for nothing. */
    public int seatNext(int side,boolean heat){return SeatCycle.next(seatOption[side],heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,seatState[side],true,levelsUp);}
    public boolean airShown(){return airThere&&(air==1||air==2);}
    public boolean airOn(){return air==2;}
    /** The car shows a sign for the air inside (also while it does not clean). */
    public boolean airSigned(){return kr.blackr.split.climate.ClimateGlyphs.airSigned(airSign);}
    /** Arrows around the trees: as the sign says; a car that sends no sign keeps the whole button picture. */
    public boolean airRinged(){return !airSigned()||kr.blackr.split.climate.ClimateGlyphs.airRinged(airSign);}
    /** They turn as the sign says. Without a sign only on and off are known: they turn while it is on. */
    public boolean airTurns(){return airSigned()?kr.blackr.split.climate.ClimateGlyphs.airTurning(airSign):airOn();}
    /** The car's word for the air inside, in the colours of the real ccNC (green too: it is the real one's "good"). No sign: no level is made up. */
    public int airInk(){
        if(airSigned())return kr.blackr.split.climate.ClimateGlyphs.airInk(airSign,airColour);
        return airOn()?0xffd1d1d1:0xffcecece;
    }
    /** Two readings with the same words look the same. */
    public String look(){
        StringBuilder s=new StringBuilder();
        s.append(stay).append(power).append(smart).append(driverOnly).append(ac).append(heat).append(sync).append(airThere).append(wheelThere).append(wheelOn).append(levelsUp);
        s.append(' ').append(fanText()).append(' ').append(outlet).append(' ').append(autoLevel()).append(' ').append(air).append(airTurns()).append(airRinged()).append(airInk()).append(' ').append(outsideText());
        for(int i=0;i<2;i++)s.append(' ').append(temperatureText(i)).append(' ').append(seatOption[i]).append('/').append(seatState[i]);
        return s.toString();
    }
}
