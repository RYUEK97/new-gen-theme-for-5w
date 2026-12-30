/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;








final class HomeTurns {
    static final int NOW=0,NEXT=1,KINDS=2;
    /** Signs that are more than an arrow: the thousands of a direction, the rest its degrees (TurnSigns draws them). */
    static final float END=1000,RING=2000,OVER=3000,BESIDE=4000,TUNNEL=5000,TOLL=6000,IN=7000,OUT=8000,FERRY=9000;
    static final class Turn {
        /** Degrees clockwise from straight ahead; from 1000 a sign (END: the destination, RING + degrees ...); below 0: nothing. */
        final float direction;
        final String number,unit;
        Turn(float direction,String number,String unit){this.direction=direction;this.number=number;this.unit=unit;}
        @Override public boolean equals(Object o){return o instanceof Turn&&((Turn)o).direction==direction&&((Turn)o).number.equals(number)&&((Turn)o).unit.equals(unit);}
        @Override public int hashCode(){return number.hashCode();}
        @Override public String toString(){return direction+" "+number+unit;}
    }
    private HomeTurns(){}
    /** What updateTBTInfo says: the kind of the point, its direction in degrees, how far. Null: there is no turn to show. */
    static Turn now(int kind,float direction,float distance,int error,int unit){
        if(kind==0||error==-1||error==-3||distance<0||distance>=65535||unit(unit)==null)return null;
        int tenths=error==0?Math.round(distance*10):Math.round(distance)*10;
        // Near a plain turn the navigation tells its very degrees. A sign (the flag, a tunnel ...) stays the sign: the destination

        // Near the way off a motorway the kind is 18 and its side is in the degrees (270 to the left, simulated drive to 부산역).
        float sign=kind==18&&direction>=0&&direction<360?OUT+(direction>180?315:direction>0?45:0):direction(kind);
        return new Turn(sign<END&&direction>=0&&direction<360?direction:sign,number(tenths/10,tenths%10),unit(unit));
    }
    /** The one after it: its place in the list (F2, how many, a kind each), and how far it is from the first. */
    static Turn next(byte[] list,int unit,int digit,int whole){
        if(list==null||list.length<4||(list[0]&255)!=0xF2||(list[1]&255)<2||list[3]==0)return null;
        return whole<0||whole>=65535||whole==0&&(digit<=0||digit>9)||unit(unit)==null?null:new Turn(direction(list[3]&255),number(whole,digit),unit(unit));
    }








    static float direction(int kind){
        if(kind>=96&&kind<=107)return RING+(kind-96)*30;
        if(kind>=192&&kind<=203)return RING+(kind-192)*30;
        if(kind>=112&&kind<=120)return END;
        switch(kind){
            case 32:case 66:case 84:case 90:case 144:case 147:case 148:case 173:return 45;
            case 67:return 90;
            case 68:return 135;
            case 69:return 225;
            case 70:return 270;
            case 33:case 71:case 85:case 91:case 145:case 146:case 149:case 174:return 315;
            case 72:case 73:return 180;
            case 3:return END;
            case 81:return BESIDE+45;
            case 82:return BESIDE+315;
            case 86:return OVER;
            case 87:return OVER+45;
            case 88:return OVER+315;
            case 89:return TUNNEL;
            case 160:return IN;
            case 161:return IN+45;
            case 162:return IN+315;
            case 163:return OUT;
            case 164:return OUT+45;
            case 165:return OUT+315;
            case 176:return FERRY;
            case 178:return TOLL;
            default:return 0;
        }
    }
    private static String unit(int unit){return unit==0?"m":unit==1?"km":unit==2?"mi":unit==3?"ft":null;}
    private static String number(int whole,int digit){return digit>0&&digit<10?whole+"."+digit:String.valueOf(whole);}
}
