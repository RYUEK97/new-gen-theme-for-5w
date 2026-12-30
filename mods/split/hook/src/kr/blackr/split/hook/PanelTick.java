/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.os.Bundle;
import java.util.LinkedHashMap;

/**
 * The split's once-a-second provider questions in one "panel_tick" call. Each question keeps its own failure: ask()
 * throws for the one that failed, as a call of its own would, and the others keep their answers. When the call itself
 * fails (an app without panel_tick, or the provider gone for a moment) every question is asked on its own, as before,
 * and the single call is tried again after RETRY_MS. One thread only.
 */
final class PanelTick {
    /** Like ContentResolver.call: may throw, null when the provider died during the call. */
    interface Provider { Bundle call(String method,Bundle extras); }
    static final long RETRY_MS=60000;
    private final Provider provider;
    private final LinkedHashMap<String,Bundle> questions=new LinkedHashMap<String,Bundle>();
    private Bundle answers,failures;
    private boolean broken;private long brokenAt;

    PanelTick(Provider provider){this.provider=provider;}
    void begin(){questions.clear();answers=null;failures=null;}
    void add(String method,Bundle extras){questions.put(method,extras);}
    void send(long now){
        if(broken && now>=brokenAt && now-brokenAt<RETRY_MS)return;
        try{
            Bundle request=new Bundle();
            request.putStringArray("parts",questions.keySet().toArray(new String[questions.size()]));
            for(java.util.Map.Entry<String,Bundle> each:questions.entrySet())
                if(each.getValue()!=null)request.putBundle(each.getKey(),each.getValue());
            Bundle reply=provider.call("panel_tick",request);
            if(reply!=null && reply.getBoolean("panel_tick",false)){failures=reply.getBundle("failed");answers=reply;}
        }catch(RuntimeException unavailable){answers=null;}
        broken=answers==null;brokenAt=now;
    }
    Bundle ask(String method){
        if(!questions.containsKey(method))throw new IllegalStateException(method+" was not prepared");
        if(answers==null)return provider.call(method,questions.get(method));
        if(failures!=null && failures.containsKey(method))throw new IllegalStateException(method+": "+failures.getString(method));
        return answers.getBundle(method);
    }
}
