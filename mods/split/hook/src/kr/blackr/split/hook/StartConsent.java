/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The stock consent screen (SystemUI's mobis_consent_screen) with the colours, places and sizes of the ccNC. It is a legal
 * step: its notice, its buttons, what they do, whom one can choose and the stock's own time-out are not touched. The views
 * stay the stock's and stay in their parents (where the ccNC has another word, or a sign for it, that is drawn behind letters
 * nobody sees); only sizes, margins, colours and pictures change, so every press goes the
 * stock's way. Every number is a pixel of the 1920x720 screen; the window begins at 90.
 */
final class StartConsent {
    static final int TOP=90;
    /** consent_bg lies 9 px inside the window at the left and the right. */
    private static final int EDGE=9,INNER=1902;
    private static final int CELL=448,CHOSEN=234,PICTURE=220,OTHER=190;
    /** In the order of the stock's own numbers: 0 is the guest. */
    private static final String[] WHO={"driver3","driver1","driver2"};
    private final ViewGroup root;private final StartUndo undo=new StartUndo();
    private boolean dressed;private StartArt.Login login;
    private static final ColorStateList UNSEEN=ColorStateList.valueOf(0);
    private final android.os.Handler ui=new android.os.Handler(android.os.Looper.getMainLooper());
    /** Ten pictures a second, only while there is something to count or a finger on the button. */
    private final Runnable tick=new Runnable(){@Override public void run(){if(!dressed||login==null)return;login.invalidateSelf();if(login.counts())ui.postDelayed(this,busy?33:100);}};
    private boolean busy;
    void busy(){if(login==null||busy)return;busy=true;login.busy();ui.removeCallbacks(tick);ui.post(tick);}
    /** When the stock goes on by itself (uptime); 0: not now. */
    void count(long until){if(login==null||busy)return;ui.removeCallbacks(tick);login.until(until);if(until>0)ui.postDelayed(tick,100);}
    private StartConsent(ViewGroup root){this.root=root;}
    boolean of(Object screen){return dressed&&screen==root;}

    private static final Map<String,Integer> IDS=new ConcurrentHashMap<String,Integer>();
    private static final String[] FRAME={"userprofile_layout","profile_layout_vertical_line","consent_info_box","consent_info","consent_confirm","consent_locale_settings"},
            PARTS={"","_name","_image","_add","_disable","_mask"},CHOSEN_PARTS={"","_name","_image","_add","_mask","_image_line","_nudge"};
    /** Looking up a name takes its time: done beside the main thread before the consent comes. */
    static void names(Resources r){
        for(String n:FRAME)id(r,n);
        for(String w:WHO){for(String p:PARTS)id(r,w+p);for(String p:CHOSEN_PARTS)id(r,"selected_"+w+p);}
    }
    /** Goes once through everything with views that nobody sees: Android then has the classes when the real ones come. */
    static void rehearse(Context c){
        StartUndo u=new StartUndo();FrameLayout outer=new FrameLayout(c);LinearLayout inner=new LinearLayout(c);TextView text=new TextView(c);text.setTypeface(kr.blackr.split.core.Fonts.regular(null));ImageView image=new ImageView(c);
        outer.addView(inner);inner.addView(text);inner.addView(image);
        u.background(outer,new StartArt.Backdrop(outer,TOP));u.background(text,StartArt.button(StartArt.PLATE,StartArt.PRESSED));u.row(inner,LinearLayout.VERTICAL,Gravity.TOP);u.padding(inner,0,0,0,0);
        u.place(inner,CHOSEN,CELL,0,0);u.place(image,PICTURE,PICTURE,0,0,Gravity.CENTER);u.text(text,30,StartArt.buttonInk());
        Bitmap b=Bitmap.createBitmap(8,8,Bitmap.Config.ARGB_8888);android.graphics.Canvas on=new android.graphics.Canvas(b);
        for(Drawable d:new Drawable[]{new StartArt.Person(),new StartArt.Empty(1,true),new StartArt.Login("0"),new StartArt.Globe(),new StartArt.Photo(b),new StartArt.Ring()}){u.image(image,d);d.setBounds(0,0,8,8);d.draw(on);}
        u.all();
    }
    private static int id(Resources r,String name){
        Integer id=IDS.get(name);if(id==null)IDS.put(name,id=r.getIdentifier(name,"id",StartScreens.PACKAGE));return id;
    }
    private View find(String name){
        int id=id(root.getResources(),name);
        View v=id==0?null:root.findViewById(id);
        if(v==null)throw new IllegalStateException("no "+name);
        return v;
    }

    /** Null when anything is not as it was read in the stock's files; then every view is as the stock made it. */
    static StartConsent dress(ViewGroup root,int chosen,Runnable refused){
        StartConsent c=new StartConsent(root);
        try{c.frame(refused);c.persons(chosen);c.dressed=true;return c;}
        catch(RuntimeException | LinkageError other){c.undo.all();StartScreens.say("the consent screen stays stock: "+other);return null;}
    }
    void undress(){dressed=false;ui.removeCallbacks(tick);undo.all();}

    private void frame(final Runnable refused){
        LinearLayout persons=(LinearLayout)find("userprofile_layout");
        LinearLayout both=(LinearLayout)persons.getParent();
        View hairline=find("profile_layout_vertical_line");FrameLayout right=(FrameLayout)hairline.getParent();
        final View box=find("consent_info_box");final TextView notice=(TextView)find("consent_info");
        Button agree=(Button)find("consent_confirm"),language=(Button)find("consent_locale_settings");LinearLayout buttons=(LinearLayout)agree.getParent();
        // The tree as it was read: anything else is another firmware or another car.
        if(both.getParent()!=root||right.getParent()!=both||both.indexOfChild(right)!=1||box.getParent()!=buttons.getParent()||notice.getParent()!=box||language.getParent()!=buttons
                ||persons.getVisibility()!=View.VISIBLE||root.getResources().getDisplayMetrics().widthPixels!=StartArt.WIDTH)throw new IllegalStateException("another tree");

        undo.background(root,new StartArt.Backdrop(root,TOP));undo.background(both,null);undo.background(hairline,null);
        // The right part is laid over the persons, so that the stock's own button can stand below them without another parent.
        // What it does not use itself Android hands on to the persons behind it.
        undo.row(persons,LinearLayout.HORIZONTAL,Gravity.TOP|Gravity.START);undo.padding(persons,0,0,0,0);
        undo.place(right,INNER,-1,-(212-EDGE+720),0);
        undo.place(box,834,440,990-EDGE,10);
        undo.place(notice,-1,0,0,0);((LinearLayout.LayoutParams)notice.getLayoutParams()).weight=1;
        undo.text(notice,33,ColorStateList.valueOf(StartArt.INK));
        undo.row(buttons,LinearLayout.HORIZONTAL,Gravity.TOP|Gravity.START);undo.padding(buttons,0,0,0,0);
        undo.place(buttons,-1,153,0,4);
        undo.place(agree,372,74,385-EDGE,0,Gravity.TOP);undo.place(language,90,74,1811-385-372,0,Gravity.BOTTOM);
        login=new StartArt.Login(StartScreens.english()?"Log in":"로그인");
        undo.background(agree,login);undo.background(language,new StartArt.Globe());
        for(Button b:new Button[]{agree,language}){undo.padding(b,0,0,0,0);undo.text(b,33,UNSEEN);}
        // A notice that does not fit (another language, another text) is shown the stock's way, before anything was drawn.
        notice.getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){
            @Override public boolean onPreDraw(){
                notice.getViewTreeObserver().removeOnPreDrawListener(this);
                try{
                    if(!dressed||notice.getLayout()==null)return true;
                    int need=notice.getLayout().getHeight(),room=notice.getHeight();
                    if(need<=room)return true;
                    StartScreens.say("the notice needs "+need+" of "+room+" px");refused.run();return false;
                }catch(RuntimeException | LinkageError failed){StartScreens.say("notice not measured: "+failed);return true;}
            }
        });
    }


    void persons(int chosen){
        int shown=0;for(String who:WHO)if(find(who).getVisibility()!=View.GONE||find("selected_"+who).getVisibility()!=View.GONE)shown++;
        // Two places when neither driver has a profile yet; then the stock hides the second one.
        int width=shown==2?335:240,first=shown==2?405-width/2:212;
        undo.place(find("userprofile_layout"),720+212-first,-1,first-EDGE,0);
        for(int i=0;i<WHO.length;i++){
            String who=WHO[i];
            LinearLayout other=(LinearLayout)find(who),taken=(LinearLayout)find("selected_"+who);
            boolean held=find(who+"_disable").getVisibility()==View.VISIBLE;
            cell(other,width,112);cell(taken,width,90);
            FrameLayout small=(FrameLayout)other.getChildAt(0),big=(FrameLayout)taken.getChildAt(0),inner=(FrameLayout)find("selected_"+who+"_image").getParent();
            if(inner.getParent()!=big)throw new IllegalStateException("another tree of "+who);
            undo.place(small,OTHER,OTHER,0,0,Gravity.CENTER_HORIZONTAL);undo.place(big,CHOSEN,CHOSEN,0,0,Gravity.CENTER_HORIZONTAL);undo.place(inner,PICTURE,PICTURE,0,0,Gravity.CENTER);
            // While the stock does not let the driver change, the others are fainter still.
            int alpha=held?89:179;
            for(String part:new String[]{"_image","_add","_disable","_mask"})undo.place(find(who+part),-1,-1,0,0,Gravity.CENTER);
            picture((ImageView)find(who+"_image"),i==0,alpha);picture((ImageView)find("selected_"+who+"_image"),i==0,255);
            for(String side:new String[]{who,"selected_"+who}){
                ImageView add=(ImageView)find(side+"_add");
                StartArt.Empty plus=new StartArt.Empty(i-1,side!=who);plus.setAlpha(side==who?held?64:128:255);undo.image(add,plus);
                // The square around the stock's round pictures has the colour of its flat background.
                undo.image((ImageView)find(side+"_mask"),null);
            }
            undo.image((ImageView)find(who+"_disable"),null);
            undo.image((ImageView)find("selected_"+who+"_image_line"),new StartArt.Ring());
            // The stock's red dot of an account that wants attention keeps its place at the upper right of the ring.
            if(i>0)undo.place(find("selected_"+who+"_nudge"),33,33,169,4);
            TextView name=(TextView)find(who+"_name"),chosenName=(TextView)find("selected_"+who+"_name");
            undo.place(name,-1,CELL-112-OTHER,0,0);undo.place(chosenName,-1,102,0,0);
            // As on the ccNC only the chosen one has its name under it.
            undo.text(name,30,UNSEEN);
            // Never cut: a long name gets the smaller letters, and then a second line.
            TextPaint measure=new TextPaint(chosenName.getPaint());measure.setTextSize(40);
            boolean empty=i>0&&!StartScreens.english()&&find("selected_"+who+"_add").getVisibility()==View.VISIBLE;
            undo.background(chosenName,empty?new StartArt.Word("계정 추가",40):null);
            undo.text(chosenName,measure.measureText(chosenName.getText().toString())>width-8?30:40,empty?UNSEEN:ColorStateList.valueOf(StartArt.INK));
        }
        turn(chosen,width,shown);
        if(login!=null&&chosen>=0&&chosen<=2){
            boolean setup=chosen>0&&adding(chosen);
            login.word=StartScreens.english()?setup?"Start":"Log in":setup?"시작하기":"로그인";login.invalidateSelf();
        }
    }
    /**
     * Like the ccNC (USERPROFILE_UserButtonGroup.qml): the chosen one stands in the middle of three and the others keep their
     * turn around it (guest, driver 1, driver 2 and round again). The views stay where the stock put them in their row and are
     * only shown further left or right; a press goes with them. With two places the ccNC leaves them where they are.
     */
    private void turn(int chosen,int width,int shown){
        ViewGroup row=(ViewGroup)find("userprofile_layout");
        int[] at={-1,-1,-1};int places=0;
        if(shown==3&&chosen>=0&&chosen<=2)for(int k=0;k<row.getChildCount();k++){
            View c=row.getChildAt(k);if(c.getVisibility()==View.GONE)continue;
            for(int i=0;i<WHO.length;i++)if(c==find(WHO[i])||c==find("selected_"+WHO[i]))at[i]=places;
            places++;
        }
        boolean known=places==3&&at[0]>=0&&at[1]>=0&&at[2]>=0;
        for(int i=0;i<WHO.length;i++){
            float by=known?(((i-chosen+4)%3)-at[i])*width:0;
            turned[i]=by;undo.shift(find(WHO[i]),by);undo.shift(find("selected_"+WHO[i]),by);
        }
    }
    /** What the entrance moves: the chosen one with its ring and name, the others that are seen, the words and the buttons. */
    StartEntrance.Parts parts(int chosen){
        if(!dressed||chosen<0||chosen>2)return null;
        StartEntrance.Parts p=new StartEntrance.Parts();
        p.chosen=find("selected_"+WHO[chosen]);p.ring=find("selected_"+WHO[chosen]+"_image_line");p.name=find("selected_"+WHO[chosen]+"_name");
        java.util.List<View> others=new java.util.ArrayList<View>();
        for(int i=0;i<WHO.length;i++)if(i!=chosen&&find(WHO[i]).getVisibility()==View.VISIBLE)others.add(find(WHO[i]));
        p.others=others.toArray(new View[others.size()]);
        p.words=new View[]{find("consent_info_box"),(View)find("consent_confirm").getParent()};
        p.pictureX=p.chosen.getWidth()/2;p.pictureY=90+CHOSEN/2;
        return p.chosen.getVisibility()==View.VISIBLE?p:null;
    }
    private void cell(LinearLayout cell,int width,int top){
        undo.place(cell,width,CELL,0,0);undo.row(cell,LinearLayout.VERTICAL,Gravity.TOP|Gravity.CENTER_HORIZONTAL);undo.padding(cell,0,top,0,0);
    }
    private void picture(ImageView v,boolean guest,int alpha){
        Drawable now=v.getDrawable(),ours;
        if(guest)ours=new StartArt.Person();
        else if(now instanceof StartArt.Photo)ours=((StartArt.Photo)now).other();
        else{
            Bitmap b=now instanceof BitmapDrawable?((BitmapDrawable)now).getBitmap():null;
            // A driver without a profile has none; the stock then shows the plus.
            if(now==null)return;
            if(b==null)throw new IllegalStateException("no picture");
            ours=new StartArt.Photo(b);
        }
        ours.setAlpha(alpha);undo.image(v,ours);
    }
    /** A driver without a profile was chosen: the stock goes on with its setup. */
    boolean adding(int chosen){return find("selected_"+WHO[chosen]+"_add").getVisibility()==View.VISIBLE;}
    private final float[] turned=new float[3];
    /** Where the middle of the chosen one's picture belongs on the screen, wherever the entrance shows it just now: the greeting begins there. */
    int middle(int chosen){
        try{View v=find("selected_"+WHO[chosen]+"_image_line");if(v.getWidth()<=0)return 572;
            float x=turned[chosen]+v.getWidth()/2f;for(View w=v;w!=root;w=(View)w.getParent())x+=w.getLeft();return Math.round(x);}
        catch(RuntimeException none){return 572;}
    }
    /** The screen as it is, without the chosen one: it fades while that one goes to the middle. Null when there is no room for it. */
    Bitmap rest(int chosen){
        View one=find("selected_"+WHO[chosen]);float was=one.getAlpha();
        try{
            Bitmap b=Bitmap.createBitmap(root.getWidth(),root.getHeight(),Bitmap.Config.ARGB_8888);
            one.setAlpha(0);if(login!=null)login.asAgreed=true;root.draw(new android.graphics.Canvas(b));return b;
        }catch(RuntimeException | OutOfMemoryError none){return null;}finally{one.setAlpha(was);if(login!=null)login.asAgreed=false;}
    }

    Drawable face(int chosen){
        try{
            Drawable d=((ImageView)find("selected_"+WHO[chosen]+"_image")).getDrawable();
            return d instanceof StartArt.Photo?((StartArt.Photo)d).other():chosen==0?new StartArt.Person():null;
        }catch(RuntimeException none){return null;}
    }
}
