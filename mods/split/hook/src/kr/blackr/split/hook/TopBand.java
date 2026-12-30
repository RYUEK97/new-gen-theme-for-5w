/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.content.res.ColorStateList;
import android.database.ContentObserver;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Process;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.widget.ImageView;
import android.widget.TextView;
import hmgapi.hook.Bridge;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.MethodHook;
import hmgapi.hook.ModContext;
import java.io.File;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * The stock status band (back, home, menu, the clock, the date, the signs; 0..90 of every screen that has it) always dark, as
 * the real ccNC is by day and by night: 테마 설정 > 스타일 > "상단바 늘 어둡게" (app TopBarLook; on with the ccNC style unless
 * switched off). The band stays the stock's own: nothing is moved, shown, hidden or pressed; only its ground, the colour of its
 * letters and signs, and the look of a pressed key (the sign at 60 %, nothing behind it) are ours. It changes by itself (the
 * clock, a sign, day and night), so it is gone over before each of its drawings: whatever the stock has just put there is
 * dark before anyone sees it. What a picture needs is read off the picture itself, not off day or night, so the moment of the
 * change needs no care. Whatever goes wrong: the stock's band, for the rest of this life of SystemUI.
 */
final class TopBand {
    static final String TAG="TopBand",PACKAGE="com.android.systemui",METHOD="top_bar";
    static final Uri LOOK=Uri.withAppendedPath(ConfigLink.CONFIG,"top-bar");
    /** In SystemUI's own data: the last answer was "dark" (the band is drawn before the settings app is up). */
    static final String LAST="new-gen-theme-top-bar";
    private static final String BAND="com.android.systemui.statusbar.avn.AvnStatusBarWindowView";
    /** The band proper; the window can be taller while something hangs down from it. */
    private static final int HIGH=90;
    private static TopBand only;

    private final ModContext mod;private final Handler ui=new Handler(Looper.getMainLooper()),worker;private final ConfigLink link;private final File last;
    private boolean wanted,failed,away,dark;private ViewGroup band;
    private final Map<View,Drawable> grounds=new IdentityHashMap<View,Drawable>();
    private final Map<TextView,ColorStateList> inks=new IdentityHashMap<TextView,ColorStateList>(),worn=new IdentityHashMap<TextView,ColorStateList>();
    private final Map<View,String> names=new IdentityHashMap<View,String>();
    private final Map<ImageView,ColorFilter> signs=new IdentityHashMap<ImageView,ColorFilter>();
    private final Map<View,Drawable> under=new IdentityHashMap<View,Drawable>();
    private final Map<View,Float> pressed=new IdentityHashMap<View,Float>();
    private final List<Object[]> glows=new ArrayList<Object[]>();private final Map<Class<?>,Field[]> glowFields=new HashMap<Class<?>,Field[]>();

    private final Map<Drawable,Integer> kinds=new WeakHashMap<Drawable,Integer>();
    private final ColorFilter plain=new PorterDuffColorFilter(TopBandRule.INK,PorterDuff.Mode.SRC_IN),turned=new ColorMatrixColorFilter(TopBandRule.turned()),
            corners=new PorterDuffColorFilter(TopBandRule.GROUND,PorterDuff.Mode.SRC_ATOP);
    private final Bitmap probe=Bitmap.createBitmap(24,24,Bitmap.Config.ARGB_8888);private final Canvas probing=new Canvas(probe);private final int[] pixels=new int[24*24];

    static synchronized void install(ModContext mod,LoadedApp app){
        if(only!=null||app==null||!PACKAGE.equals(app.processName))return;
        try{
            if(!mod.enabled())return;
            // The keyguard is the first package in SystemUI's process, and the engine tells only of the first (see StartScreens).
            Context systemUi=PACKAGE.equals(app.packageName)?app.context:app.context.createPackageContext(PACKAGE,Context.CONTEXT_INCLUDE_CODE|Context.CONTEXT_IGNORE_SECURITY);
            only=new TopBand(mod,app.context,systemUi);
        }catch(Exception | LinkageError e){try{mod.log("top band: the stock's own: "+e);}catch(RuntimeException ignored){}}
    }
    /** The start screens dress the band themselves while they are shown (StartBand): ours steps aside for that time. */
    static void aside(boolean yes){
        TopBand t=only;if(t==null||t.away==yes)return;
        t.away=yes;t.apply();
    }
    private static Context held;
    private TopBand(ModContext mod,Context context,Context systemUi)throws Exception{
        this.mod=mod;held=systemUi;
        last=new File(context.getFilesDir(),LAST);wanted=last.exists();
        Bridge.hookMethod(Class.forName(BAND,false,systemUi.getClassLoader()).getDeclaredMethod("onAttachedToWindow"),new MethodHook(){
            @Override protected void afterHookedMethod(Param p){
                if(failed||p.getThrowable()!=null||!(p.thisObject instanceof ViewGroup))return;
                try{stock();band=(ViewGroup)p.thisObject;apply();}catch(RuntimeException | LinkageError e){fail(e);}
            }
        });
        HandlerThread thread=new HandlerThread("top-band",Process.THREAD_PRIORITY_BACKGROUND);thread.start();worker=new Handler(thread.getLooper());
        link=new ConfigLink(context);
        context.getContentResolver().registerContentObserver(LOOK,false,new ContentObserver(worker){@Override public void onChange(boolean self){question.run();}});
        worker.postDelayed(question,wanted?6000:2500);
    }
    /** On the worker. No answer (the settings app is being put in, or is not up yet): the last one stays, asked again later. */
    private final Runnable question=new Runnable(){@Override public void run(){
        worker.removeCallbacks(this);
        try{
            Bundle b=link.call(METHOD,null);
            if(b==null||!b.containsKey("dark")){worker.postDelayed(this,15000);return;}
            final boolean yes=b.getBoolean("dark",false);
            if(!yes)last.delete();else if(!last.exists())last.createNewFile();
            ui.post(new Runnable(){@Override public void run(){if(yes!=wanted){wanted=yes;Log.i(TAG,yes?"dark":"stock");apply();}}});
        }catch(Exception e){worker.postDelayed(this,15000);}
    }};
    private void fail(Throwable why){
        if(failed)return;
        failed=true;Log.w(TAG,"the stock's band",why);
        try{mod.log("top band: the stock's own because of "+why);}catch(RuntimeException ignored){}
        try{stock();}catch(RuntimeException | LinkageError ignored){}
    }
    private void apply(){
        if(band==null)return;
        try{if(wanted&&!away&&!failed)dark();else stock();}catch(RuntimeException | LinkageError e){fail(e);}
    }

    private final ViewTreeObserver.OnPreDrawListener before=new ViewTreeObserver.OnPreDrawListener(){
        @Override public boolean onPreDraw(){
            if(dark)try{over();}catch(RuntimeException | LinkageError e){fail(e);}
            return true;
        }
    };
    private void dark(){
        if(dark)return;
        dark=true;over();
        band.getViewTreeObserver().addOnPreDrawListener(before);band.invalidate();
        if("1".equals(property("debug.c5g.band")))tell(band,"");
    }
    /** Everything as the stock last wanted it. */
    private void stock(){
        if(!dark||band==null)return;
        dark=false;
        try{band.getViewTreeObserver().removeOnPreDrawListener(before);}catch(RuntimeException ignored){}
        for(Map.Entry<View,Drawable> e:grounds.entrySet())try{Drawable now=e.getKey().getBackground();if(now instanceof Ground||now==null)background(e.getKey(),e.getValue());}catch(RuntimeException ignored){}
        for(Map.Entry<TextView,ColorStateList> e:inks.entrySet())try{if(e.getKey().getTextColors()==worn.get(e.getKey()))e.getKey().setTextColor(e.getValue());}catch(RuntimeException ignored){}
        for(Map.Entry<ImageView,ColorFilter> e:signs.entrySet())try{if(ours(e.getKey().getColorFilter()))e.getKey().setColorFilter(e.getValue());}catch(RuntimeException ignored){}
        for(Map.Entry<View,Drawable> e:under.entrySet())try{e.getValue().setColorFilter(null);e.getKey().invalidate();}catch(RuntimeException ignored){}
        for(Map.Entry<View,Float> e:pressed.entrySet())try{e.getKey().setAlpha(e.getValue());}catch(RuntimeException ignored){}
        for(Object[] g:glows)try{Field f=(Field)g[1];if(f.get(g[0]) instanceof Unlit)f.set(g[0],g[2]);}catch(Exception ignored){}
        grounds.clear();inks.clear();worn.clear();signs.clear();under.clear();pressed.clear();glows.clear();kinds.clear();names.clear();band.invalidate();
    }
    private boolean ours(ColorFilter f){return f!=null&&(f==plain||f==turned||f==corners);}
    /** A new background must not bring its own inner margins along. */
    private static void background(View v,Drawable d){int l=v.getPaddingLeft(),t=v.getPaddingTop(),r=v.getPaddingRight(),b=v.getPaddingBottom();v.setBackground(d);v.setPadding(l,t,r,b);}

    private void over(){
        if(!(band.getBackground() instanceof Ground)){grounds.put(band,band.getBackground());background(band,new Ground());}
        for(int i=0;i<band.getChildCount();i++){
            View inner=band.getChildAt(i);
            if(inner.getVisibility()!=View.VISIBLE||inner.getHeight()>HIGH+10||inner.getTop()>=HIGH)continue;   // something that hangs down from the band: the stock's
            // The band proper has a flat background of its own over that of its window.
            if(inner.getWidth()>=band.getWidth()&&inner.getBackground()!=null){grounds.put(inner,inner.getBackground());background(inner,null);}
            over(inner,false);
        }
    }
    private void over(View v,boolean held){
        if(v.getVisibility()!=View.VISIBLE)return;
        // A key under a finger: the same sign at 60 %, and none of the stock's light behind it.
        if(v.isClickable()&&!held){
            unlit(v);
            if(v.isPressed()){
                held=true;
                if(!pressed.containsKey(v)){pressed.put(v,v.getAlpha());v.setAlpha(v.getAlpha()*TopBandRule.PRESSED);}
            }else{Float was=pressed.remove(v);if(was!=null)v.setAlpha(was);}
        }
        if(v instanceof TextView){
            TextView t=(TextView)v;ColorStateList now=t.getTextColors(),own=worn.get(t);
            // The stock's colour for what the view is now (off stays dimmer), not its colour for a pressed one: that is the 60 %.
            ColorStateList stock=now==own&&inks.containsKey(t)?inks.get(t):now;
            int is=stock.getColorForState(v.isEnabled()?ENABLED:OFF,stock.getDefaultColor()),want=TopBandRule.letters(is);
            if(!name(v).equals("aqi_value")&&(now==own?want!=now.getDefaultColor():want!=is||stock.isStateful())){   // the colour of the air's number says something
                ColorStateList mine=ColorStateList.valueOf(want);inks.put(t,stock);worn.put(t,mine);t.setTextColor(mine);
            }
            // The menu button has letters nobody sees and its sign as a background.
            Drawable sign=v.getBackground();
            if(sign!=null&&under.get(v)!=sign){
                int kind=kind(sign,null);under.put(v,sign);
                if(kind!=TopBandRule.LEAVE){sign.mutate().setColorFilter(kind==TopBandRule.PLAIN?plain:turned);v.invalidate();}
            }
        }else if(v instanceof ImageView){
            ImageView i=(ImageView)v;String name=name(v);Drawable d=i.getDrawable();
            if(d==null||name.equals("dimCover")||name.startsWith("profile_icon")&&!name.equals("profile_icon_mask"))return;
            ColorFilter has=i.getColorFilter(),want;
            // The square around the driver's round picture has the colour of the stock's flat background.
            if(name.equals("profile_icon_mask"))want=corners;
            else{int kind=kind(d,ours(has)?has:null);want=kind==TopBandRule.PLAIN?plain:kind==TopBandRule.MIXED?turned:null;}
            if(want!=null&&has!=want){if(!signs.containsKey(i))signs.put(i,ours(has)?null:has);i.setColorFilter(want);}
            else if(want==null&&ours(has))i.setColorFilter(signs.get(i));
        }else if(v instanceof ViewGroup){
            ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)over(g.getChildAt(i),held);
        }
    }
    private static final int[] ENABLED={android.R.attr.state_enabled},OFF={};
    /** What the picture needs, looked at once as the stock draws it. worn: our filter that it wears now, taken off for the look. */
    private int kind(Drawable d,ColorFilter worn){
        Drawable now=d.getCurrent()==null?d:d.getCurrent();
        Integer known=kinds.get(now);if(known!=null)return known;
        int kind=TopBandRule.LEAVE;
        Rect place=d.copyBounds();
        try{
            if(worn!=null)d.setColorFilter(null);
            probe.eraseColor(0);d.setBounds(0,0,24,24);d.draw(probing);
            probe.getPixels(pixels,0,24,0,0,24,24);kind=TopBandRule.picture(pixels);
        }finally{d.setBounds(place);if(worn!=null)d.setColorFilter(worn);}
        kinds.put(now,kind);return kind;
    }
    /**
     * The stock's keys draw a light of their own behind the sign while pressed (as Android's KeyButtonView does): a picture kept
     * in a member of the key's class. In its place comes one of the same size that draws nothing; the key itself works as before.
     */
    private void unlit(View v){
        Class<?> type=v.getClass();
        if(type.getName()==null||!type.getName().startsWith(PACKAGE))return;
        Field[] fields=glowFields.get(type);
        if(fields==null){
            List<Field> found=new ArrayList<Field>();
            for(Class<?> c=type;c!=null&&c.getName().startsWith(PACKAGE);c=c.getSuperclass())for(Field f:c.getDeclaredFields())
                if(f.getType()==Drawable.class&&!java.lang.reflect.Modifier.isStatic(f.getModifiers())&&!java.lang.reflect.Modifier.isFinal(f.getModifiers()))try{f.setAccessible(true);found.add(f);}catch(RuntimeException ignored){}
            fields=found.toArray(new Field[found.size()]);glowFields.put(type,fields);
        }
        for(Field f:fields)try{Object d=f.get(v);if(d!=null&&!(d instanceof Unlit)){glows.add(new Object[]{v,f,d});f.set(v,new Unlit((Drawable)d));v.invalidate();}}catch(IllegalAccessException ignored){}
    }
    private String name(View v){
        if(v.getId()==View.NO_ID)return "";
        String n=names.get(v);
        if(n==null){try{n=v.getResources().getResourceEntryName(v.getId());}catch(RuntimeException unknown){n="";}names.put(v,n);}
        return n;
    }
    private static String property(String name){
        try{return (String)Class.forName("android.os.SystemProperties").getMethod("get",String.class,String.class).invoke(null,name,"");}catch(Exception | LinkageError e){return "";}
    }
    /** For a look at another firmware's band (setprop debug.c5g.band 1): what it is made of. */
    private void tell(View v,String in){
        Drawable b=v.getBackground(),d=v instanceof ImageView?((ImageView)v).getDrawable():null;
        Log.i(TAG,in+v.getClass().getName()+" "+name(v)+" "+v.getLeft()+","+v.getTop()+" "+v.getWidth()+"x"+v.getHeight()+(v.getVisibility()==View.VISIBLE?"":" hidden")+(v.isClickable()?" key"+java.util.Arrays.toString(glowFields.get(v.getClass())):"")
                +(b==null?"":" ground "+b.getClass().getSimpleName()+(b.isStateful()?"*":""))+(d==null?"":" picture "+d.getClass().getSimpleName()+(d.isStateful()?"*":"")+" "+kinds.get(d.getCurrent()==null?d:d.getCurrent()))
                +(v instanceof TextView?" letters "+Integer.toHexString(((TextView)v).getTextColors().getDefaultColor())+" was "+(inks.get(v)==null?"-":Integer.toHexString(inks.get(v).getDefaultColor())):""));
        if(v instanceof ViewGroup&&in.length()<16){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)tell(g.getChildAt(i),in+" ");}
    }

    /** In the place of the light behind a pressed key: as large, and nothing to see. */
    private static final class Unlit extends Drawable{
        private final Drawable of;
        Unlit(Drawable of){this.of=of;}
        @Override public void draw(Canvas c){}
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSPARENT;}
        @Override public int getIntrinsicWidth(){return of.getIntrinsicWidth();}
        @Override public int getIntrinsicHeight(){return of.getIntrinsicHeight();}
    }
    /** The bar of the real ccNC, as high as the band; below it (when the window is taller) nothing. */
    private static final class Ground extends Drawable{
        private final Paint pen=new Paint();
        @Override public void draw(Canvas c){
            Rect b=getBounds();int end=Math.min(b.bottom,b.top+HIGH);
            pen.setColor(TopBandRule.GROUND);c.drawRect(b.left,b.top,b.right,end-1,pen);
            pen.setColor(TopBandRule.LINE);c.drawRect(b.left,end-1,b.right,end,pen);
        }
        @Override public void setAlpha(int a){}
        @Override public void setColorFilter(ColorFilter f){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
        @Override public boolean getPadding(Rect r){r.set(0,0,0,0);return false;}
    }
}
