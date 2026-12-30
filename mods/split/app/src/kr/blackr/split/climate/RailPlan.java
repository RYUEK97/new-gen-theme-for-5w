/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.climate;








public final class RailPlan {
    /** The bar's height over the map: down to the navigation's own bar (NaviLook.BAR). */
    public static final int MAP=630;
    /** The least a key takes of a finger. */
    public static final int TOUCH=60;
    /** Free at the top and at the bottom at least. */
    public static final int EDGE=8;
    /** Two bars stand from the top; their neighbours are never further apart than this. */
    public static final int FAR=40;

    public static final class Shape {
        /** Heights: the word above a temperature (0: none), the temperature, the seat, its arrows and its number, the fan's. */
        public final int title,temp,seat,arrow,value,fanArrow,fanValue;
        /** How large the seats and the wheel are drawn, of their usual size: a little smaller where everything is on one bar. */
        public final float sign;
        private final int fan,word,picture,seatAbove,seatBelow;
        Shape(int title,int temp,int seat,int arrow,int value,int fan,int fanArrow,int fanValue,int word,int picture,float sign){
            this.sign=sign;seatAbove=5+Math.round(19*sign);seatBelow=Math.round(23*sign)-1;
            this.title=title;this.temp=temp;this.seat=seat;this.arrow=arrow;this.value=value;this.fan=fan;this.fanArrow=fanArrow;this.fanValue=fanValue;this.word=word;this.picture=picture;
        }
        boolean slot(String id){return id.equals("temperature")||id.equals("passenger");}
        /** The height of a key, for the two seats without the distance between temperature and seat. */
        public int cell(String id){
            if(slot(id))return title+temp+seat;
            if(id.equals("fan"))return fan;
            if(id.equals("auto")||id.equals("ac")||id.equals("heater")||id.equals("sync")||id.equals("wam"))return word;
            return picture;
        }
        /** {from the key's top to the first thing one sees, from the last one to its bottom}. */
        int[] free(String id){return free(id,MIRROR);}
        int[] free(String id,int order){
            if(slot(id))return seatFirst(id,order)?new int[]{title>0?3:seat/2-seatAbove,temp/2-sign()-ARROW_DOWN}
                    :new int[]{title>0?3:temp/2-sign()+ARROW_UP,seat/2-seatBelow};
            if(id.equals("fan"))return new int[]{fan/2-(fanValue/2+fanArrow/2+5),fan/2-(fanValue/2+fanArrow/2+5)};
            int half=cell(id)/2;
            if(id.equals("wheel"))return new int[]{half-seatAbove,half-seatBelow};
            if(id.equals("outlet"))return new int[]{half-22,half-22};
            if(id.equals("front")||id.equals("rear"))return new int[]{3,half*2-44};
            if(id.equals("media"))return new int[]{half-17,half-17};
            if(id.equals("apps"))return new int[]{half-16,half-16};
            if(id.equals("intake")||id.equals("air"))return new int[]{half-15,half-18};
            return new int[]{half-WORD_ABOVE,half-WORD_BELOW};
        }
        /** From the middle of a temperature to the end of its arrows. */
        int sign(){return value/2+arrow/2+5;}

        int within(String id){return within(id,MIRROR);}
        int within(String id,int order){return temp/2-sign()+seat/2-(seatFirst(id,order)?seatBelow-ARROW_UP:seatAbove+ARROW_DOWN);}
    }
    // What one sees of a word with its mark, from the key's middle.
    static final int WORD_ABOVE=10,WORD_BELOW=12;
    /** How far below the middle of their places the two arrows of a temperature are drawn (measured on the screen: 9 above the number, 2 below). */
    public static final int ARROW_UP=3,ARROW_DOWN=4;




    public static final int MIRROR=0,TEMP_FIRST=1,SEAT_FIRST=2;
    public static int order(String stored){return "temp".equals(stored)?TEMP_FIRST:"seat".equals(stored)?SEAT_FIRST:MIRROR;}
    /** id: "temperature" (the driver's key) or "passenger". */
    public static boolean seatFirst(String id,int order){return order==SEAT_FIRST || order!=TEMP_FIRST && id.equals("passenger");}
    public static final Shape DENSE=new Shape(0,61,60,14,23,61,14,25,60,60,.9f),ROOMY=new Shape(22,70,64,18,26,76,20,30,64,64,1f);

    public static final class Result {
        public Shape shape;
        /** Free above the first key. */
        public int top;
        /** Free between the driver's temperature and seat, and between the passenger's. */
        public int inner,innerOther;
        /** What one sees stands this far apart (less where two keys alone are further apart already). */
        public int apart;
        /** MIRROR, TEMP_FIRST or SEAT_FIRST, as asked. */
        public int order;
        /** Each key's height, and the free height after each key but the last. */
        public int[] heights,gaps;
        public int bottom(){int y=top;for(int h:heights)y+=h;for(int g:gaps)y+=g;return y;}
    }
    private RailPlan(){}
    /** Whether one bar of this height has room for these keys, each a finger high. */
    public static boolean fits(String[] ids,int height){return need(ids,DENSE,0,MIRROR)<=height-2*EDGE;}

    private static int need(String[] ids,Shape shape,int apart,int order){
        int all=0;
        for(int i=0;i<ids.length;i++){
            all+=shape.cell(ids[i]);
            if(shape.slot(ids[i]))all+=Math.max(0,apart-shape.within(ids[i],order));
            if(i>0)all+=Math.max(0,apart-shape.free(ids[i-1],order)[1]-shape.free(ids[i],order)[0]);
        }
        return all;
    }
    /**
     * ids: the keys of this bar from the top. height: the bar's. part: one of two bars, which stands from the top.
     * The larger keys when they fit with what one sees at least 16 apart; else the small ones, as far apart as the height gives.
     */
    public static Result of(String[] ids,int height,boolean part){return of(ids,height,part,MIRROR);}
    /** order: MIRROR, TEMP_FIRST or SEAT_FIRST. The same rules for each. */
    public static Result of(String[] ids,int height,boolean part,int order){
        int room=height-2*EDGE;Result r=new Result();
        r.shape=need(ids,ROOMY,16,order)<=room?ROOMY:DENSE;
        int apart=part?FAR:60;
        while(apart>0 && need(ids,r.shape,apart,order)>room)apart--;
        r.apart=apart;r.order=order;r.inner=Math.max(0,apart-r.shape.within("temperature",order));r.innerOther=Math.max(0,apart-r.shape.within("passenger",order));
        r.heights=new int[ids.length];r.gaps=new int[Math.max(0,ids.length-1)];
        for(int i=0;i<ids.length;i++){
            r.heights[i]=r.shape.cell(ids[i])+(ids[i].equals("temperature")?r.inner:ids[i].equals("passenger")?r.innerOther:0);
            if(i>0)r.gaps[i-1]=Math.max(0,apart-r.shape.free(ids[i-1],order)[1]-r.shape.free(ids[i],order)[0]);
        }
        int all=need(ids,r.shape,apart,order);
        // One bar: what one sees is as far from the top as from the bottom.
        int lean=ids.length==0?0:(r.shape.free(ids[ids.length-1],order)[1]-r.shape.free(ids[0],order)[0])/2;
        r.top=part?EDGE+4:Math.max(EDGE,Math.min(EDGE+room-all,EDGE+(room-all)/2+lean));
        return r;
    }
}
