/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;








final class IncomingCallBanner {
    private final Context context;
    private final Handler ui;
    private final BluetoothConnectionNotice.WindowPort windows;
    private FrameLayout root;
    private View card;
    private TextView callerView;
    private BluetoothConnectionNotice.Layout layout;
    private Runnable answer,reject;
    private long generation,call;
    /** Always the top one; it never leaves for a new card. */
    private final BluetoothConnectionNotice.Place place=new BluetoothConnectionNotice.Place(){@Override void move(int y){if(root!=null && y!=at){at=y;windows.move(root,y);}}};
    private boolean visible,renderQueued,leaving;
    /** For the ccNC look only: what else the stock window shows and offers now. */
    private CcncCall.More more=new CcncCall.More();
    void more(CcncCall.More now){more=now;}
    /** The card's y on the screen. */
    private int at;

    IncomingCallBanner(Context context,Handler ui,BluetoothConnectionNotice.WindowPort windows){
        if(context==null || ui==null || windows==null)throw new IllegalArgumentException();
        this.context=context;this.ui=ui;this.windows=windows;
    }
    /** True once the banner has been fully drawn on screen. */
    boolean visible(){return root!=null && visible;}
    boolean showing(){return root!=null && !leaving;}







    boolean show(BluetoothConnectionNotice.Layout requested,long ringing,String caller,Runnable onAnswer,Runnable onReject){
        final boolean same=showing() && layout!=null && call==ringing;
        if(requested==null || !requested.valid()){if(!same){clear();return false;}requested=layout;}
        if(same)requested=new BluetoothConnectionNotice.Layout(layout.railWidth,requested.panelHeight,requested.rounded,requested.light);
        String name=caller==null||caller.trim().isEmpty()?"알 수 없는 번호":caller.trim();
        if(same && card instanceof CcncCall){answer=onAnswer;reject=onReject;((CcncCall)card).says(name,more);return true;}
        if(same && looksSame(layout,requested)){
            answer=onAnswer;reject=onReject;
            if(!name.contentEquals(callerView.getText()))callerView.setText(name);
            return true;
        }
        clear();
        answer=onAnswer;reject=onReject;call=ringing;
        final int[] bounds=BluetoothConnectionNotice.bannerGeometry(requested);
        if(bounds==null)return false;
        final long id=++generation;
        layout=requested;
        if(BluetoothConnectionNotice.stock())return showCcnc(id,name);
        final boolean light=requested.light;
        FrameLayout nextRoot=new FrameLayout(context);
        final LinearLayout nextCard=new LinearLayout(context){
            @Override protected void dispatchDraw(Canvas canvas){
                super.dispatchDraw(canvas);
                if(id==generation && !visible && !renderQueued){
                    renderQueued=true;
                    ui.post(()->{if(id!=generation)return;renderQueued=false;confirm(id);});
                }
            }
        };
        nextCard.setOrientation(LinearLayout.HORIZONTAL);nextCard.setGravity(Gravity.CENTER_VERTICAL);nextCard.setPadding(26,20,22,20);
        GradientDrawable background=new GradientDrawable();UiColors.card(background,light);
        background.setCornerRadius(requested.rounded?BluetoothConnectionNotice.CORNER:0);nextCard.setBackground(background);
        LinearLayout column=new LinearLayout(context);column.setOrientation(LinearLayout.VERTICAL);column.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams columnParams=new LinearLayout.LayoutParams(0,ViewGroup.LayoutParams.WRAP_CONTENT,1f);
        nextCard.addView(column,columnParams);
        TextView heading=new TextView(context);heading.setTypeface(kr.blackr.split.core.Fonts.regular(null));heading.setText("전화 수신");heading.setSingleLine(true);heading.setGravity(Gravity.LEFT);
        heading.setTextColor(UiColors.sub(light));heading.setTextSize(TypedValue.COMPLEX_UNIT_PX,23f);
        column.addView(heading,new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT));
        TextView who=new TextView(context);who.setTypeface(kr.blackr.split.core.Fonts.regular(null));who.setText(name);who.setSingleLine(true);who.setGravity(Gravity.LEFT);
        who.setTextColor(UiColors.text(light));who.setTextSize(TypedValue.COMPLEX_UNIT_PX,32f);
        LinearLayout.LayoutParams whoParams=new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,ViewGroup.LayoutParams.WRAP_CONTENT);
        whoParams.topMargin=4;column.addView(who,whoParams);
        // Answer (green handset) first, then end (red handset turned down) on the right.
        nextCard.addView(button("받기",0xff2f87b4,0f,()->{if(id==generation && answer!=null)answer.run();}),buttonParams(14));
        nextCard.addView(button("끊기",0xffe5484d,135f,()->{if(id==generation && reject!=null)reject.run();}),buttonParams(16));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(bounds[2]-bounds[0],bounds[3]-bounds[1]);
        nextRoot.addView(nextCard,pos);
        root=nextRoot;card=nextCard;callerView=who;
        try{
            if(!windows.attachTouchable(nextRoot,BluetoothConnectionNotice.left()+bounds[0],bounds[1],pos.width,pos.height)){clear();return false;}
            at=bounds[1];BluetoothConnectionNotice.callOnTop(place,at,pos.height);
            nextCard.setTranslationY(-(bounds[3]+8));
            nextCard.animate().translationY(0).setDuration(240).withEndAction(()->{
                if(id==generation && card==nextCard)nextCard.invalidate();
            }).start();
            return true;
        }catch(RuntimeException | LinkageError failure){clear();return false;}
    }
    /** The window in the middle of the screen. It stays there whatever happens to the split and the map. */
    private boolean showCcnc(final long id,String name){
        final CcncCall next=new CcncCall(context,layout.rounded,name,more,
                ()->{if(id==generation && answer!=null)answer.run();},()->{if(id==generation && !leaving && more.hold!=null)more.hold.run();},
                ()->{if(id==generation && reject!=null)reject.run();},()->{if(id==generation && !leaving && more.privacy!=null)more.privacy.run();});
        next.drawn=()->{
            if(id!=generation || visible || renderQueued)return;
            renderQueued=true;
            ui.post(()->{if(id!=generation)return;renderQueued=false;confirm(id);});
        };
        FrameLayout nextRoot=new FrameLayout(context);
        root=nextRoot;card=next;
        try{
            CcncShape.enter(place,next.spot);
            if(!next.show(nextRoot,windows,layout.railWidth,true)){clear();return false;}
            next.come(()->{if(id==generation)next.invalidate();});
            return true;
        }catch(RuntimeException | LinkageError failure){clear();return false;}
    }
    /** The panel's height says nothing about the card, so its change does not build the card anew. */
    private static boolean looksSame(BluetoothConnectionNotice.Layout a,BluetoothConnectionNotice.Layout b){
        return a.light==b.light && a.rounded==b.rounded
                && java.util.Arrays.equals(BluetoothConnectionNotice.bannerGeometry(a),BluetoothConnectionNotice.bannerGeometry(b));
    }
    /** The call does not ring any more: the card goes up like the other notices. Its buttons are dead at once. */
    void leave(){
        final View old=card;if(old==null || leaving)return;
        final long id=generation;
        leaving=true;visible=false;answer=null;reject=null;
        if(old instanceof CcncCard)((CcncCard)old).leave(()->{if(id==generation && card==old)clear();});
        else old.animate().translationY(-(old.getHeight()+24)).setDuration(220).withEndAction(()->{if(id==generation && card==old)clear();}).start();
        ui.postDelayed(()->{if(id==generation && card==old)clear();},350);
    }
    /** Round icon button with a handset; rotation 135 draws the "end call" handset. */
    private View button(String label,final int color,final float rotation,Runnable action){
        View b=new View(context){
            private final android.graphics.Paint paint=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);
                float w=getWidth(),h=getHeight(),r=Math.min(w,h)/2f;
                paint.setColor(isPressed()?UiColors.held(color):color);canvas.drawCircle(w/2f,h/2f,r,paint);
                paint.setColor(0xffffffff);
                int save=canvas.save();
                float size=r*1.05f;
                canvas.translate(w/2f-size/2f,h/2f-size/2f);canvas.scale(size/24f,size/24f);
                canvas.rotate(rotation,12f,12f);
                canvas.drawPath(CcncArt.HANDSET,paint);
                canvas.restoreToCount(save);
            }
        };
        b.setContentDescription(label);
        b.setOnClickListener(v->action.run());
        return b;
    }
    private static LinearLayout.LayoutParams buttonParams(int left){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(84,84);p.leftMargin=left;return p;
    }
    private void confirm(long id){
        if(id!=generation || visible || leaving || root==null || card==null)return;
        if(card instanceof CcncCard && !((CcncCard)card).settled())return;
        Rect a=new Rect(),b=new Rect();
        if(!root.isAttachedToWindow() || !root.isShown() || !card.isAttachedToWindow()
                || card.getVisibility()!=View.VISIBLE || Math.abs(card.getTranslationY())>1f
                || !card.getGlobalVisibleRect(a) || !root.getGlobalVisibleRect(b) || !a.intersect(b)
                || a.right-a.left<card.getWidth()-1 || a.bottom-a.top<card.getHeight()-1)return;
        visible=true;
    }
    void clear(){
        generation++;FrameLayout old=root;View oldCard=card;
        root=null;card=null;callerView=null;layout=null;answer=null;reject=null;visible=false;renderQueued=false;leaving=false;call=0;
        if(oldCard instanceof CcncCard)((CcncCard)oldCard).still();
        else if(oldCard!=null)try{oldCard.animate().cancel();}catch(RuntimeException ignored){}
        if(old!=null)try{windows.remove(old);}catch(RuntimeException | LinkageError ignored){}
        BluetoothConnectionNotice.quit(place);
    }
}
