/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;








public final class ClimateWishes {
    /** The way to the car. False: certainly not sent, ask again. */
    public interface Car {
        /** seat: driver, passenger, rear left, rear right. */
        boolean seat(int seat,boolean heat,int target);
        /** One press and its release. */
        boolean wheel();
    }
    /** Without an answer the car's own state is shown again after so long; the split hears of it a little later. */
    public static final long WAIT_MS=2000,FAR_WAIT_MS=2400;
    /** A command without an answer holds a newer wish back only for so long. */
    static final long AGAIN_MS=500;
    private static final int WHEEL=4;

    private static final class Wish {
        /** The wish and the command on its way, -1 for none; what the car said when that was sent, and whether it has said another state since. */
        int value=-1,sent=-1,before;boolean heat,moved;long at,sentAt;
        void mark(int state,long now){sent=value;before=state;moved=false;at=sentAt=now;}
        void drop(){value=sent=-1;}
        void car(int state){
            if(state!=before)moved=true;
            // The state that was there already is an answer only after another one: an older command may still come in between.
            if(sent>=0&&state==sent&&moved){sent=-1;if(value==state)value=-1;}
        }
    }
    private final boolean far;private final Wish[] wishes={new Wish(),new Wish(),new Wish(),new Wish(),new Wish()};
    private int[] car;
    /** far: in the split. A wish is handed on at once there, the climate program sends it. */
    public ClimateWishes(boolean far){this.far=far;}

    private int state(int i){return i==WHEEL?car[5]:i<2?car[2+i]:car[8+i];}
    private int option(int seat){return seat<2?car[seat]:car[7]==1?car[6+seat]:0;}
    private int seen(int i){return wishes[i].value>=0?wishes[i].value:state(i);}
    private void late(long now){for(Wish w:wishes)if(w.value>=0&&(now<w.at||now-w.at>=(far?FAR_WAIT_MS:WAIT_MS)))w.drop();}

    /** What the car says now; null: nothing is known. */
    public synchronized void car(int[] state,long now){
        car=state!=null&&state.length==12?state.clone():null;
        if(car!=null)for(int i=0;i<wishes.length;i++)wishes[i].car(state(i));
        late(now);
    }
    /** The car's state with the wishes over it, or null. */
    public synchronized int[] shown(long now){
        late(now);if(car==null)return null;
        int[] all=car.clone();
        for(int i=0;i<wishes.length;i++)if(wishes[i].value>=0)all[i==WHEEL?5:i<2?2+i:8+i]=wishes[i].value;
        return all;
    }
    public synchronized boolean pending(long now){late(now);for(Wish w:wishes)if(w.value>=0)return true;return false;}

    /**
     * A press, counted from what is shown. action: 1..8 heat and ventilation of the four seats in turn, 9 the wheel.
     * Returns the command for the split's bridge (the action, and above it the state wished for), 0 when there is no such thing.
     */
    public synchronized int press(int action,long now){
        late(now);if(car==null||action<1||action>9)return 0;
        if(action==9){
            if(car[4]!=1)return 0;
            int next=seen(WHEEL)==1?0:1;wish(WHEEL,next,true,now);return action|(next+1)<<8;
        }
        int seat=(action-1)/2;boolean heat=action%2==1;
        int next=SeatCycle.next(option(seat),heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,seen(seat),true,car[6]==1);
        if(next<0)return 0;
        wish(seat,next,heat,now);return action|next<<8;
    }
    /** The same from the split's bridge. Only what the seat has. */
    public synchronized void want(int command,long now){
        int action=command&255,target=command>>8;if(car==null)return;
        if(action==9){if(car[4]==1&&(target==1||target==2))wish(WHEEL,target-1,true,now);return;}
        if(action<1||action>8)return;
        int seat=(action-1)/2;boolean heat=action%2==1;
        if(SeatCycle.allowed(option(seat),heat?SeatCycle.Mode.HEAT:SeatCycle.Mode.VENT,target))wish(seat,target,heat,now);
    }
    private void wish(int i,int value,boolean heat,long now){Wish w=wishes[i];w.value=value;w.heat=heat;w.at=now;if(far)w.mark(state(i),now);}
    /** The popup's own finger pressed the wheel's button and the car hears it: the other state is to come. */
    public synchronized void wheelPressed(long now){if(car!=null){wish(WHEEL,seen(WHEEL)==1?0:1,true,now);wishes[WHEEL].mark(state(WHEEL),now);}}

    public synchronized boolean wheelPending(long now){late(now);return wishes[WHEEL].value>=0||wishes[WHEEL].sent>=0;}

    public synchronized boolean wants(int command,long now){
        late(now);int action=command&255;Wish w=wishes[action==9?WHEEL:(action-1)/2];
        return w.value>=0&&w.value==(command>>8)-(action==9?1:0);
    }

    /** After a press and after every word of the car. */
    public synchronized void send(long now,Car to){
        late(now);if(car==null)return;
        for(int i=0;i<wishes.length;i++){
            Wish w=wishes[i];if(w.value<0||w.value==w.sent)continue;
            // The wheel's button only turns over: a second press before the answer to the first would be a guess.
            if(w.sent>=0&&(i==WHEEL||now-w.sentAt<AGAIN_MS))continue;
            if(w.sent<0&&w.value==state(i)){w.drop();continue;}
            if(i==WHEEL?to.wheel():to.seat(i,w.heat,w.value))w.mark(state(i),now);
        }
    }
    /** The popup closes: what a seat still waits for goes out now. */
    public synchronized void sendLast(long now,Car to){for(int i=0;i<WHEEL;i++)wishes[i].sentAt=Math.min(wishes[i].sentAt,now-AGAIN_MS);send(now,to);}
}
