/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.Canvas;
import android.view.View;

/** The ringing call as ccNC shows it: a window in the middle of the screen. Its buttons are the ones the stock window offers now. */
final class CcncCall extends CcncCard {
    /** What the stock window has beside "수신" and "거절". null: not offered. */
    static final class More {
        String number="";
        Runnable hold,privacy;
        /** The check box of the private mode. */
        boolean hidden;
    }
    private String name,number;
    private final boolean box;
    private boolean checked;
    private static final int WIDTH=896,INSIDE=33,BUTTONS=354,BUTTON_HEIGHT=64,GAP=10;
    CcncCall(Context context,boolean rounded,String name,More more,Runnable answer,Runnable hold,Runnable reject,Runnable privacy){
        super(context,CcncShape.CENTRE,CcncShape.CALL,CcncShape.corner(rounded,false),CcncShape.WINDOW,CcncShape.WINDOW_LINE);
        this.name=name;number=more.number;checked=more.hidden;box=more.privacy!=null;
        // Two buttons share the row by halves, three by thirds.
        boolean three=more.hold!=null;int width=three?270:410;
        String[] says={"수신","보류","거절"};int[] colors={CcncShape.BUTTON,CcncShape.REST,CcncShape.REJECT};
        Runnable[] does={answer,hold,reject};int x=INSIDE;
        for(int i=0;i<3;i++){
            if(i==1 && !three)continue;
            addView(new Press(context,says[i],colors[i],i,corner,does[i]),at(x,BUTTONS,width,BUTTON_HEIGHT));x+=width+GAP;
        }
        if(!box)return;
        View row=new View(context);row.setContentDescription("프라이버시 모드");
        row.setOnClickListener(new View.OnClickListener(){public void onClick(View v){privacy.run();}});
        addView(row,at(290,232,340,100));
    }
    String name(){return name;}
    void says(String nextName,More more){
        if(nextName.equals(name) && more.number.equals(number) && more.hidden==checked)return;
        name=nextName;number=more.number;checked=more.hidden;invalidate();
    }
    @Override void paint(Canvas c,int w,int h){
        CcncArt.person(c,106,110,60);
        CcncArt.incoming(c,235,79,CcncShape.TEXT);
        text(c,CcncShape.cut(name,46,WIDTH-275-30,measure()),275,79,46,CcncShape.TEXT,true);
        if(!number.isEmpty())text(c,CcncShape.cut(number,28,WIDTH-215-30,measure()),215,148,28,CcncShape.FAINT,false);
        line(c,214);
        if(!box)return;
        CcncArt.check(c,314,261,checked);
        text(c,"프라이버시 모드",376,282,32,CcncShape.TEXT,false);
    }
    private void line(Canvas c,int y){
        android.graphics.Paint p=new android.graphics.Paint();p.setColor(CcncShape.DIVIDER);c.drawRect(30,y,866,y+1,p);
    }
}
