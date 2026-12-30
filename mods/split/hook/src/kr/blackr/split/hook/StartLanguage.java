/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.AlertDialog;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.StateListDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

/**
 * The stock's language window with the shape and the colours of the ccNC: 896x394 in the middle of the screen. Its list, its
 * buttons and what they do are the stock's; when anything is not as it was read, the window stays as the stock made it.
 */
final class StartLanguage {
    private static final int WIDTH=896,HEIGHT=394,TITLE=132,ROW=81,FACE=0xff1c242f,EDGE=0xff2e353f,LINE=0xff383f48,BUTTON=0xff2e3946,BUTTON_PRESSED=0xff232c37,HOLLOW=0xff8a9bae;
    private final AlertDialog dialog;private final StartUndo undo=new StartUndo();private WindowManager.LayoutParams old;private ListView rows;
    private StartLanguage(AlertDialog dialog){this.dialog=dialog;}
    /** Called right after the stock's show(), before the window was measured or drawn. */
    static void dress(AlertDialog d){
        StartLanguage l=new StartLanguage(d);
        try{l.frame();}catch(RuntimeException | LinkageError other){l.stock(other);}
    }
    private void stock(Throwable why){
        StartScreens.say("the language window stays stock: "+why);
        if(rows!=null)rows.setOnHierarchyChangeListener(null);
        undo.all();
        if(old!=null)try{dialog.getWindow().setAttributes(old);}catch(RuntimeException gone){StartScreens.say("window not put back: "+gone);}
    }
    private View part(String name){
        View v=dialog.findViewById(dialog.getContext().getResources().getIdentifier(name,"id","android"));
        if(v==null)throw new IllegalStateException("no "+name);
        return v;
    }
    private void frame(){
        View face=part("parentPanel"),top=part("topPanel"),content=part("contentPanel");TextView title=(TextView)part("alertTitle");
        Button yes=dialog.getButton(AlertDialog.BUTTON_POSITIVE),no=dialog.getButton(AlertDialog.BUTTON_NEGATIVE);LinearLayout row=(LinearLayout)yes.getParent();View gap=part("button1RightSpacer");
        ListView list=dialog.getListView();
        // More languages than the two of a Korean car, or another arrangement of the buttons: the stock's window has the room for it.
        if(list.getAdapter()==null||list.getAdapter().getCount()!=2||no.getParent()!=row||gap.getParent()!=row||content.getParent()!=face||top.getParent()!=face)throw new IllegalStateException("another window");
        undo.background(face,new StartArt.Plate(FACE,16,EDGE,2));undo.background(top,null);
        undo.place(top,-1,TITLE,0,0);undo.place((View)title.getParent(),-1,-1,0,0);undo.place(title,-1,-1,0,0);undo.padding(title,0,22,0,0);
        undo.text(title,42,ColorStateList.valueOf(StartArt.INK));undo.face(title,Typeface.create(title.getTypeface(),Typeface.NORMAL));
        undo.place(content,-1,2*ROW,0,0);undo.place(list,-1,2*ROW,0,0);
        undo.padding(row,28,15,28,17);
        undo.place(yes,412,68,0,0);undo.place(gap,16,1,0,0);undo.place(no,412,68,0,0);
        for(Button b:new Button[]{yes,no}){undo.background(b,StartArt.button(BUTTON,BUTTON_PRESSED));undo.padding(b,0,0,0,0);undo.text(b,33,StartArt.buttonInk());}
        rows=list;
        list.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){
            @Override public void onChildViewAdded(View in,View child){if(rows!=null)try{row(child);}catch(RuntimeException | LinkageError other){ListView l=rows;stock(other);rows=null;l.invalidateViews();}}
            @Override public void onChildViewRemoved(View in,View child){}
        });
        for(int i=0;i<list.getChildCount();i++)row(list.getChildAt(i));
        Window w=dialog.getWindow();old=new WindowManager.LayoutParams();old.copyFrom(w.getAttributes());
        WindowManager.LayoutParams p=w.getAttributes();p.width=WIDTH;p.height=HEIGHT;p.gravity=Gravity.CENTER;
        // The stock centres it below its status band.
        p.y=-StartConsent.TOP/2;w.setAttributes(p);
    }
    private void row(View child){
        ViewGroup line=(ViewGroup)((ViewGroup)child).getChildAt(0);LinearLayout inside=(LinearLayout)stock(child,"consent_localepicker_layout");
        ImageView mark=(ImageView)stock(child,"consent_localepicker_checkbox");TextView name=(TextView)stock(child,"consent_localepicker_text");LinearLayout row=(LinearLayout)mark.getParent();
        if(inside.getBackground() instanceof Under)return;
        if(line!=inside)undo.place(line,-1,ROW,0,0);
        undo.place(inside,-1,ROW,0,0);undo.background(inside,new Under());undo.background(stock(child,"list_divider"),null);
        undo.padding(row,56,0,20,0);undo.place(row,-1,-1,0,0);
        undo.place(mark,42,42,0,0,Gravity.CENTER_VERTICAL);((ViewGroup.MarginLayoutParams)mark.getLayoutParams()).setMarginEnd(20);
        StateListDrawable s=new StateListDrawable();s.addState(new int[]{android.R.attr.state_selected},new Mark(true));s.addState(new int[]{},new Mark(false));
        undo.image(mark,s);undo.text(name,33,ColorStateList.valueOf(StartArt.INK));
    }
    private View stock(View in,String name){
        View v=in.findViewById(in.getResources().getIdentifier(name,"id",StartScreens.PACKAGE));
        if(v==null)throw new IllegalStateException("no "+name);
        return v;
    }
    /** A thin line below the row; the row under the finger a little lighter. */
    private static final class Under extends StartArt.Piece{
        private final Paint p=new Paint();
        @Override public boolean isStateful(){return true;}
        @Override protected boolean onStateChange(int[] state){invalidateSelf();return true;}
        @Override void paint(Canvas c,Rect b){
            for(int s:getState())if(s==android.R.attr.state_pressed){p.setColor(0x14ffffff);c.drawRect(b.left+20,b.top,b.right-20,b.bottom-1,p);}
            p.setColor(LINE);c.drawRect(b.left+20,b.bottom-1,b.right-20,b.bottom,p);
        }
    }
    /** Chosen: a blue disc with a light dot; otherwise a ring. */
    private static final class Mark extends StartArt.Piece{
        private final boolean on;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Mark(boolean on){this.on=on;}
        @Override void paint(Canvas c,Rect b){
            float x=b.exactCenterX(),y=b.exactCenterY(),r=Math.min(b.width(),b.height())/2f;
            if(on){p.setStyle(Paint.Style.FILL);p.setColor(StartArt.FOCUS);c.drawCircle(x,y,r,p);p.setColor(StartArt.INK);c.drawCircle(x,y,r*.45f,p);}
            else{p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);p.setColor(HOLLOW);c.drawCircle(x,y,r-1,p);}
        }
    }
}
