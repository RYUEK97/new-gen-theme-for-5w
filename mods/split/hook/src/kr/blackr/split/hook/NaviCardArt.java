/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import kr.blackr.split.core.NaviCardRule;
import kr.blackr.split.hook.HomeTurns.Turn;






final class NaviCardArt {
    private final Paint text=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.SUBPIXEL_TEXT_FLAG);
    private final Paint pen=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Rect ink=new Rect();
    private final Typeface regular,strong;
    private int color;
    private String here="",to="",rest="",arrival="";
    NaviCardArt(Typeface regular,Typeface strong){this.regular=regular;this.strong=strong;}

    /** a: the next turn, b: the one after it (either may be missing); name: of the crossing; the rest as the navigation says it. */
    void draw(Canvas c,int w,int h,int color,int view,Turn a,Turn b,String name,String here,String to,String rest,String arrival){
        this.color=color;this.here=here;this.to=to;this.rest=rest;this.arrival=arrival;
        float k=Math.min(w/(float)NaviCardRule.CARD_W,h/(float)NaviCardRule.CARD_H);
        int save=c.save();c.translate((w-NaviCardRule.CARD_W*k)/2f,(h-NaviCardRule.CARD_H*k)/2f);c.scale(k,k);
        try{
            pen.setStyle(Paint.Style.FILL);pen.setColor(color);c.drawRect(-w,-h,2*w,2*h,pen);
            int main=UiColors.ink(color),soft=(main&0x00ffffff)|0xb8000000;
            if(view==NaviCardRule.TURNS && a!=null)turns(c,a,b,name==null?"":name,main,soft);
            else if(view==NaviCardRule.END)end(c,main,soft);
            else place(c,main);
        }finally{c.restoreToCount(save);}
    }
    private void place(Canvas c,int main){
        String name=NaviCardRule.place(here);
        CcncHomeArt.here(c,228,name.isEmpty()?250:206,40,CcncHomeArt.fill(main));
        if(!name.isEmpty())lines(c,name,228,296,34,main,regular,400,44);
    }
    private void turns(Canvas c,Turn a,Turn b,String name,int main,int soft){
        float shift=0;
        if(b!=null){
            // The turn after it: the small box of ccNC lies on the large one, a little lighter.
            pen.setColor(lighter(color));c.drawRect(-600,-600,1200,84,pen);
            float nw=width(b,40,30),left=(NaviCardRule.CARD_W-(44+16+nw))/2f;
            arrow(c,left+22,43,40,b.direction,main);
            number(c,b,left+60,43,40,30,regular,main);
            shift=42;
        }
        float y=142+shift;
        boolean named=!name.isEmpty();
        float nw=width(a,84,48),block=112+26+Math.max(nw,named?Math.min(measure(name,32,regular),256):0),left=Math.max(22,(NaviCardRule.CARD_W-block)/2f);
        arrow(c,left+56,y+(named?14:0),112,a.direction,CcncHomeArt.ROUTE);
        number(c,a,left+138,y,84,48,strong,main);
        if(named)write(c,name,left+138,y+68,32,main,regular,NaviCardRule.CARD_W-22-(left+138),0);
        way(c,330+shift/2,main,soft);
    }
    private void end(Canvas c,int main,int soft){
        flag(c,228,150,1.5f,main);
        lines(c,to,228,236,34,main,regular,400,44);
        float y=to.isEmpty()?250:340;
        float rw=measure(rest,34,regular),aw=arrival.isEmpty()?0:measure(arrival,34,regular)+29,x=228-(rw+aw)/2f;
        write(c,rest,x,y,34,soft,regular,400,0);
        if(aw>0){pen.setColor((main&0x00ffffff)|0x59000000);c.drawRect(x+rw+13,y-12,x+rw+14.5f,y+12,pen);write(c,arrival,x+rw+29,y,34,soft,regular,300,0);}
    }
    /** Below the turns: a line, the flag and the name of the way's end, what is left and the hour of arrival. */
    private void way(Canvas c,float top,int main,int soft){
        pen.setColor((main&0x00ffffff)|0x33000000);c.drawRect(28,top,428,top+1.5f,pen);
        float y=top+52;
        flag(c,50,y,1f,soft);
        write(c,to,82,y,28,soft,regular,346,0);
        float rw=write(c,rest,82,y+46,30,main,regular,200,0);
        if(!arrival.isEmpty()){pen.setColor((main&0x00ffffff)|0x59000000);c.drawRect(82+rw+13,y+36,82+rw+14.5f,y+56,pen);write(c,arrival,82+rw+28,y+46,30,main,regular,220,0);}
    }
    private static void flag(Canvas c,float x,float y,float size,int color){
        int save=c.save();c.translate(x,y);c.scale(size,size);CcncHomeArt.flag(c,0,0,color);c.restoreToCount(save);
    }
    private void arrow(Canvas c,float x,float y,float size,float direction,int color){TurnSigns.draw(c,x,y,size,direction,color,UiColors.ink(this.color));}
    private float width(Turn t,float size,float unit){return measure(t.number,size,size>60?strong:regular)+unit*.24f+measure(t.unit,unit,regular);}
    private void number(Canvas c,Turn t,float x,float y,float size,float unit,Typeface face,int color){
        set(size,face,color);text.getTextBounds("0",0,1,ink);float base=y-(ink.top+ink.bottom)/2f;
        c.drawText(t.number,x,base,text);float w=text.measureText(t.number);
        set(unit,regular,color);c.drawText(t.unit,x+w+unit*.24f,base,text);
    }
    private void set(float size,Typeface face,int color){text.setTypeface(face);text.setTextSize(size);text.setColor(color);text.setTextAlign(Paint.Align.LEFT);}
    private float measure(String s,float size,Typeface face){set(size,face,0);return text.measureText(s);}
    /** One line, its middle at y, cut with dots at the room; align 0 left, 1 middle. Gives back its width. */
    private float write(Canvas c,String s,float x,float y,float size,int color,Typeface face,float room,int align){
        if(s==null||s.isEmpty())return 0;
        set(size,face,color);
        String fit=s;
        for(int n=s.length()-1;n>0 && text.measureText(fit)>room;n--)fit=s.substring(0,n).trim()+"\u2026";
        float w=text.measureText(fit);Paint.FontMetrics m=text.getFontMetrics();
        c.drawText(fit,align==1?x-w/2:x,y-(m.ascent+m.descent)/2f,text);return w;
    }
    /** Up to two lines around the middle x, broken at a blank. */
    private void lines(Canvas c,String s,float x,float y,float size,int color,Typeface face,float room,float step){
        if(s==null||s.isEmpty())return;
        if(measure(s,size,face)<=room){write(c,s,x,y,size,color,face,room,1);return;}
        int cut=-1;
        for(int i=s.indexOf(' ');i>0;i=s.indexOf(' ',i+1)){if(measure(s.substring(0,i),size,face)<=room)cut=i;else break;}
        if(cut<0){write(c,s,x,y,size,color,face,room,1);return;}
        write(c,s.substring(0,cut),x,y-step/2,size,color,face,room,1);write(c,s.substring(cut+1),x,y+step/2,size,color,face,room,1);
    }
    private static int lighter(int base){
        int a=UiColors.ink(base)==0xffffffff?22:-20;
        return 0xff000000|clamp(((base>>16)&255)+a)<<16|clamp(((base>>8)&255)+a)<<8|clamp((base&255)+a);
    }
    private static int clamp(int v){return v<0?0:v>255?255:v;}
}
