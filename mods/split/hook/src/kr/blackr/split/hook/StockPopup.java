/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.app.Activity;
import android.app.Application;
import android.app.Dialog;
import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.Resources;
import android.database.ContentObserver;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The stock centre popups in the look of the real ccNC: 테마 설정 > 스타일 > "팝업 스타일" (app PopupLook; ccNC with the ccNC
 * style unless 순정 is chosen, never in another style). Nearly every stock program shows its popups with Android's own
 * AlertDialog, whose page this firmware has redrawn (framework-res alert_dialog: topPanel, iconPanel, contentPanel, customPanel,
 * buttonPanel in parentPanel), and a few with com.hkmc.app.PopupDialog, which has the same panels (hkmc_alert_dialog). Both are
 * dressed here, in the program that shows them, right after Dialog.show() and before the first picture: the box, its shadow,
 * no darkening behind it, the width of the same step, the sign, the letters, the buttons, the rows of a list. The words, the
 * buttons and what they do stay the stock's. A popup shown again is undressed first, so 순정 is the stock's own again at once.
 * A small word at the bottom (Toast) gets the same box and letters and stays where it was. Whatever goes wrong: the stock's
 * popup, for the rest of this program's life.
 */
final class StockPopup {
    static final String TAG="StockPopup",METHOD="popup_look";
    static final Uri LOOK=Uri.withAppendedPath(ConfigLink.CONFIG,"popup-look");
    /** In the program's own data: the last answer was "ccnc" (the first popup may come before the settings app answers). */
    static final String LAST="new-gen-theme-popup";
    private static final String[] PANELS={"topPanel","iconPanel","contentPanel","customPanel","buttonPanel"},BUTTONS={"button1","button2","button3"};
    private static StockPopup only;

    private final ModContext mod;private final Context context;private final Handler ui=new Handler(Looper.getMainLooper());
    private Handler worker;private ConfigLink link;private File last;
    private volatile boolean wanted,failed;private boolean asked;
    private final Map<Dialog,ArrayList<Runnable>> dressed=new WeakHashMap<Dialog,ArrayList<Runnable>>();
    private final Map<String,Integer> ids=new java.util.HashMap<String,Integer>();
    /** Of a dressed popup: whether the stock wants the screen darker behind it, and the stock's width where ours is another. */
    private final Map<Dialog,int[]> windows=new WeakHashMap<Dialog,int[]>();
    /** The pages of this program that live now. */
    private final Map<Activity,Boolean> pages=new WeakHashMap<Activity,Boolean>();

    /** From StockPanelEntry.appLoaded, in every stock program. Never throws. */
    static synchronized void install(ModContext mod,LoadedApp app){
        if(only!=null||mod==null||app==null||app.context==null)return;
        String p=app.packageName;
        if(p==null||p.startsWith("kr.blackr.")||p.startsWith("dev.neev."))return;
        try{
            if(!mod.enabled())return;
            only=new StockPopup(mod,app.context);
        }catch(Exception | LinkageError e){try{mod.log("popup: the stock's own: "+e);}catch(RuntimeException ignored){}}
    }
    private StockPopup(ModContext mod,Context context)throws Exception{
        this.mod=mod;this.context=context.getApplicationContext()!=null?context.getApplicationContext():context;
        Bridge.hookMethod(Dialog.class.getDeclaredMethod("show"),new MethodHook(){
            @Override protected void afterHookedMethod(Param p){
                if(failed||p.getThrowable()!=null||!(p.thisObject instanceof Dialog)||Looper.myLooper()!=Looper.getMainLooper())return;
                Dialog d=(Dialog)p.thisObject;
                try{if(ours(d)){ask();marked();undress(d);if(wanted)dress(d);}}catch(RuntimeException | LinkageError e){fail(e,d);}
            }
        });
        Bridge.hookMethod(Dialog.class.getDeclaredMethod("onWindowAttributesChanged",WindowManager.LayoutParams.class),new MethodHook(){
            @Override protected void beforeHookedMethod(Param p){
                if(failed||p.args==null||p.args.length!=1||!(p.args[0] instanceof WindowManager.LayoutParams))return;
                int[] stock=windows.get(p.thisObject);if(stock==null)return;
                WindowManager.LayoutParams a=(WindowManager.LayoutParams)p.args[0];
                if((a.flags&WindowManager.LayoutParams.FLAG_DIM_BEHIND)!=0){stock[0]=1;a.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND;}
                int wide=PopupRule.window(a.width);
                if(wide!=a.width){stock[1]=a.width;a.width=wide;}
            }
        });
        if(this.context instanceof Application)((Application)this.context).registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks(){
            @Override public void onActivityCreated(Activity a,Bundle b){pages.put(a,Boolean.TRUE);}
            @Override public void onActivityStarted(Activity a){started(a);}
            @Override public void onActivityResumed(Activity a){}
            @Override public void onActivityPaused(Activity a){}
            @Override public void onActivityStopped(Activity a){}
            @Override public void onActivitySaveInstanceState(Activity a,Bundle b){}
            @Override public void onActivityDestroyed(Activity a){pages.remove(a);}
        });
        Bridge.hookMethod(Toast.class.getDeclaredMethod("show"),new MethodHook(){
            @Override protected void beforeHookedMethod(Param p){
                if(failed||!(p.thisObject instanceof Toast)||Looper.myLooper()!=Looper.getMainLooper())return;
                try{ask();marked();word((Toast)p.thisObject);}catch(RuntimeException | LinkageError e){fail(e,null);}
            }
        });
    }
    private static boolean ours(Dialog d){
        for(Class<?> c=d.getClass();c!=null&&c!=Dialog.class;c=c.getSuperclass()){
            String n=c.getName();
            if("android.app.AlertDialog".equals(n)||"com.hkmc.app.PopupDialog".equals(n))return true;
        }
        return false;
    }
    private void fail(Throwable why,Dialog d){
        if(failed)return;
        failed=true;Log.w(TAG,"the stock's popups",why);
        try{mod.log("popup: the stock's own because of "+why);}catch(RuntimeException ignored){}
        if(d!=null)try{undress(d);}catch(RuntimeException | LinkageError ignored){}
    }

    /** The settings app's two files (PopupLook.keep): which one is there says the choice of this very moment. Neither: as asked. */
    static String marks="/data/data/kr.blackr.customsplit/files/popup-";
    private void marked(){
        try{
            boolean ccnc=new File(marks+"ccnc").exists(),stock=new File(marks+"stock").exists();
            if(ccnc!=stock)wanted=ccnc;
        }catch(RuntimeException unreadable){}
    }
    /** The first popup of this program: from then on the choice is listened to. Nothing is asked by a program that shows none. */
    private void ask(){
        if(asked)return;
        asked=true;
        try{
            last=new File(context.getFilesDir(),LAST);wanted=last.exists();
            HandlerThread thread=new HandlerThread("popup-look",Process.THREAD_PRIORITY_BACKGROUND);thread.start();worker=new Handler(thread.getLooper());
            link=new ConfigLink(context);
            context.getContentResolver().registerContentObserver(LOOK,false,new ContentObserver(worker){@Override public void onChange(boolean self){question.run();}});
            worker.post(question);
        }catch(RuntimeException e){Log.w(TAG,"no choice",e);}
    }
    /** On the worker. No answer: the last one stays, asked again later. */
    private final Runnable question=new Runnable(){@Override public void run(){
        worker.removeCallbacks(this);
        try{
            Bundle b=link.call(METHOD,null);
            if(b==null||!b.containsKey("ccnc")){worker.postDelayed(this,15000);return;}
            final boolean yes=b.getBoolean("ccnc",false);
            if(!yes)last.delete();else if(!last.exists())last.createNewFile();
            ui.post(new Runnable(){@Override public void run(){
                if(yes==wanted||failed)return;
                wanted=yes;Log.i(TAG,yes?"ccnc":"stock");
                // The one that is up now, too: the very first popup of a program comes before the answer.
                for(Dialog d:new ArrayList<Dialog>(dressed.keySet()))try{undress(d);}catch(RuntimeException | LinkageError e){fail(e,null);}
                if(yes)for(Dialog d:new ArrayList<Dialog>(seen.keySet()))if(d.isShowing())try{dress(d);}catch(RuntimeException | LinkageError e){fail(e,d);}
            }});
        }catch(Exception e){worker.postDelayed(this,15000);}
    }};
    private final Map<Dialog,Boolean> seen=new WeakHashMap<Dialog,Boolean>();

    private View find(View root,String name){
        Integer id=ids.get(name);
        if(id==null){id=Resources.getSystem().getIdentifier(name,"id","android");ids.put(name,id);}
        return id==0?null:root.findViewById(id);
    }
    private static boolean shown(View v){return v!=null&&v.getVisibility()==View.VISIBLE;}

    private void undress(Dialog d){
        seen.put(d,Boolean.TRUE);
        ArrayList<Runnable> undo=dressed.remove(d);
        if(undo==null)return;
        for(int i=undo.size()-1;i>=0;i--)undo.get(i).run();
    }
    private void dress(final Dialog d){
        final Window w=d.getWindow();View decor=w==null?null:w.peekDecorView();
        final View parent=decor==null?null:find(decor,"parentPanel");
        if(parent==null)return;   // a page of the program's own
        final ArrayList<Runnable> undo=new ArrayList<Runnable>();dressed.put(d,undo);
        final Drawable behind=decor.getBackground();
        undo.add(new Runnable(){@Override public void run(){w.setBackgroundDrawable(behind);}});
        w.setBackgroundDrawable(new ColorDrawable(0));
        // Nothing darker behind it and the real width of the same step: whenever the window is told what it is to be (the hook
        // on onWindowAttributesChanged; many programs set width and darkness themselves in the lines after show()).
        final int[] stock=new int[2];windows.put(d,stock);
        undo.add(new Runnable(){@Override public void run(){
            windows.remove(d);
            WindowManager.LayoutParams n=w.getAttributes();
            if(stock[0]!=0)n.flags|=WindowManager.LayoutParams.FLAG_DIM_BEHIND;
            if(stock[1]!=0&&n.width==PopupRule.window(stock[1]))n.width=stock[1];
            w.setAttributes(n);
        }});
        w.setAttributes(w.getAttributes());
        // This firmware's Dialog remembers at show() that the screen is to be darker and makes it so itself each time the popup
        // gets the focus (android.app.Dialog.isDimBehind, onWindowFocusChanged): not while it is dressed.
        try{
            final Field dim=Dialog.class.getDeclaredField("isDimBehind");dim.setAccessible(true);
            if(dim.getBoolean(d)){
                final View top=decor;
                undo.add(new Runnable(){@Override public void run(){
                    try{dim.setBoolean(d,true);}catch(Exception | LinkageError ignored){}
                    darker(d,w,top,true);
                }});
                dim.setBoolean(d,false);
            }
        }catch(Exception | LinkageError other){}   // another firmware: Android's own Dialog darkens by the window's flag alone
        darker(d,w,decor,false);
        // A page that is there for the popup alone (floating, darkening the screen itself): not darker either.
        for(Activity page:new ArrayList<Activity>(pages.keySet()))page(page,w,undo,false);
        for(String name:PANELS){View v=find(decor,name);if(v!=null){ground(v,null,undo);pad(v,0,0,0,0,undo);}}
        ground(parent,new PopupArt.Box(),undo);pad(parent,PopupRule.SHADOW,PopupRule.SHADOW,PopupRule.SHADOW,PopupRule.SHADOW,undo);

        View iconPanel=find(decor,"iconPanel");boolean sign=shown(iconPanel);
        if(sign){
            View v=find(decor,"iconView");if(v==null)v=find(decor,"hkmc_icon");
            if(v instanceof ImageView)sign((ImageView)v,undo);
        }
        int count=0;Button one=null;
        for(String name:BUTTONS){
            View v=find(decor,name);
            if(!(v instanceof Button)||!shown(v))continue;
            final Button b=(Button)v;count++;one=b;
            ground(b,PopupArt.button(),undo);pad(b,0,0,0,0,undo);letters(b,PopupRule.LETTERS,undo);high(b,PopupRule.BUTTON_HIGH,undo);
        }
        if(one!=null&&one.getParent() instanceof View){
            int top=PopupRule.BUTTON_BAND-PopupRule.BUTTON_HIGH-PopupRule.BUTTON_EDGE;
            pad((View)one.getParent(),PopupRule.BUTTON_EDGE,top,PopupRule.BUTTON_EDGE,PopupRule.BUTTON_EDGE,undo);
            for(String name:new String[]{"button1RightSpacer","button3RightSpacer"}){View v=find(decor,name);if(shown(v))wide(v,PopupRule.BUTTON_GAP,undo);}
        }
        View title=find(decor,"alertTitle");
        if(title instanceof TextView&&shown(find(decor,"topPanel")))letters((TextView)title,0,undo);
        View message=find(decor,"message");
        if(message instanceof TextView&&message.getParent()!=null){
            final TextView m=(TextView)message;final float extra=m.getLineSpacingExtra(),times=m.getLineSpacingMultiplier();
            final boolean room=m.getIncludeFontPadding();
            undo.add(new Runnable(){@Override public void run(){m.setLineSpacing(extra,times);m.setIncludeFontPadding(room);}});
            m.setIncludeFontPadding(false);
            letters(m,PopupRule.LETTERS,undo);
            m.setLineSpacing(PopupRule.ROW-m.getPaint().getFontMetricsInt(null),1);
            pad(m,0,0,0,0,undo);
            View scroll=find(decor,"scrollView");
            if(scroll!=null)pad(scroll,PopupRule.BESIDE,sign?PopupRule.UNDER_SIGN:PopupRule.NO_SIGN,PopupRule.BESIDE,count>0?PopupRule.OVER_BUTTONS:PopupRule.NO_BUTTONS,undo);
        }
        // What the program has put in itself (a list, a page of its own): the stock's dark letters would not be read on the box.
        for(String name:new String[]{"contentPanel","customPanel"}){View v=find(decor,name);if(v instanceof ViewGroup)inside((ViewGroup)v,message,undo);}
        parent.requestLayout();
    }

    /** A floating page that darkens the screen itself, of a program with a dressed popup up: not darker while that one is dressed. */
    private void page(Activity page,Window popup,ArrayList<Runnable> undo,boolean made){
        final Window pw=page.isFinishing()?null:page.getWindow();
        if(pw==null||pw==popup)return;
        // What the page's own theme says (floating, darker) is read when its frame is made: after onCreate that is safe to ask for.
        if(made)pw.getDecorView();
        if(pw.peekDecorView()==null||!pw.isFloating()||(pw.getAttributes().flags&WindowManager.LayoutParams.FLAG_DIM_BEHIND)==0)return;
        undo.add(new Runnable(){@Override public void run(){pw.addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);}});
        pw.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
    }
    /** A page that starts: a popup shown in its onCreate was dressed before the page was known here. */
    private void started(Activity a){
        pages.put(a,Boolean.TRUE);
        if(failed)return;
        try{
            for(Map.Entry<Dialog,ArrayList<Runnable>> e:new ArrayList<Map.Entry<Dialog,ArrayList<Runnable>>>(dressed.entrySet()))
                if(e.getKey().isShowing()){page(a,e.getKey().getWindow(),e.getValue(),true);return;}
        }catch(RuntimeException | LinkageError e){fail(e,null);}
    }
    /** The popup that is up now: darker behind it as the stock has it (its theme's amount), or not. */
    private void darker(Dialog d,Window w,View decor,boolean yes){
        if(!d.isShowing()||!(decor.getLayoutParams() instanceof WindowManager.LayoutParams)||!decor.hasWindowFocus())return;
        WindowManager.LayoutParams p=(WindowManager.LayoutParams)decor.getLayoutParams();
        boolean now=(p.flags&WindowManager.LayoutParams.FLAG_DIM_BEHIND)!=0;
        if(now==yes)return;
        if(yes){
            TypedValue amount=new TypedValue();
            if(!d.getContext().getTheme().resolveAttribute(android.R.attr.backgroundDimAmount,amount,true))return;
            p.dimAmount=amount.getFloat();p.flags|=WindowManager.LayoutParams.FLAG_DIM_BEHIND;
        }else{p.dimAmount=0;p.flags&=~WindowManager.LayoutParams.FLAG_DIM_BEHIND;}
        w.getWindowManager().updateViewLayout(decor,p);
    }
    private void ground(final View v,Drawable d,ArrayList<Runnable> undo){
        final Drawable was=v.getBackground();final int l=v.getPaddingLeft(),t=v.getPaddingTop(),r=v.getPaddingRight(),b=v.getPaddingBottom();
        undo.add(new Runnable(){@Override public void run(){v.setBackgroundDrawable(was);v.setPadding(l,t,r,b);}});
        v.setBackgroundDrawable(d);v.setPadding(l,t,r,b);
    }
    private void pad(final View v,int left,int top,int right,int bottom,ArrayList<Runnable> undo){
        final int l=v.getPaddingLeft(),t=v.getPaddingTop(),r=v.getPaddingRight(),b=v.getPaddingBottom();
        undo.add(new Runnable(){@Override public void run(){v.setPadding(l,t,r,b);}});
        v.setPadding(left,top,right,bottom);
    }
    private void high(final View v,int px,ArrayList<Runnable> undo){
        final ViewGroup.LayoutParams p=v.getLayoutParams();if(p==null)return;
        final int was=p.height;
        undo.add(new Runnable(){@Override public void run(){p.height=was;v.requestLayout();}});
        p.height=px;v.requestLayout();
    }
    private void wide(final View v,int px,ArrayList<Runnable> undo){
        final ViewGroup.LayoutParams p=v.getLayoutParams();if(p==null)return;
        final int was=p.width;
        undo.add(new Runnable(){@Override public void run(){p.width=was;v.requestLayout();}});
        p.width=px;v.requestLayout();
    }
    /** The real grey, the stock's off kept as the real 30 %; px 0 keeps the size. */
    private void letters(final TextView v,int px,ArrayList<Runnable> undo){
        final ColorStateList was=v.getTextColors();final float size=v.getTextSize();
        undo.add(new Runnable(){@Override public void run(){v.setTextColor(was);v.setTextSize(TypedValue.COMPLEX_UNIT_PX,size);}});
        v.setTextColor(PopupArt.ink());
        if(px>0)v.setTextSize(TypedValue.COMPLEX_UNIT_PX,px);
        face(v,undo);
    }

    private void sign(final ImageView v,ArrayList<Runnable> undo){
        final Drawable was=v.getDrawable();if(was==null)return;
        int kind=-1;
        String[][] known={{"co_ic_info","0"},{"pop_icon_i","0"},{"co_ic_question","3"},{"co_ic_battery_warning","2"}};
        for(String[] k:known){
            int id=Resources.getSystem().getIdentifier(k[0],"drawable","android");if(id==0)continue;
            Drawable stock=v.getResources().getDrawable(id);
            if(stock!=null&&stock.getConstantState()!=null&&stock.getConstantState().equals(was.getConstantState())){kind=Integer.parseInt(k[1]);break;}
        }
        if(kind<0)return;
        final ImageView.ScaleType scale=v.getScaleType();
        undo.add(new Runnable(){@Override public void run(){v.setScaleType(scale);v.setImageDrawable(was);}});
        v.setScaleType(ImageView.ScaleType.CENTER);v.setImageDrawable(new PopupArt.Sign(kind));
    }
    /** Letters in the stock's greys become the real grey, a colour that says something stays; a list gets the real line and rows. */
    private void inside(ViewGroup g,View done,final ArrayList<Runnable> undo){
        if(g instanceof ListView){
            final ListView list=(ListView)g;final Drawable line=list.getDivider(),held=list.getSelector();final int thick=list.getDividerHeight();
            undo.add(new Runnable(){@Override public void run(){list.setOnHierarchyChangeListener(null);list.setDivider(line);list.setDividerHeight(thick);list.setSelector(held);}});
            list.setDivider(new ColorDrawable(PopupRule.ROW_LINE));list.setDividerHeight(1);list.setSelector(PopupArt.row());
            // Rows come and go while the list moves: each is dressed when it comes (a row of before keeps what it got).
            list.setOnHierarchyChangeListener(new ViewGroup.OnHierarchyChangeListener(){
                @Override public void onChildViewAdded(View p,View child){try{row(child,undo);}catch(RuntimeException ignored){}}
                @Override public void onChildViewRemoved(View p,View child){}
            });
            for(int i=0;i<list.getChildCount();i++)row(list.getChildAt(i),undo);
            return;
        }
        for(int i=0;i<g.getChildCount();i++){
            View c=g.getChildAt(i);
            if(c==done||c instanceof Button)continue;
            if(c instanceof ViewGroup)inside((ViewGroup)c,done,undo);
            else if(c instanceof TextView)grey((TextView)c,undo);
        }
    }
    private final Map<View,Boolean> rows=new WeakHashMap<View,Boolean>();
    private void row(final View v,ArrayList<Runnable> undo){
        if(rows.put(v,Boolean.TRUE)!=null)return;
        undo.add(new Runnable(){@Override public void run(){rows.remove(v);}});
        if(v.getBackground()!=null)ground(v,null,undo);
        if(v instanceof TextView)grey((TextView)v,undo);
        else if(v instanceof ViewGroup)inside((ViewGroup)v,null,undo);
    }
    private void grey(final TextView v,ArrayList<Runnable> undo){
        final ColorStateList was=v.getTextColors();if(was==null)return;
        int now=was.getDefaultColor();
        if(TopBandRule.letters(now)==now)return;   // a colour, or nothing to see
        undo.add(new Runnable(){@Override public void run(){v.setTextColor(was);}});
        v.setTextColor(PopupArt.ink());
        face(v,undo);
    }
    /** Our typeface on the popup's own words (Asta Sans unless the settings say 순정: then nothing changes), given back with the rest. */
    private void face(final TextView v,ArrayList<Runnable> undo){
        final android.graphics.Typeface was=v.getTypeface();
        final android.graphics.Typeface ours=kr.blackr.split.core.Fonts.pick(was!=null&&was.isBold(),was);
        if(ours==was)return;
        undo.add(new Runnable(){@Override public void run(){v.setTypeface(was);}});
        v.setTypeface(ours);
    }

    /** Android's small word at the bottom: the stock's frame becomes the box, its letters the real grey. Where and how long: the stock's. */
    private final Map<View,Boolean> words=new WeakHashMap<View,Boolean>();
    private void word(Toast t){
        View v=t.getView();if(v==null)return;
        View m=v.findViewById(android.R.id.message);
        if(!(m instanceof TextView)||m.getParent()!=v)return;   // a page of the program's own
        if(!wanted){
            Object[] was=(Object[])v.getTag(0x7f0b5c01);if(was==null)return;
            v.setTag(0x7f0b5c01,null);words.remove(v);
            v.setBackgroundDrawable((Drawable)was[0]);v.setPadding((Integer)was[1],(Integer)was[2],(Integer)was[3],(Integer)was[4]);
            ((TextView)m).setTextColor((ColorStateList)was[5]);((TextView)m).setShadowLayer((Float)was[6],0,0,(Integer)was[7]);
            return;
        }
        if(words.put(v,Boolean.TRUE)!=null)return;
        TextView text=(TextView)m;
        v.setTag(0x7f0b5c01,new Object[]{v.getBackground(),v.getPaddingLeft(),v.getPaddingTop(),v.getPaddingRight(),v.getPaddingBottom(),text.getTextColors(),text.getShadowRadius(),text.getShadowColor()});
        int l=v.getPaddingLeft(),top=v.getPaddingTop(),r=v.getPaddingRight(),b=v.getPaddingBottom();
        v.setBackgroundDrawable(new PopupArt.Box());v.setPadding(l,top,r,b);
        text.setTextColor(PopupRule.INK);text.setShadowLayer(0,0,0,0);text.setGravity(Gravity.CENTER);
    }
}
