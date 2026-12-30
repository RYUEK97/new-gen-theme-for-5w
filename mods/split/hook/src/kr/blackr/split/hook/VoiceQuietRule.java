/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;







final class VoiceQuietRule {
    /** How long after the navigation asked a voice screen that comes up is the one it asked for (it presses the stock button up to five times, 0.7 s apart). */
    static final long FRESH=5000;
    static final int STAY=0,CLOSE=1,REVEAL=2;
    private VoiceQuietRule(){}

    static boolean fresh(long asked,long now){return asked>0 && now>=asked && now-asked<=FRESH;}

    /**
     * A screen of the voice app starts while its window is kept away. before: screens of this session before it.
     * heard: the recognised words are known. STAY: nothing to see; CLOSE: the words go to the search box and the voice
     * session ends; REVEAL: a stock screen the driver has to see and answer (a list, a question) and no words to give
     * to the search instead, so the stock window is shown after all.
     */
    static int scene(String tag,int before,boolean heard){
        if(tag==null || !tag.startsWith("Scene_"))return STAY;
        if(heard)return CLOSE;
        if(before==0 || listens(tag) || ends(tag))return STAY;
        return REVEAL;
    }

    static boolean listens(String tag){return VoiceSceneGate.listening(tag) || tag.contains("NAVI_FIND_SERVER");}
    /** One sentence before the voice app closes by itself ("지원하지 않는 기능입니다."): it is spoken, nothing is shown. */
    static boolean ends(String tag){return tag.contains("NO_RECOG") || tag.contains("EXIT") || tag.contains("ERROR") || tag.contains("FAIL") || tag.contains("CANCEL");}

    /** The words for the search box from a change of the voice dialog; null: none (nothing recognised, or the dialog ends). */
    static String said(String recognition,String display,String to){
        if(to!=null && ends(to))return null;
        String t=recognition==null?"":recognition.trim();
        if(t.length()==0)t=display==null?"":display.trim();
        return t.length()==0?null:t;
    }
}
