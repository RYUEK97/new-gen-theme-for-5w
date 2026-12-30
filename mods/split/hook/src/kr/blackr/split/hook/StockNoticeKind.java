/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

/**
 * Stock notifications that may be moved into the split panel. Each entry names
 * the exact posting package, tag and id observed on NEEV.KOR 260902. Anything
 * else stays on the stock OSD.
 */
enum StockNoticeKind {
    /** DiPO "Apple CarPlay가 연결되었습니다." (NotiManager, carplay_connect_osd). */
    CARPLAY_CONNECTED("com.daudio.app.dipo","carplay_connect_osd",1004,"notice-carplay"),





    ANDROID_AUTO_CONNECTED("unverified.android.auto","android_auto_connect_osd",0,"notice-carplay"),
    /** DiPO plain text OSD such as "USB를 읽고 있습니다." (NotiManager, carplay_osd_default). */
    CARPLAY_STATUS("com.daudio.app.dipo","carplay_osd_default",1000,"notice-carplay"),

    CARPLAY_VR_GUIDE("com.daudio.app.dipo","oemvr_guidance_osd",1006,"notice-carplay"),




    ANDROID_AUTO_OSD("com.google.android.projection.sink","a",-1,"notice-carplay"),

    VOICE_GUIDE("com.mobis.voicehandler","VR",-1,"notice-voice"),
    /** Bluetooth phone text OSD such as "최근 통화 목록을 다운로드할 수 없습니다." (not the incoming call window). */
    PHONE("com.hkmc.bluetooth","PHONE_OSD",1002,"notice-phone"),





    PHONE_ENDED("com.hkmc.bluetooth","CALL_END_OSD",1002,"notice-phone"),
    PHONE_MOVED("com.hkmc.bluetooth","CALL_TRANSFER_OSD",-1,"notice-phone"),
    PHONE_PRIVACY("com.hkmc.bluetooth","PRIVACY_OSD",-1,"notice-phone"),
    /** Climate app "지능형 공기 순환이 시작됩니다." */
    SMART_VENT("com.hkmc.telematics.service.apps.climate","ClimateNotification_SmartVent",15,"notice-smartvent"),
    /** Vehicle settings driver position memory (IMS) messages. */
    DRIVER_MEMORY("com.android.vehiclesettings","SmartIMSService",-1,"notice-ims"), // id differs per message (4472, 2579 seen in the car)
    /** Bluetooth settings connect/disconnect OSD; the id is a resource id that differs per message. */
    BLUETOOTH("com.android.btsettings","BT_SETTINGS_OSD",-1,"notice-bluetooth"),




    BUILTIN_CAM("com.daudio.app.dvrs","DVRS_OSD_TAG",-1,"notice-builtincam"),

    NAVIGATION("com.mnsoft.navi","Java_Layer",731,"notice-navigation");

    static final int ANY_ID=-1;

    static final int MAX_TEXT=160;
    final String packageName,tag,preference;
    final int id;
    StockNoticeKind(String packageName,String tag,int id,String preference){
        this.packageName=packageName;this.tag=tag;this.id=id;this.preference=preference;
    }

    /** One of the phone's text notices: they look alike and stay equally long. */
    boolean phone(){return this==PHONE || this==PHONE_ENDED || this==PHONE_MOVED || this==PHONE_PRIVACY;}

    static StockNoticeKind match(String packageName,Object tag,Object id){
        if(packageName==null || !(tag instanceof String) || !(id instanceof Integer))return null;
        for(StockNoticeKind kind:values())
            if(kind.packageName.equals(packageName) && kind.tag.equals(tag) && (kind.id==ANY_ID || kind.id==(Integer)id))return kind;
        return null;
    }
    static StockNoticeKind forPackage(String packageName){
        if(packageName==null)return null;
        for(StockNoticeKind kind:values())if(kind.packageName.equals(packageName))return kind;
        return null;
    }
    static StockNoticeKind parse(String name){
        if(name==null)return null;
        try{return valueOf(name);}catch(IllegalArgumentException ignored){return null;}
    }

    /**
     * Joins the stock title and text into the card body. Returns null when
     * there is nothing safe to show, so the caller keeps the stock notice.
     * The CarPlay title is the app name and is shown as the card heading.
     */
    static String body(StockNoticeKind kind,CharSequence title,CharSequence text){
        String t=clean(title),b=clean(text);
        if(kind==CARPLAY_CONNECTED || kind==ANDROID_AUTO_CONNECTED){
            if(b==null)return null;
            // Wireless: "<device>\nApple CarPlay가 연결되었습니다." -> the device name; the heading says the rest.
            int nl=b.indexOf('\n');
            if(nl>0)return limit(b.substring(0,nl).trim());
            return limit(b);
        }
        // DiPO sets its plain OSD message as the content title.
        // The Siri hint is a RemoteViews OSD with no title/text extras; DiPO's own Korean string.
        if(kind==CARPLAY_VR_GUIDE)return "음성인식 버튼을 길게 누르면 Siri가 실행됩니다.";
        // RemoteViews OSD too; HKMC_GPM msg_first_vr_guide (ko).
        if(kind==ANDROID_AUTO_OSD){
            // "<device>\nAndroid Auto가 연결되었습니다." keeps both lines; text read from the RemoteViews.
            if(b!=null)return limit(b);
            return t==null || "Android Auto".equals(t)?null:limit(t);
        }
        if(kind==CARPLAY_STATUS){
            String m=b!=null?b:t;
            return m==null || "Apple CarPlay".equals(m)?null:limit(m);
        }
        if(kind==BLUETOOTH){
            String m=t!=null && b!=null && !t.equals(b)?t+"\n"+b:b!=null?b:t;
            return m==null?null:limit(shortBluetooth(m));
        }
        // The phone's title is the word our band has as its heading already.
        if(kind.phone() && b!=null && heading(kind).equals(t))t=null;
        if(t!=null && b!=null && !t.equals(b))return limit(t+"\n"+b);
        if(b!=null)return limit(b);
        return t==null?null:limit(t);
    }




    static String shortBluetooth(String m){
        String s=m.trim();
        s=s.replace('\n',' ').replaceAll(" +"," ");
        int dot=s.indexOf(". ");if(dot>0)s=s.substring(0,dot+1);
        s=s.replace(" 블루투스가 연결되었습니다"," 연결되었습니다").replace(" 블루투스 연결되었습니다"," 연결되었습니다");
        return s;
    }

    static String whole(StockNoticeKind kind,CharSequence title,CharSequence text){
        if(kind!=BLUETOOTH)return null;
        String t=clean(title),b=clean(text);
        String m=t!=null && b!=null && !t.equals(b)?t+"\n"+b:b!=null?b:t;
        return m==null?null:limit(m);
    }
    static String heading(StockNoticeKind kind){
        switch(kind){
            case CARPLAY_CONNECTED:return "Apple CarPlay 연결됨";
            case ANDROID_AUTO_CONNECTED:return "Android Auto 연결됨";
            case ANDROID_AUTO_OSD:return "Android Auto";
            case VOICE_GUIDE:return "음성인식";
            case CARPLAY_STATUS:case CARPLAY_VR_GUIDE:return "Apple CarPlay";
            case PHONE:case PHONE_ENDED:case PHONE_MOVED:case PHONE_PRIVACY:return "전화";
            case SMART_VENT:return "공조";
            case BLUETOOTH:return "블루투스";
            case BUILTIN_CAM:return "빌트인 캠";
            case NAVIGATION:return "내비게이션";
            default:return "운전자 위치 기억";
        }
    }
    /** Card text, as the stock OSD words it. */
    /** In-process connected OSD: the device name (heading carries "Apple CarPlay 연결됨"). */
    static String connectedText(String name){
        String device=name==null?"":name.replace('\n',' ').trim();
        if(device.length()>40)device=device.substring(0,40);
        return device.length()==0?"iPhone":device;
    }
    private static String clean(CharSequence value){
        if(value==null)return null;
        String s=value.toString().replace('\r','\n').trim();
        while(s.contains("\n\n"))s=s.replace("\n\n","\n");
        return s.length()==0?null:s;
    }
    private static String limit(String value){
        return value.length()<=MAX_TEXT?value:value.substring(0,MAX_TEXT);
    }
}
