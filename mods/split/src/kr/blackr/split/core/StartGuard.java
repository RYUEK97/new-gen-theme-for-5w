/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * Counts the starts of a stock app that did not live 30 s after we dressed it. The number lies outside the process (a
 * property that is gone after a restart of the head unit): up by one before the first change, back to nothing when the
 * app is still there 30 s later. After two such starts the app keeps its stock look until the head unit starts again.
 */
public final class StartGuard {
    public interface Store{String get();void set(String value);}
    public static final int LIMIT=2;public static final long ALIVE_MS=30000;
    private final Store store;private boolean counted;
    public StartGuard(Store store){this.store=store;}
    static int number(String s){try{return s==null||s.isEmpty()?0:Math.max(0,Integer.parseInt(s.trim()));}catch(NumberFormatException broken){return LIMIT;}}
    /** False: stock for the rest of this boot. Also when the number cannot be read. */
    public boolean allowed(){try{return counted||number(store.get())<LIMIT;}catch(RuntimeException unreadable){return false;}}
    /** Before the first change in this process. False when the mark cannot be kept: then nothing may be changed. */
    public boolean begin(){
        if(counted)return true;
        if(!allowed())return false;
        try{int n=number(store.get())+1;store.set(String.valueOf(n));counted=number(store.get())==n;}catch(RuntimeException unwritable){counted=false;}
        return counted;
    }
    /** The process lived long enough. */
    public void alive(){if(counted)try{store.set("0");}catch(RuntimeException ignored){}}
}
