/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Bitmap;
import android.os.Handler;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The tiles' pictures: made on the worker, in the order of the pages, kept as long as the media home is up. UI thread, but for the painting itself. */
final class MediaHomePictures {
    interface Icons {
        /** The stock's own picture by its number, or null. On the worker. */
        Bitmap icon(int number);
    }
    private static final class Made {Bitmap tile,icon;}
    private final Handler ui,worker;private final Icons icons;private final Runnable ready;
    private final Map<String,Made> made=new HashMap<String,Made>();
    private int life;private boolean closed;
    MediaHomePictures(Handler ui,Handler worker,Icons icons,Runnable ready){this.ui=ui;this.worker=worker;this.icons=icons;this.ready=ready;}
    static String key(int mode,boolean on,int icon){return mode+(on?"+":"-")+(MediaHomeArt.own(mode)?0:icon);}
    private static String key(MediaHomeGrid.Entry e){return key(e.mode,e.on,e.icon);}
    void want(List<MediaHomeGrid.Entry> all){for(MediaHomeGrid.Entry e:all)want(e.mode,e.on,e.icon);}
    void want(final int mode,final boolean on,final int number){
        final String key=key(mode,on,number);if(closed||made.containsKey(key))return;
        made.put(key,new Made());final int mine=life;
        worker.post(new Runnable(){@Override public void run(){
            Bitmap icon=null,tile=null;
            // Without memory for it the tile stays plain.
            try{icon=MediaHomeArt.own(mode)||number==0?null:icons.icon(number);tile=MediaHomeArt.tile(mode,on,icon);}catch(RuntimeException | OutOfMemoryError ignored){}
            final Bitmap i=icon,t=tile;
            ui.post(new Runnable(){@Override public void run(){
                Made m=mine==life?made.get(key):null;
                if(m==null)return;
                m.tile=t;m.icon=i;ready.run();
            }});
        }});
    }
    Bitmap of(MediaHomeGrid.Entry e){Made m=made.get(key(e));return m==null?null:m.tile;}
    Bitmap icon(MediaHomeGrid.Entry e){Made m=made.get(key(e));return m==null?null:m.icon;}

    void close(){closed=true;life++;made.clear();}
}
