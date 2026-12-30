/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;





public final class QuickGate {
    private QuickGate(){}
    public static final int WIDTH=1920,HEIGHT=720;
    /** The strip at the top edge that takes the finger. */
    public static final int LEFT=300,RIGHT=1620,DEEP=35;
    /** The stock split card begins here; from here on the strip has to lie over the card. */
    public static final int CARD=1276;
    static final int SLOP=12,FLICK_MS=250,FLICK=60,FAR=240;
    /** After this long without a move the finger belongs to what lies below (a long press there). */
    public static final int HOLD_MS=400;
    /** The middle, where the NEMESIS drawer has its own strip: a finger that rests there stays ours. */
    public static boolean shared(float x){return x>=640 && x<1280;}

    public static final int WAIT=0,PULL=1,OTHER=2;
    /** What a finger that has come this far from its start is doing. */
    public static int way(float dx,float dy){
        if(Math.abs(dx)<SLOP && Math.abs(dy)<SLOP)return WAIT;
        return dy>=SLOP && dy>Math.abs(dx)?PULL:OTHER;
    }
    /** Let go at this height after so long: short and past 60, or slow and past 240. */
    public static boolean opens(long ms,float y){return ms<FLICK_MS?y>FLICK:y>=FAR;}
    /** Let go after going up so far. */
    public static boolean closes(long ms,float up){return ms<FLICK_MS?up>FLICK:up>FAR;}

    /** Screens over which ccNC does not open it either, by the activity in front; null: nothing against it. */
    public static String front(String app,String screen){
        if(app==null)return null;
        if(app.equals("com.daudio.app.dipo") || app.equals("com.google.android.projection.sink"))return "projection";
        if(app.equals("com.mobis.voicehandler"))return "voice";
        if(app.equals("com.hkmc.telematics.service.apps.climate"))return "climate";
        if(app.equals("com.hkmc.system.app.rearcamera"))return "camera";
        if(screen!=null && screen.contains("InCall"))return "call";
        if(app.equals("com.hkmc.system.app.userprofile") || app.equals("com.android.provision") || app.equals("com.mobis.welcome"))return "profile";
        if(app.equals("com.hkmc.telematics.apps"))return "sos";   // safety and security
        if(app.equals("com.hkmc.telematics.apps.valetMode"))return "valet";
        if(app.equals("com.telechips.android.systemupdater"))return "update";
        return null;
    }


    public static final class Windows{
        /** Why the panel must not come, or null. */
        public String blocked;
        /** The NEMESIS drawer is open. */
        public boolean drawer;
    }
    public static Windows windows(String dump){
        Windows found=new Windows();
        if(dump==null || !dump.contains("WINDOW MANAGER")){found.blocked="unknown";return found;}
        String title=null;int type=-1,flags=0;
        for(String line:dump.split("\n")){
            String l=line.trim();
            if(l.startsWith("Window #")){
                int from=l.indexOf('{'),to=l.lastIndexOf('}');title="";type=-1;flags=0;
                if(from>0 && to>from){String[] parts=l.substring(from+1,to).split(" ",3);title=parts.length==3?parts[2]:"";}
            }else if(title!=null && l.startsWith("mAttrs=")){type=number(l," ty=",10);flags=number(l," fl=#",16);}
            else if(title!=null && type>=0 && l.startsWith("mFrame=[")){
                int[] f=frame(l);
                if(title.equals("NemesisDrawer") && (flags&0x10)==0)found.drawer=true;   // it takes touches only while it is open
                String why=f==null?null:against(title,type,flags,f);
                if(why!=null && found.blocked==null)found.blocked=why;
                title=null;
            }
        }
        return found;
    }
    private static String against(String title,int type,int flags,int[] f){
        int w=f[2]-f[0],h=f[3]-f[1];
        if(w<=0 || h<=0 || title.startsWith("Nemesis") || title.startsWith("Ccnc") || title.startsWith("CustomSplit"))return null;
        switch(type){
            case 2:return "popup";                         // a dialog of an app
            case 2011:case 2012:return "keyboard";
            case 2034:return "screen off";
            case 2035:return "camera";
            case 2033:return w>=900 && h>=300?"start":null;    // consent, welcome
            case 2002:case 2003:case 2007:case 2008:case 2010:case 2036:case 2038:case 2040:case 2049:
                // A warning in the middle; small marks at the edges and layers that take no touch do not count.
                return (flags&0x10)==0 && w>=500 && h>=200 && f[0]<960 && f[2]>960 && f[1]<360 && f[3]>200?"popup":null;
            default:return type>=1 && type<=99 && (flags&0x2)!=0?"popup":null;   // it dims what is behind it
        }
    }
    private static int number(String line,String key,int base){
        int at=line.indexOf(key);if(at<0)return base==16?0:-1;
        int end=at+=key.length();while(end<line.length() && Character.digit(line.charAt(end),base)>=0)end++;
        try{return (int)Long.parseLong(line.substring(at,end),base);}catch(NumberFormatException broken){return base==16?0:-1;}
    }
    private static int[] frame(String line){
        String[] p=line.substring("mFrame=[".length()).split("[\\]\\[, ]+");
        if(p.length<4)return null;
        try{return new int[]{Integer.parseInt(p[0]),Integer.parseInt(p[1]),Integer.parseInt(p[2]),Integer.parseInt(p[3])};}
        catch(NumberFormatException broken){return null;}
    }

    /** From the left end of a bar to the value under the finger. */
    public static int value(float x,float left,float width,int least,int most){
        return Math.max(least,Math.min(most,Math.round(least+(x-left)/width*(most-least))));
    }
    public static float part(int value,int least,int most){return most<=least?0:Math.max(0f,Math.min(1f,(value-least)/(float)(most-least)));}


    public static void blur(int[] pixels,int w,int h,int radius){
        int[] other=new int[pixels.length];
        for(int round=0;round<3;round++){row(pixels,other,w,h,radius);row(other,pixels,h,w,radius);}
    }
    /** One round along the rows; the answer lies on its side, so that the second call does the columns. */
    private static void row(int[] in,int[] out,int w,int h,int radius){
        int size=2*radius+1;
        for(int y=0;y<h;y++){
            int r=0,g=0,b=0;
            for(int i=-radius;i<=radius;i++){int p=in[y*w+Math.max(0,Math.min(w-1,i))];r+=p>>16&255;g+=p>>8&255;b+=p&255;}
            for(int x=0;x<w;x++){
                out[x*h+y]=0xff000000|r/size<<16|g/size<<8|b/size;
                int go=in[y*w+Math.max(0,x-radius)],come=in[y*w+Math.min(w-1,x+radius+1)];
                r+=(come>>16&255)-(go>>16&255);g+=(come>>8&255)-(go>>8&255);b+=(come&255)-(go&255);
            }
        }
    }





    public static void cover(int[] pixels,boolean light){
        int cr=0x2e,cg=0x36,cb=0x40,through=light?1:4;
        for(int i=0;i<pixels.length;i++){
            int p=pixels[i];
            pixels[i]=0xff000000|((p>>16&255)*through+cr*6)/10<<16|((p>>8&255)*through+cg*6)/10<<8|((p&255)*through+cb*6)/10;
        }
    }

    /** What stands in the cells, and where: three columns of four; a big card takes two cells. */
    public static final int OFF=0,SPLIT=1,LIGHT=2,VOICE=3,SOUND=4,REAR=5,CARDS=6;
    public static boolean big(int card){return card==LIGHT || card==VOICE || card==SOUND;}
    public static final int CARD_WIDTH=584,SMALL=104,BIG=248;
    /** left, top of every card in this order; null when there is no room left. */
    public static int[][] places(int[] cards){
        int[][] at=new int[cards.length][];int column=0,row=0;
        for(int i=0;i<cards.length;i++){
            int need=big(cards[i])?2:1;
            if(row+need>4){column++;row=0;}
            if(column>2)break;
            at[i]=new int[]{44+column*624,94+row*144};row+=need;
        }
        return at;
    }
}
