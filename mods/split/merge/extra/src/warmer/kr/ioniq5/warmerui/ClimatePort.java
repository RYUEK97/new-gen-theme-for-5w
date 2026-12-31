/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.warmerui;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * The climate screen's only way to the car: the getters the stock page shows and the three setters it calls, on the same
 * manager. Every name comes from StockNames and every type is checked before anything is read. No other command is sent.
 */
public final class ClimatePort implements ClimatePage.Car {
    /** setFrontClimateControl as NewClimateControl calls it. */
    public static final int FAN=4,OUTLET=6,AIR=7,AUTO=8,AC=9,SYNC=22,DRIVER_ONLY=24,HEAT=48,PASSENGER_TEMPERATURE=49,DRIVER_TEMPERATURE=50,OFF=51;
    private final Object manager;private final boolean onlyShows;
    private final Method[] flags,numbers,temperatures,front;
    private final Method descending,step,unit,celsius,set,driver,passenger,wheel;
    public ClimatePort(Object manager,StockNames names)throws Exception{
        if(manager==null)throw new IllegalArgumentException("no manager");
        this.manager=manager;onlyShows=names.onlyShows;Class<?> c=manager.getClass();
        String[] page=names.page(),seats=names.front(),setters=names.set();
        if(page.length!=23||seats.length!=7||setters.length!=3)throw new IllegalArgumentException("names");
        flags=getters(c,page,0,10,Boolean.TYPE);numbers=getters(c,page,10,8,Integer.TYPE);temperatures=getters(c,page,18,5,Float.TYPE);
        front=getters(c,seats,0,7,Integer.TYPE);
        descending=method(c,names.descending,Boolean.TYPE);step=method(c,"getAutoStep",Integer.TYPE);
        unit=method(c,"getTempUnit",Integer.TYPE);celsius=method(c,"isUnitCelsius",Boolean.TYPE,Integer.TYPE);
        set=method(c,"setFrontClimateControl",Void.TYPE,Integer.TYPE,Integer.TYPE);
        driver=method(c,setters[0],Void.TYPE,Integer.TYPE);passenger=method(c,setters[1],Void.TYPE,Integer.TYPE);wheel=method(c,setters[2],Void.TYPE,Integer.TYPE);
    }
    private static Method[] getters(Class<?> c,String[] names,int from,int count,Class<?> type)throws Exception{
        Method[] all=new Method[count];for(int i=0;i<count;i++)all[i]=method(c,names[from+i],type);return all;
    }
    static Method method(Class<?> c,String name,Class<?> result,Class<?>... arguments)throws Exception{
        Method m=c.getDeclaredMethod(name,arguments);
        if(m.getReturnType()!=result||Modifier.isStatic(m.getModifiers()))throw new NoSuchMethodException(name);
        m.setAccessible(true);return m;
    }
    private boolean flag(int i)throws Exception{return (Boolean)flags[i].invoke(manager);}
    private int number(int i)throws Exception{return (Integer)numbers[i].invoke(manager);}
    private float temperature(int i)throws Exception{return (Float)temperatures[i].invoke(manager);}
    private int front(int i)throws Exception{return (Integer)front[i].invoke(manager);}

    @Override public ClimateValues read()throws Exception{
        ClimateValues v=new ClimateValues();
        // Five and six more directions belong to other cars; their stock page has a chooser for them.
        int outlets=number(5);
        v.stay=flag(7)||flag(8)||!onlyShows&&!flag(9)||outlets==1||outlets==2;
        if(v.stay)return v;
        v.zoneAndHeat=!onlyShows;
        v.power=flag(0);v.smart=flag(1);v.driverOnly=flag(2);v.ac=flag(3);v.heat=flag(4);v.sync=flag(5);v.airThere=flag(6);
        v.fan=number(0);v.outlet=number(1);v.air=number(2);
        if(v.airThere){v.airSign=number(3);v.airColour=number(4);}
        v.autoStep=(Integer)step.invoke(manager);
        v.celsius=(Boolean)celsius.invoke(manager,unit.invoke(manager));
        v.outsideRaw=number(v.celsius?6:7);v.outside=temperature(0);
        for(int i=0;i<2;i++){v.temperature[i]=temperature(1+i);v.noTemperature[i]=temperature(3+i)==-1f;v.seatOption[i]=front(i);v.seatState[i]=front(2+i);}
        v.wheelThere=front(4)==1&&front(5)==1;v.wheelOn=front(6)==1;
        v.levelsUp=!(Boolean)descending.invoke(manager);
        return v;
    }
    @Override public void send(int command,int value)throws Exception{set.invoke(manager,command,value);}
    @Override public void seat(int side,int state)throws Exception{(side==0?driver:passenger).invoke(manager,state);}
    @Override public void wheel(boolean down)throws Exception{wheel.invoke(manager,down?1:0);}
}
