/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.ioniq5.mutepause;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/** Bind all required symbols up front; the package installer pins the Korean DiPO ODEX. */
final class Player {
    private final Method service, active, powerOff, audio, mode, owners, userMute, currentMode;
    private final Method pendingIvr, telematics, siriFocus, phone, callStatus, speech, pause, play;
    private final Field playing;

    Player(ClassLoader cl) throws Exception {
        Class<?> d = Class.forName("com.daudio.app.dipo.service.DipoService",false,cl);
        service=method(d,"bC"); active=method(d,"er"); powerOff=method(d,"isPowerOff");
        audio=method(d,"fK"); mode=method(d,"fL"); owners=method(d,"fM");
        currentMode=mode.getReturnType().getMethod("getCurrentMode");
        userMute=audio.getReturnType().getMethod("getUserMuteState");
        pendingIvr=method(d,"fX"); telematics=method(d,"cN"); siriFocus=method(d,"ch"); pause=method(d,"pause");
        // The pinned target sends Play immediately for k(true); play() delays it500ms.
        play=method(d,"k",boolean.class);
        callStatus=method(owners.getReturnType(),"getCallStatus");
        phone=method(owners.getReturnType(),"getPhoneCall"); speech=method(owners.getReturnType(),"getSpeech");
        playing=playing(d); playing.setAccessible(true);
    }

    /** The flag "CarPlay plays": go on 260902. On 261103 go is the call status for the split screen, and the flag is gp. */
    private static Field playing(Class<?> d) throws Exception {
        Field go=d.getDeclaredField("go");
        if (go.getType()==Boolean.TYPE) return go;
        Field gp=d.getDeclaredField("gp");
        if (!"com.hkmc.splitaidl.CarPlayCallSplitStatus".equals(go.getType().getName()) || gp.getType()!=Boolean.TYPE)
            throw new NoSuchFieldException("playing");
        return gp;
    }
    private static Method method(Class<?> owner,String name,Class<?>... parameters) throws Exception {
        Method m=owner.getDeclaredMethod(name,parameters); m.setAccessible(true); return m;
    }
    Object service() throws Exception { return service.invoke(null); }
    boolean muted(Object s) throws Exception { return (Boolean)userMute.invoke(audio.invoke(s)); }
    boolean safe(Object s) throws Exception {
        if (!(Boolean)active.invoke(s) || (Boolean)powerOff.invoke(s)
                || (Boolean)pendingIvr.invoke(s) || (Boolean)telematics.invoke(s) || (Boolean)siriFocus.invoke(s)) return false;
        Object m=mode.invoke(s), own=owners.invoke(s);
        return m != null && own != null && ((Integer)currentMode.invoke(m))==115
                && ((Integer)callStatus.invoke(own)) == 0 && ((Integer)phone.invoke(own)) != 1 && ((Integer)speech.invoke(own)) != 1;
    }
    boolean playing(Object s) throws Exception { return playing.getBoolean(s); }
    boolean eligible(Object s) throws Exception { return safe(s) && playing(s); }
    void pause(Object s) throws Exception { pause.invoke(s); }
    void play(Object s) throws Exception { play.invoke(s,true); }
}
