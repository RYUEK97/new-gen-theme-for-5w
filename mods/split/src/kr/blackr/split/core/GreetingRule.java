/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/** Whether the greeting may be shown when the stock consent screen has closed. The first reason against it, or null. */
public final class GreetingRule {
    /** What the stock consent screen knew when it closed. Everything starts as "no". */
    public static final class Facts{
        /** The stock's reason for the consent: 0 is the start of the head unit, the others follow a changed or cancelled profile. */
        public int start=-1;
        public int driver=-1;
        public boolean reverse,call,driving,emergency,valet,powerOff,password,update,ready;
    }
    private GreetingRule(){}
    public static String against(Facts f){
        if(f==null)return "nothing known";
        if(f.start!=0)return "not the start of the car ("+f.start+")";
        if(f.driver<0||f.driver>2)return "no driver";
        if(f.reverse)return "reverse";
        if(f.call)return "call";
        if(f.emergency)return "emergency";
        if(f.driving)return "driving";
        if(f.valet)return "valet";
        if(f.powerOff)return "power";
        if(f.password)return "password or first setup follows";
        if(f.update)return "update";
        // Without its picture on the screen the home would show before it.
        if(!f.ready)return "not drawn yet";
        return null;
    }
}
