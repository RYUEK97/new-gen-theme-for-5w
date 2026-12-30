/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import java.util.ArrayList;






final class CcncShape {
    private CcncShape(){}
    /** By day and by night the same. */
    static final int CARD=0xff263140,LINE=0xff37414f,WINDOW=0xff1c242f,WINDOW_LINE=0xff2e353f,TEXT=0xffd1d1d1,FAINT=0xff8a96a5,
            DIVIDER=0x1fffffff,DOT=0xff9ca9ba,BUTTON=0xff0f7799,REST=0xff2f3846,REJECT=0xffa2324a,PERSON=0xff788ca1,
            PERSON_INK=0xff10151c,TREE=0xff0fbeff;
    static final int CORNER=16,BUTTON_CORNER=10,SHADOW=7;
    static final long STAY_MS=5000,PHONE_STAY_MS=3000;
    /** Where a card stands. In each place the newest lies on the others, two at most. */
    static final int BAND=0,SIDE=1,CENTRE=2;
    static final int BAND_HEIGHT=88,WIDTH=456,TOP=94,BOTTOM=614,RIGHT=1904,CALL_RIGHT=1408;
    static final int[] CALL={512,142,CALL_RIGHT,578};

    enum Form { BAND, BIG, SMALL }
    /** What a big card shows between the i and its text. */
    enum Picture { NONE, WASHER, TREES, BADGE }

    // --- what the split says at each scan (UI thread)
    /** The split card's own box on the screen while it is up, else null: a card covers it exactly. */
    private static int[] widget;
    /** The whole map with a route: its turn boxes stand at the right end, so that only the small card is used. */
    private static boolean route;
    static void scene(int[] card,boolean guiding){widget=card;route=guiding;}

    // --- the cards that are up
    private static final ArrayList<ArrayList<BluetoothConnectionNotice.Place>> UP=new ArrayList<ArrayList<BluetoothConnectionNotice.Place>>();
    static{for(int i=0;i<3;i++)UP.add(new ArrayList<BluetoothConnectionNotice.Place>());}
    static final int MOST=2;
    /** A card comes to its place, over the one that is there; the oldest of two leaves. */
    static void enter(BluetoothConnectionNotice.Place place,int spot){
        quit(place);
        ArrayList<BluetoothConnectionNotice.Place> here=UP.get(spot);
        for(int i=0;i<here.size() && here.size()>=MOST;)if(!here.get(i).leave())i++;
        here.add(place);
    }
    static void quit(BluetoothConnectionNotice.Place place){for(ArrayList<BluetoothConnectionNotice.Place> here:UP)here.remove(place);}
    static ArrayList<BluetoothConnectionNotice.Place> all(){
        ArrayList<BluetoothConnectionNotice.Place> all=new ArrayList<BluetoothConnectionNotice.Place>();
        for(ArrayList<BluetoothConnectionNotice.Place> here:UP)all.addAll(here);
        return all;
    }
    static boolean up(int spot){return !UP.get(spot).isEmpty();}

    // --- places
    /** The right end: 1828 beside the climate bar (rail 76). */
    static int[] big(int rail){
        int[] b=widget!=null?widget.clone():new int[]{RIGHT-rail-WIDTH,TOP,RIGHT-rail,BOTTOM};
        return beside(b);
    }
    static int[] small(int rail,int height){
        int right=widget!=null?widget[2]:RIGHT-rail,bottom=widget!=null?widget[3]:BOTTOM;
        return beside(new int[]{right-WIDTH,bottom-height,right,bottom});
    }
    /** The ringing call lies above a card of the right end. One that comes later must not lie on its buttons. */
    private static int[] beside(int[] box){
        if(up(CENTRE))box[0]=Math.max(box[0],CALL_RIGHT+SHADOW+1);
        return box;
    }
    /** The voice answer: the big card's box. The navigation is told of it (RightSide) and takes its turn boxes out from under it. */
    static int[] answer(int rail){return big(rail);}
    /** Over the split card not rounder than it: its corners would look out. */
    static int corner(boolean rounded,boolean overWidget){
        return !rounded?0:overWidget && widget!=null?Math.min(CORNER,UiColors.widgetCorner(widget[2]-widget[0]<500)):CORNER;
    }

    // --- text
    interface Measure { float width(String text,float size); }
    /** Lines of at most this width, broken at spaces; what does not fit into the last one ends with "…". */
    static String[] lines(String text,float size,float width,int most,Measure measure){
        ArrayList<String> out=new ArrayList<String>();
        for(String part:text.trim().split("\n")){
            String line="";
            for(String word:part.trim().split(" +")){
                String longer=line.isEmpty()?word:line+" "+word;
                if(measure.width(longer,size)<=width){line=longer;continue;}
                if(!line.isEmpty())out.add(line);
                // A word that is wider than a whole line is broken anywhere.
                while(measure.width(word,size)>width && word.length()>1){
                    int n=word.length()-1;while(n>1 && measure.width(word.substring(0,n),size)>width)n--;
                    out.add(word.substring(0,n));word=word.substring(n);
                }
                line=word;
            }
            out.add(line);
        }
        if(out.size()>most){
            StringBuilder rest=new StringBuilder(out.get(most-1));for(int i=most;i<out.size();i++)rest.append(' ').append(out.get(i));
            while(out.size()>=most)out.remove(out.size()-1);
            out.add(cut(rest.toString(),size,width,measure));
        }
        return out.toArray(new String[out.size()]);
    }
    /** One line, with "…" at its end when it is too long. */
    static String cut(String text,float size,float width,Measure measure){
        if(measure.width(text,size)<=width)return text;
        int n=text.length();while(n>1 && measure.width(text.substring(0,n).trim()+"…",size)>width)n--;
        return text.substring(0,n).trim()+"…";
    }
    static final String CARPLAY="Apple CarPlay가 연결되었습니다.",AUTO="Android Auto가 연결되었습니다.";
    static final String GO="Apple CarPlay로 이동";
    /** The stock sentence, the device's name on a line of its own. */
    static String words(StockNoticeKind kind,String text){
        if(kind==StockNoticeKind.BLUETOOTH){
            String flat=text.replace('\n',' ').trim(),device=device(flat);
            return device==null?text:device+"\n"+flat.substring(device.length()).trim();
        }
        // These two carry only the name (StockNoticeKind.body), or the whole sentence when the stock said no name.
        if(kind==StockNoticeKind.CARPLAY_CONNECTED && !text.contains("연결"))return text+"\n"+CARPLAY;
        if(kind==StockNoticeKind.ANDROID_AUTO_CONNECTED && !text.contains("연결"))return text+"\n"+AUTO;
        return text;
    }
    private static String device(String flat){
        if(flat.startsWith("블루투스") || flat.startsWith("핸즈프리"))return null;   // the stock named no device
        int cut=-1;
        for(String after:new String[]{" 핸즈프리"," 블루투스"," 연결"}){cut=flat.indexOf(after);if(cut>=0)break;}
        return cut>0 && cut<=60?flat.substring(0,cut).trim():null;
    }

    // --- one notice, laid out
    static final class Plan {
        Form form;Picture picture=Picture.NONE;
        /** The colour of the picture, where it has one of its own (the trees). */
        int tint=TREE;
        int spot,corner;
        /** On the screen. */
        int[] box;
        String title,button;
        String[] lines;
        float size;
        int step;
        /** The side of the CarPlay / Android Auto sign's square: their pictures are cut differently, and ccNC's signs are 114 and 97 high. */
        int badge=114;
        long stay=STAY_MS;
        /** A touch closes it. */
        boolean closes=true;
        int width(){return box[2]-box[0];}
        int height(){return box[3]-box[1];}
        /** How much higher than the usual 520 a big card is: over the split card of the other screens. */
        int spare(){return Math.max(0,height()-(BOTTOM-TOP));}
    }
    /** kind null: air says whether it is one of the air notices or one of the Bluetooth ones of the older way. */
    static Plan plan(StockNoticeKind kind,boolean air,String message,String button,int rail,boolean rounded,Measure m){
        String text=kind==null?message:words(kind,message);
        Picture picture=Picture.NONE;Form form=Form.BAND;String title=null;
        if(kind==null){if(air){form=Form.BIG;if(text.contains("셔액 냄새"))picture=Picture.WASHER;}}
        else switch(kind){
            case CARPLAY_CONNECTED:case ANDROID_AUTO_CONNECTED:form=Form.BIG;picture=Picture.BADGE;break;
            case ANDROID_AUTO_OSD:if(text.contains(AUTO)){form=Form.BIG;picture=Picture.BADGE;}break;
            case SMART_VENT:form=Form.BIG;break;
            case CARPLAY_VR_GUIDE:case VOICE_GUIDE:form=Form.SMALL;break;
            case DRIVER_MEMORY:form=Form.SMALL;title=StockNoticeKind.heading(kind);break;
            case PHONE:case PHONE_ENDED:case PHONE_MOVED:case PHONE_PRIVACY:case BUILTIN_CAM:title=StockNoticeKind.heading(kind);break;
            default:
        }
        Plan p=lay(form,picture,title,text,button,rail,rounded,m);
        if(kind==StockNoticeKind.ANDROID_AUTO_CONNECTED || kind==StockNoticeKind.ANDROID_AUTO_OSD)p.badge=128;
        if(kind!=null && kind.phone()){p.stay=PHONE_STAY_MS;p.closes=false;}
        return p;
    }
    static Plan cleaning(String text,int rail,boolean rounded,Measure m){return cleaning(text,0,rail,rounded,m);}
    /** step: the car's colour for the air inside at this moment; the trees of the real card have it (osd_ic_ss_aircleaner_top_<colour>). */
    static Plan cleaning(String text,int step,int rail,boolean rounded,Measure m){Plan p=lay(Form.BIG,Picture.TREES,null,text,null,rail,rounded,m);p.tint=tree(step);return p;}
    /**
     * The colours of the real ccNC pictures for the numbers of the car's climate controller: 1 white, 2 blue, 3 green, 4 orange,
     * 5 red, 6 yellow, 14 grey (the same table as ClimateGlyphs.airColour of the app). The car names none: white, which says no level.
     */
    static int tree(int step){
        switch(step){case 2:return TREE;case 3:return 0xff38ff74;case 4:return 0xfffd9b5a;case 5:return 0xffff5959;case 6:return 0xfff6ee1e;case 14:return 0xff666666;default:return 0xffd1d1d1;}
    }

    /** The band's text may come as near to the edges as this. */
    static final int BAND_EDGE=74,ICON=64,ICON_GAP=8;
    static final int BUTTON_TOP=168,SMALL_BUTTON=88;
    private static Plan lay(Form form,Picture picture,String title,String text,String button,int rail,boolean rounded,Measure m){
        Plan p=new Plan();
        if(form==Form.BIG && widget==null && route){form=Form.SMALL;picture=Picture.NONE;}
        p.form=form;p.picture=picture;p.title=title;p.button=button;
        if(form==Form.BAND){
            p.spot=BAND;p.box=new int[]{0,0,1920,BAND_HEIGHT};p.button=null;
            float width=title!=null?1360-512:1920-2*BAND_EDGE-ICON-ICON_GAP;
            p.size=32;p.step=28;p.lines=lines(text,32,width,9,m);
            if(p.lines.length>1){p.size=28;p.lines=lines(text,28,width,9,m);}
            if(p.lines.length>2){p.size=26;p.step=26;p.lines=lines(text,26,width,2,m);}
            return p;
        }
        p.spot=SIDE;
        if(form==Form.SMALL){
            p.size=28;p.step=36;
            int width=small(rail,110)[2]-small(rail,110)[0];
            p.lines=lines(text,28,width-144,button!=null?3:8,m);
            int n=p.lines.length,height=title!=null?105+36*n+28:n==1?110:n==2?132:n==3?168:36*n+36;
            if(button!=null)height=BUTTON_TOP+SMALL_BUTTON;
            p.box=small(rail,height);
        }else{
            p.box=big(rail);
            // Our letters are not quite as wide as ccNC's: with these widths a line ends at the same word as there.
            float width=Math.min(picture==Picture.NONE?384:picture==Picture.BADGE?388:396,p.width()-32);
            p.size=picture==Picture.NONE?32:28;p.step=picture==Picture.NONE?40:36;
            p.lines=lines(text,p.size,width,picture==Picture.NONE?8:picture==Picture.BADGE?3:4,m);
        }
        p.corner=corner(rounded,form==Form.BIG);
        return p;
    }

    // --- motion
    /** {x1,y1,x2,y2} of the speed curves. */
    static final float[] COME={.95f,.05f,.795f,.035f},APPEAR={.77f,0f,.175f,1f},GO_AWAY={.19f,1f,.22f,1f},OPEN={1f,0f,0f,1f};
    static final int COME_MS=250,OPEN_MS=400,AWAY_MS=167,FROM_ABOVE=100,FROM_RIGHT=472;
    static final float OPEN_SCALE=1.07f;
    /** The curve's height at this part of the time, both 0..1. */
    static float curve(float[] c,float part){
        if(part<=0f)return 0f;
        if(part>=1f)return 1f;
        float low=0f,high=1f,t=part;
        for(int i=0;i<24;i++){t=(low+high)/2f;if(at(c[0],c[2],t)<part)low=t;else high=t;}
        return at(c[1],c[3],t);
    }
    private static float at(float a,float b,float t){float u=1f-t;return 3f*u*u*t*a+3f*u*t*t*b+t*t*t;}
}
