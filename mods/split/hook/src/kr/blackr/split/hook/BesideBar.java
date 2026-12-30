/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.view.MotionEvent;
import kr.blackr.split.climate.ClimateRail;

/** A touch just left of the open bar, given to the key there. Once the finger goes on to the map the key lets go. */
public final class BesideBar {
    private ClimateRail bar;private int left,top;
    public boolean start(ClimateRail open,MotionEvent event){
        bar=null;if(open==null||!open.isAttachedToWindow())return false;
        int[] at=new int[2];open.getLocationOnScreen(at);left=at[0];top=at[1];
        if(!StockGripGeometry.beside(event.getRawX(),left))return false;
        bar=open;send(event,MotionEvent.ACTION_DOWN);return true;
    }
    public boolean pressed(){return bar!=null;}
    public void follow(MotionEvent event){
        if(bar==null)return;
        if(StockGripGeometry.dragged(event.getRawX(),left)){letGo(event);return;}
        int action=event.getActionMasked();send(event,action);
        if(action==MotionEvent.ACTION_UP||action==MotionEvent.ACTION_CANCEL)bar=null;
    }
    public void letGo(MotionEvent event){if(bar!=null){send(event,MotionEvent.ACTION_CANCEL);bar=null;}}
    private void send(MotionEvent event,int action){
        MotionEvent moved=MotionEvent.obtain(event);
        try{moved.setAction(action);moved.setLocation(StockGripGeometry.onRail(event.getRawX(),left),event.getRawY()-top);bar.dispatchTouchEvent(moved);}
        finally{moved.recycle();}
    }
}
