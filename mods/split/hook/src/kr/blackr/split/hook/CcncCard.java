/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.FrameLayout;





class CcncCard extends FrameLayout {
    final int spot,corner,background,edge;
    /** The card on the screen; this view is as much wider and higher as the shadow needs. */
    final int[] box;
    private final CcncShape.Plan plan;
    private final Drawable badge;

    Runnable drawn;
    private ValueAnimator motion;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);

    CcncCard(Context context,CcncShape.Plan plan,Drawable badge,final Runnable press){
        this(context,plan.spot,plan.box,plan.corner,CcncShape.CARD,CcncShape.LINE,plan,badge);
        if(plan.button==null || press==null)return;
        int w=plan.width(),h=plan.height();
        boolean small=plan.form==CcncShape.Form.SMALL;
        int width=small?w-48:Math.min(396,w-32),height=small?64:74,bottom=small?24:34;
        addView(new Press(context,plan.button,CcncShape.BUTTON,-1,corner,press),
                at((w-width)/2,h-bottom-height,width,height));
    }
    CcncCard(Context context,int spot,int[] box,int corner,int background,int edge){this(context,spot,box,corner,background,edge,null,null);}
    private CcncCard(Context context,int spot,int[] box,int corner,int background,int edge,CcncShape.Plan plan,Drawable badge){
        super(context);
        this.spot=spot;this.box=box;this.corner=corner;this.background=background;this.edge=edge;this.plan=plan;this.badge=badge;
        setWillNotDraw(false);setClickable(true);
    }
    /** Place inside the card, for its children. */
    final FrameLayout.LayoutParams at(int left,int top,int width,int height){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(width,height);
        p.leftMargin=left()+left;p.topMargin=top()+top;p.gravity=android.view.Gravity.TOP|android.view.Gravity.LEFT;return p;
    }
    private int left(){return spot==CcncShape.BAND?0:CcncShape.SHADOW;}
    private int top(){return spot==CcncShape.BAND?0:CcncShape.SHADOW;}

    // --- the window
    /** How far the window reaches past the shadow, so that the card is not cut off while it moves. */
    private static final int OPEN_X=34,OPEN_Y=18;
    /** Puts the card into its window. The window takes touches on the card only, on no pixel beside it. */
    final boolean show(FrameLayout root,BluetoothConnectionNotice.WindowPort windows,int rail,boolean touchable){
        int s=CcncShape.SHADOW,w=box[2]-box[0],h=box[3]-box[1];
        int x=box[0],y=box[1],width=w,height=h+s,cardX=0,cardY=0,cardWidth=w;
        if(spot!=CcncShape.BAND){
            cardWidth=w+2*s;x-=s;y-=s;height=h+2*s;
            // From the right it comes out of the screen's edge, or from behind the climate bar.
            width=spot==CcncShape.SIDE?Math.max(cardWidth,1920-rail-x):cardWidth;
            if(spot==CcncShape.CENTRE){cardX=OPEN_X;cardY=OPEN_Y;x-=OPEN_X;y-=OPEN_Y;width+=2*OPEN_X;height+=2*OPEN_Y;}
        }
        int cardHeight=spot==CcncShape.BAND?h+s:h+2*s;
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(cardWidth,cardHeight);
        p.leftMargin=cardX;p.topMargin=cardY;p.gravity=android.view.Gravity.TOP|android.view.Gravity.LEFT;
        root.addView(this,p);
        return windows.attachCard(root,x,y,width,height,touchable?new int[]{box[0]-x,box[1]-y,box[2]-x,box[3]-y}:null);
    }
    final void come(final Runnable done){
        final boolean open=spot==CcncShape.CENTRE;
        pose(0f);
        run(open?CcncShape.OPEN_MS:CcncShape.COME_MS,new Step(){public void at(float part){pose(part);if(part>=1f && done!=null)done.run();}});
    }
    private void pose(float part){
        if(spot==CcncShape.CENTRE){
            float open=CcncShape.curve(CcncShape.OPEN,part),scale=CcncShape.OPEN_SCALE+(1f-CcncShape.OPEN_SCALE)*open;
            setScaleX(scale);setScaleY(scale);setAlpha(open);return;
        }
        float way=1f-CcncShape.curve(CcncShape.COME,part);
        if(spot==CcncShape.BAND)setTranslationY(-CcncShape.FROM_ABOVE*way);else setTranslationX(CcncShape.FROM_RIGHT*way);
        setAlpha(CcncShape.curve(CcncShape.APPEAR,part));
    }
    final void leave(final Runnable done){
        final float from=getAlpha();
        run(CcncShape.AWAY_MS,new Step(){public void at(float part){setAlpha(from*(1f-CcncShape.curve(CcncShape.GO_AWAY,part)));if(part>=1f && done!=null)done.run();}});
    }
    final void still(){ValueAnimator old=motion;motion=null;if(old!=null)old.cancel();}
    private interface Step { void at(float part); }
    private void run(final int length,final Step step){
        still();
        final ValueAnimator a=ValueAnimator.ofInt(0,length);a.setDuration(length);a.setInterpolator(null);motion=a;
        a.addUpdateListener(new ValueAnimator.AnimatorUpdateListener(){public void onAnimationUpdate(ValueAnimator v){
            if(motion!=v)return;
            int now=(Integer)v.getAnimatedValue();
            if(now>=length)motion=null;
            step.at(now/(float)length);
        }});
        a.start();
    }
    /** At its place and fully drawn: only then the stock may keep its own notice away. */
    final boolean settled(){
        return isAttachedToWindow() && getVisibility()==View.VISIBLE && getAlpha()>=.99f && Math.abs(getTranslationX())<=1f
                && Math.abs(getTranslationY())<=1f && Math.abs(getScaleX()-1f)<.001f;
    }

    // --- drawing
    private static Typeface face;
    static Typeface face(){
        if(face==null){
            try{face=kr.blackr.split.core.Fonts.regular(Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf"));}
            catch(RuntimeException unavailable){face=kr.blackr.split.core.Fonts.regular(Typeface.create("devicedefault",Typeface.NORMAL));}
        }
        return face;
    }
    static CcncShape.Measure measure(){
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setTypeface(face());
        return new CcncShape.Measure(){public float width(String text,float size){p.setTextSize(size);return p.measureText(text);}};
    }
    @Override protected void dispatchDraw(Canvas canvas){
        super.dispatchDraw(canvas);
        if(drawn!=null)drawn.run();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        int w=box[2]-box[0],h=box[3]-box[1];
        int save=c.save();c.translate(left(),top());
        surface(c,w,h);
        paint(c,w,h);
        c.restoreToCount(save);
    }
    private void surface(Canvas c,int w,int h){
        // Shadow: 31% black at the edge, nothing 7 px further out.
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1f);
        for(int i=0;i<CcncShape.SHADOW;i++){
            paint.setColor((79*(CcncShape.SHADOW-i)/(CcncShape.SHADOW+1))<<24);
            if(spot==CcncShape.BAND)c.drawLine(0,h+i+.5f,w,h+i+.5f,paint);
            else{float o=i+.5f,r=corner==0?0:corner+o;c.drawRoundRect(new RectF(-o,-o,w+o,h+o),r,r,paint);}
        }
        paint.setStyle(Paint.Style.FILL);
        if(spot==CcncShape.BAND){
            paint.setColor(background);c.drawRect(0,0,w,h,paint);
            paint.setColor(edge);c.drawRect(0,h-2,w,h,paint);return;
        }
        paint.setColor(background);c.drawRoundRect(new RectF(0,0,w,h),corner,corner,paint);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(2f);paint.setColor(edge);
        float r=Math.max(0,corner-1);c.drawRoundRect(new RectF(1,1,w-1,h-1),r,r,paint);
        paint.setStyle(Paint.Style.FILL);
    }
    /** What stands on the card, in its own coordinates. */
    void paint(Canvas c,int w,int h){
        if(plan==null)return;
        if(plan.form==CcncShape.Form.BAND)band(c);else if(plan.form==CcncShape.Form.SMALL)small(c,w,h);else big(c,w,h);
    }
    private void band(Canvas c){
        float y=(CcncShape.BAND_HEIGHT)/2f,x;
        if(plan.title!=null){
            text(c,CcncShape.cut(plan.title,32,340,measure()),60,y,32,CcncShape.TEXT,false);
            paint.setColor(CcncShape.DIVIDER);c.drawRect(420,y-22,421,y+22,paint);
            CcncArt.info(c,472,y,CcncShape.TEXT,background);x=512;
        }else{
            float widest=0;for(String s:plan.lines)widest=Math.max(widest,width(s,plan.size));
            x=960-(CcncShape.ICON+CcncShape.ICON_GAP+widest)/2f;
            CcncArt.info(c,x+CcncShape.ICON/2f,y,CcncShape.TEXT,background);x+=CcncShape.ICON+CcncShape.ICON_GAP;
        }
        lines(c,x,plan.lines.length>1?y-1:y,false);
    }
    private void small(Canvas c,int w,int h){
        CcncArt.info(c,56,55,CcncShape.DOT,background);
        if(plan.title!=null){
            text(c,CcncShape.cut(plan.title,28,w-144,measure()),104,48,28,CcncShape.TEXT,false);
            paint.setColor(CcncShape.DIVIDER);c.drawRect(104,84,w-24,85,paint);
            lines(c,104,105+plan.lines.length*plan.step/2f,false);
        }else lines(c,104,(plan.button==null?h:CcncShape.BUTTON_TOP)/2f,false);
    }
    private void big(Canvas c,int w,int h){
        float x=w/2f,more=plan.spare()/2f;
        CcncArt.info(c,x,55,CcncShape.DOT,background);
        switch(plan.picture){
            case BADGE:
                // Without a button the sign and the words stand in the middle of what is free below the i.
                float y=119+more+(plan.button==null?32:0);
                if(badge!=null){

                    int half=plan.badge/2;badge.setColorFilter(CcncShape.TEXT,android.graphics.PorterDuff.Mode.SRC_IN);
                    badge.setBounds((int)x-half,(int)y+74-half,(int)x+half,(int)y+74+half);badge.draw(c);
                }else CcncArt.phone(c,x,y+74);
                lines(c,x,y+148+4+62.5f,true);break;
            case WASHER:CcncArt.washer(c,x-81,224+more);CcncArt.recirculation(c,x+82,224+more);below(c,x,h-34-more);break;
            case TREES:CcncArt.trees(c,x,224+more,plan.tint);below(c,x,h-34-more);break;
            default:lines(c,x,h/2f,true);
        }
    }
    private void below(Canvas c,float x,float bottom){lines(c,x,bottom-plan.lines.length*plan.step/2f,true);}
    /** The lines around the height y; x is their left end, or their middle. */
    private void lines(Canvas c,float x,float y,boolean middle){
        float first=y-(plan.lines.length-1)*plan.step/2f;
        for(int i=0;i<plan.lines.length;i++)
            text(c,plan.lines[i],middle?x-width(plan.lines[i],plan.size)/2f:x,first+i*plan.step,plan.size,CcncShape.TEXT,false);
    }
    final float width(String text,float size){paint.setTypeface(face());paint.setTextSize(size);return paint.measureText(text);}
    /** y is the middle of the line. */
    final void text(Canvas c,String text,float x,float y,float size,int color,boolean bold){
        paint.setTypeface(kr.blackr.split.core.Fonts.pick(bold,face()));paint.setTextSize(size);paint.setFakeBoldText(bold&&!kr.blackr.split.core.Fonts.ours());paint.setColor(color);
        // The middle between the top of the letters and their foot, not of the font's whole height.
        c.drawText(text,x,y+size*.36f,paint);
        paint.setFakeBoldText(false);
    }

    /** A button: while it is held only its colour changes. icon: one of CcncArt's, or -1. */
    static final class Press extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final String label;private final int color,icon,corner;
        Press(Context context,String label,int color,int icon,int cardCorner,final Runnable action){
            super(context);this.label=label;this.color=color;this.icon=icon;corner=cardCorner==0?0:CcncShape.BUTTON_CORNER;
            setContentDescription(label);
            setOnClickListener(new View.OnClickListener(){public void onClick(View v){action.run();}});
        }
        @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float w=getWidth(),h=getHeight();
            paint.setColor(isPressed()?UiColors.held(color):color);c.drawRoundRect(new RectF(0,0,w,h),corner,corner,paint);
            paint.setTypeface(face());paint.setTextSize(32);paint.setColor(CcncShape.TEXT);
            float room=icon<0?0:48,x=(w-room-paint.measureText(label))/2f;
            if(icon>=0)CcncArt.button(c,x+17,h/2f,icon,CcncShape.TEXT);
            c.drawText(label,x+room,h/2f+32*.36f,paint);
        }
    }
}
