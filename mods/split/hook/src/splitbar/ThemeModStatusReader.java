/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package splitbar;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.Charset;
import org.json.JSONObject;

/** HMG registration is a candidate hint; it does not prove hooks or a visible bar. */
public final class ThemeModStatusReader {
    public enum State { ENABLED, DISABLED_OR_ABSENT, UNKNOWN }
    private static final int LIMIT=131072;
    private static final File STATE_FILE=new File("/data/hmgapi/public/state.json");
    private static final String MOD_ID="new-gen-theme-for-5w",SPLIT_ONLY_ID="custom-split-main";
    /**
     * The file is replaced by rename and asked for several times a second, so an answer is kept while its time and size
     * stay the same. The time counts whole seconds: an answer read less than SETTLED_MS after the file was written is not
     * kept, because a second change could carry the same time and size. MAX_AGE_MS covers a clock that was set back.
     */
    static final long SETTLED_MS=2000,MAX_AGE_MS=10000;
    static final class Seen {
        final State state;final boolean installed,moduleEnabled;
        private long time,length,at;
        Seen(State state,boolean installed,boolean moduleEnabled){this.state=state;this.installed=installed;this.moduleEnabled=moduleEnabled;}
    }
    private static final Seen UNREADABLE=new Seen(State.UNKNOWN,false,false);
    private static volatile Seen seen;
    private ThemeModStatusReader() {}
    public static State read(){return look().state;}
    public static boolean installed(){return look().installed;}
    /** For the settings app: the theme, or the split mod on its own from before the two were joined. False when unreadable. */
    public static boolean moduleEnabled(){return look().moduleEnabled;}
    private static Seen look(){return look(STATE_FILE,System.currentTimeMillis(),System.nanoTime()/1000000L);}
    static Seen look(File file,long wall,long uptime){
        // Time and size are taken before the content: a change in between shows up as a difference at the next look.
        long time=file.lastModified(),length=file.length();
        Seen last=seen;
        if(last!=null && time!=0 && last.time==time && last.length==length && uptime>=last.at && uptime-last.at<MAX_AGE_MS)return last;
        Seen now=load(file);
        if(now==UNREADABLE || time==0 || Math.abs(wall-time)<SETTLED_MS){seen=null;return now;}
        now.time=time;now.length=length;now.at=uptime;seen=now;
        return now;
    }
    private static Seen load(File file) {
        try {
            FileInputStream input=new FileInputStream(file);
            try {
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();byte[] chunk=new byte[4096];int n;
                while((n=input.read(chunk))!=-1){if(bytes.size()+n>LIMIT)return UNREADABLE;bytes.write(chunk,0,n);}
                JSONObject mods=new JSONObject(new String(bytes.toByteArray(),Charset.forName("UTF-8"))).optJSONObject("mods");
                JSONObject theme=mods==null?null:mods.optJSONObject(MOD_ID);
                JSONObject module=theme!=null || mods==null?theme:mods.optJSONObject(SPLIT_ONLY_ID);
                return new Seen(state(mods),theme!=null,module!=null && Boolean.TRUE.equals(module.opt("enabled")));
            } finally {input.close();}
        }catch(Exception ignored){return UNREADABLE;}catch(LinkageError ignored){return UNREADABLE;}
    }
    public static State parse(String json) {
        try {
            if(json==null||json.length()>LIMIT)return State.UNKNOWN;
            return state(new JSONObject(json).optJSONObject("mods"));
        }catch(Exception ignored){return State.UNKNOWN;}
    }
    private static State state(JSONObject mods) {
        if(mods==null)return State.UNKNOWN;
        if(!mods.has(MOD_ID))return State.DISABLED_OR_ABSENT;
        JSONObject mod=mods.optJSONObject(MOD_ID);if(mod==null)return State.UNKNOWN;
        Object enabled=mod.opt("enabled");
        if(Boolean.TRUE.equals(enabled))return State.ENABLED;
        if(Boolean.FALSE.equals(enabled))return State.DISABLED_OR_ABSENT;
        return State.UNKNOWN;
    }
}
