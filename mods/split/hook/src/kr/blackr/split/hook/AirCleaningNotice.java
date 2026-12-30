/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.Rect;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.SystemClock;
import android.os.Bundle;
import android.net.Uri;
import android.content.Context;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.lang.reflect.Method;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


final class AirCleaningNotice {
    private FrameLayout source;
    private ViewGroup host;
    private View card;
    private TextView body;





    private FrameLayout shell;
    private BluetoothNoticeWindow port;
    /** Its place among the cards at the top right. It never leaves for a new one: the stock OSD would come back. */
    private final BluetoothConnectionNotice.Place place=new BluetoothConnectionNotice.Place(){
        @Override void move(int y){if(port!=null && shell!=null)port.move(shell,y);}
    };
    private View stockRoot;
    private final java.util.ArrayList<View> hiddenChildren=new java.util.ArrayList<>();
    private final java.util.ArrayList<Float> childAlphas=new java.util.ArrayList<>();
    private Drawable hiddenHostBackground;
    private boolean hostBackgroundOwned;
    private FrameLayout blockedSource;
    private Runnable visibilityDeadline;
    private boolean stockSuppressed;
    private boolean rendered;
    private long lastDrawAt;
    private boolean exiting;
    private String message;
    private int inset;
    private int panelHeight;
    private boolean rounded;
    private boolean light;
    private final ExecutorService configWorker=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"air-notice-config");t.setDaemon(true);return t;});
    private volatile GeometryConfig geometryConfig;
    private volatile boolean configPending;
    /**
     * The car's colour for the air inside (DATCConstants.AirCleanStepColor: 1 white, 2 blue, 3 green, 4 orange, 5 red, 6 yellow,
     * 14 grey), 0 while it names none or cannot be asked. Asked on the worker together with the settings, so at most 2.5 s old.
     */
    private volatile int airStep;
    private int shownStep;
    private Object datc;
    private int readStep(Context context){
        try{
            if(datc==null){
                Class<?> vehicle=Class.forName("com.hkmc.VehicleInfoManager");
                Object source=vehicle.getMethod("getInstance",Context.class).invoke(null,context);
                datc=vehicle.getMethod("getService",String.class).invoke(source,(String)vehicle.getField("DATC_SERVICE").get(null));
            }
            if(datc==null)return 0;
            int step=((Number)datc.getClass().getMethod("getAirCleaningStepColor").invoke(datc)).intValue();
            return (step>=1&&step<=6)||step==14?step:0;
        }catch(Exception failure){datc=null;return 0;}catch(LinkageError failure){datc=null;return 0;}
    }
    private long lastRequestAt=-1;

    private static final class GeometryConfig {
        final boolean rounded,keepBar,themeEnabled,themeKnown,active;
        final long sampledAt;
        GeometryConfig(boolean rounded,boolean keepBar,boolean themeEnabled,boolean themeKnown,boolean active,long sampledAt){
            this.rounded=rounded;this.keepBar=keepBar;this.themeEnabled=themeEnabled;this.themeKnown=themeKnown;this.active=active;this.sampledAt=sampledAt;
        }
        boolean fresh(long now){return sampledAt>0 && now>=sampledAt && now-sampledAt<=2500;}
    }
    private void refreshConfig(Context context){
        final long now=SystemClock.elapsedRealtime();
        if(configPending || (lastRequestAt>=0 && now>=lastRequestAt && now-lastRequestAt<1000))return;
        configPending=true;lastRequestAt=now;
        try{configWorker.execute(()->{
            GeometryConfig fresh=null;
            airStep=readStep(context);
            try{
                Bundle snapshot=ConfigGate.call(context,"snapshot",null);
                if(snapshot!=null && snapshot.containsKey("rounded_panel") && snapshot.containsKey("keep_bottom_bar") && snapshot.containsKey("active")){
                    Class<?> reader=Class.forName("splitbar.ThemeModStatusReader");
                    Object status=reader.getMethod("read").invoke(null);
                    String name=status instanceof Enum?((Enum<?>)status).name():"UNKNOWN";
                    boolean enabled="ENABLED".equals(name),known=enabled||"DISABLED_OR_ABSENT".equals(name);
                    fresh=new GeometryConfig(snapshot.getBoolean("rounded_panel"),snapshot.getBoolean("keep_bottom_bar"),enabled,known,snapshot.getBoolean("active"),SystemClock.elapsedRealtime());
                }
            }catch(Exception ignored){}catch(LinkageError ignored){}
            geometryConfig=fresh;configPending=false;
        });}catch(RuntimeException ignored){geometryConfig=null;configPending=false;}
    }
    /** Existing hook entry point; all provider and file access stays on the worker. */
    void update(View window,int rightInset){
        if(window==null){clear();blockedSource=null;return;}
        refreshConfig(window.getContext());
        GeometryConfig snapshot=geometryConfig;long now=SystemClock.elapsedRealtime();
        if(snapshot==null || !snapshot.active || !snapshot.fresh(now)){clear();return;}
        if(actualRailWidth()!=rightInset){clear();return;}
        int height=actualPanelHeight(window.getContext(),snapshot);
        update(window,rightInset,height,snapshot.rounded);
    }
    private static View observedWindow(String title,int type)throws Exception{
        Class<?> entry=Class.forName("kr.blackr.split.hook.StockPanelEntry");
        Method lookup=entry.getDeclaredMethod("window",String.class,int.class);lookup.setAccessible(true);
        Object value=lookup.invoke(null,title,type);
        return value instanceof View?(View)value:null;
    }
    private static int actualRailWidth(){
        try{
            View rail=observedWindow("CustomSplitClimateRail",0);
            if(rail==null || !rail.isShown())return 0;
            return rail.isAttachedToWindow() && rail.getWidth()==76?76:-1;
        }catch(Exception ignored){return -1;}catch(LinkageError ignored){return -1;}
    }
    private int actualPanelHeight(Context context,GeometryConfig config){
        try{
            int state=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            if(state==0)return closedPanelHeight(config.themeKnown,config.themeEnabled,config.keepBar);
            if(state!=1)return -1;
            View root=observedWindow("com.mobis.splitscreen.right",2045);
            if(root==null)return -1;
            if(!root.isShown() || root.getWidth()!=644 || (root.getHeight()!=635 && root.getHeight()!=720)
                    || !(root.getLayoutParams() instanceof WindowManager.LayoutParams))return -1;
            WindowManager.LayoutParams p=(WindowManager.LayoutParams)root.getLayoutParams();
            if(p.type!=2045 || p.x!=1276 || p.y!=0 || p.width!=644)return -1;
            return root.getHeight();
        }catch(Exception ignored){return -1;}catch(LinkageError ignored){return -1;}
    }
    void update(View window,int rightInset,int requestedHeight,boolean requestedRounded){
        try { updateChecked(window,rightInset,requestedHeight,requestedRounded); }
        catch(RuntimeException failure) { failClosed(); }
        catch(LinkageError failure) { failClosed(); }
    }

    private void failClosed(){FrameLayout failed=source;clear();blockedSource=failed;}

    private void updateChecked(View window,int rightInset,int requestedHeight,boolean requestedRounded){
        // A null window means the feature is disabled or an OEM priority screen won.
        // In that case restore the stock view immediately, without an exit animation.
        if(window==null){clear();blockedSource=null;return;}
        int id=window==null?0:window.getResources().getIdentifier("ui_climate_aircleaning_osd_system_ly","id","com.mobis.splitscreen.right");
        View view=id==0?null:window.findViewById(id);
        if(!(view instanceof FrameLayout) || !view.isShown()){
            blockedSource=null;
            if(source!=null && card!=null){
                // The OEM OSD has ended: restore its alpha while hidden, then animate
                // our card away. Keep the card alive across subsequent scans.
                restoreStock();source=null;message=null;exiting=true;
                final View completed=card;
                if(completed instanceof CcncCard)((CcncCard)completed).leave(()->{if(card==completed && exiting)clear();});
                else completed.animate().translationY(-(completed.getBottom()+24)).setDuration(220)
                        .withEndAction(()->{if(card==completed && exiting)clear();}).start();
            }else if(!exiting)clear();
            return;
        }
        FrameLayout next=(FrameLayout)view;
        // If the host cannot be safely hidden, keep only the OEM notice until
        // this OSD disappears; do not repeatedly create duplicate cards.
        if(next==blockedSource)return;
        ViewGroup parent=next.getParent() instanceof ViewGroup?(ViewGroup)next.getParent():next;
        if(!expectedHost(window,parent)){clear();return;}
        if(panelGeometry(parent.getWidth(),parent.getHeight(),rightInset,requestedHeight,requestedRounded)==null){clear();return;}
        // Design C: a banner at the top of the (smaller, centred) widget area.
        int[] geometry=BluetoothConnectionNotice.bannerGeometry(new BluetoothConnectionNotice.Layout(rightInset,requestedHeight,requestedRounded,false));
        if(geometry==null){clear();return;}
        StringBuilder lines=new StringBuilder();
        collect(next,lines);
        // An OSD of pictures only: the car's own words for the two (air_clean_text_off / air_clean_text_on of the stock right screen).
        if(lines.length()==0){
            if(visibleChild(next,"off_air_clean_wood") || visibleChild(next,"navi_off_air_clean_wood"))
                lines.append("공기청정모드가 종료되었습니다.");
            else if(visibleChild(next,"air_clean_wood"))
                lines.append("공기청정모드가 실행되었습니다.");
        }
        if(lines.length()==0){clear();return;}
        String text=lines.toString();
        boolean nextLight=UiColors.light(next.getResources());
        int step=airStep;
        if(source==next && text.equals(message) && rightInset==inset
                && requestedHeight==panelHeight && requestedRounded==rounded && nextLight==light
                && (step==shownStep || !(card instanceof CcncCard))){
            suppressIfDisplayed();return;
        }
        clear();
        int width=geometry[2]-geometry[0],height=geometry[3]-geometry[1];
        source=next;host=parent;inset=rightInset;panelHeight=requestedHeight;rounded=requestedRounded;light=nextLight;message=text;
        rendered=false;lastDrawAt=0;shownStep=step;
        if(BluetoothConnectionNotice.stock()){showCcnc(window,next,text);return;}
        final LinearLayout card=new LinearLayout(next.getContext()){
            @Override protected void dispatchDraw(Canvas canvas){super.dispatchDraw(canvas);rendered=true;lastDrawAt=SystemClock.elapsedRealtime();}
        };
        this.card=card;
        final int iconColor=UiColors.accent(light);
        View icon=new View(next.getContext()){
            private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            @Override protected void onDraw(Canvas canvas){
                super.onDraw(canvas);paint.setColor(iconColor);
                float sx=getWidth()/24f,sy=getHeight()/24f;
                canvas.drawCircle(8*sx,9*sy,4*sx,paint);
                canvas.drawCircle(17*sx,11*sy,2*sx,paint);
                canvas.drawCircle(13*sx,17*sy,3*sx,paint);
            }
        };
        BluetoothConnectionNotice.fillBanner(card,icon,"공조",text,light,rounded);
        body=null;
        height=BluetoothConnectionNotice.fitHeight(card,width);
        stockRoot=window;
        shell=new FrameLayout(next.getContext());
        shell.addView(card,new FrameLayout.LayoutParams(width,height));
        card.measure(View.MeasureSpec.makeMeasureSpec(width,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(height,View.MeasureSpec.EXACTLY));
        card.layout(0,0,width,height);
        port=new BluetoothNoticeWindow(next.getContext());
        if(!port.attachPassive(shell,BluetoothConnectionNotice.left()+geometry[0],BluetoothConnectionNotice.join(place,geometry[1],height),width,height)){
            FrameLayout failed=source;clear();blockedSource=failed;return;
        }
        card.setTranslationY(-height);
        card.animate().translationY(0).setDuration(240).start();
        final FrameLayout candidate=source;
        visibilityDeadline=()->{
            if(source==candidate && !stockSuppressed){blockedSource=candidate;clear();}
        };
        card.postDelayed(visibilityDeadline,750);
        // Do not hide the stock OSD until our replacement has a visible on-screen area.
        // The next scan retries this if the overlay is not yet attached.
        suppressIfDisplayed();
    }

    /** The big card of the ccNC look, for as long as the stock OSD is up; it takes no touches, like the other one. */
    private void showCcnc(View window,FrameLayout next,String text){
        CcncShape.Plan plan=CcncShape.cleaning(text,shownStep,inset,rounded,CcncCard.measure());
        final CcncCard made=new CcncCard(next.getContext(),plan,null,null);
        made.drawn=()->{rendered=true;lastDrawAt=SystemClock.elapsedRealtime();};
        card=made;stockRoot=window;
        shell=new FrameLayout(next.getContext());port=new BluetoothNoticeWindow(next.getContext());
        CcncShape.enter(place,plan.spot);
        if(!made.show(shell,port,inset,false)){FrameLayout failed=source;clear();blockedSource=failed;return;}
        made.come(null);
        final FrameLayout candidate=source;
        visibilityDeadline=()->{if(source==candidate && !stockSuppressed){blockedSource=candidate;clear();}};
        made.postDelayed(visibilityDeadline,1000);
        suppressIfDisplayed();
    }

    /** Coordinates are relative to the observed 640×720 OSD host at screen x=1280. */
    private static boolean expectedHost(View window,ViewGroup host){
        if(window==null || host==null || window.getWidth()!=644 || window.getHeight()!=720
                || !(window.getLayoutParams() instanceof WindowManager.LayoutParams))return false;
        WindowManager.LayoutParams p=(WindowManager.LayoutParams)window.getLayoutParams();
        if(p.type!=2046 || p.x!=1276 || p.y!=0 || p.width!=644
                || (p.height!=720 && p.height!=ViewGroup.LayoutParams.MATCH_PARENT))return false;
        Rect r=new Rect();
        if(!host.getGlobalVisibleRect(r))return false;
        return r.top==0 && r.bottom==720 && ((r.left==4 && r.right==644)
                || (r.left==1280 && r.right==1920));
    }
    static int[] panelGeometry(int hostWidth,int hostHeight,int railWidth,int height,boolean rounded){
        if(hostWidth!=640 || hostHeight!=720 || (railWidth!=0 && railWidth!=76)
                || (height!=635 && height!=720))return null;
        int padding=rounded?12:0;
        return new int[]{padding,padding,hostWidth-railWidth-padding,height-padding};
    }
    static int closedPanelHeight(boolean themeKnown,boolean themeEnabled,boolean mediaBottom){
        return !themeKnown?-1:(themeEnabled&&mediaBottom?635:720);
    }

    private void suppressIfDisplayed(){
        Rect bounds=new Rect();
        long now=SystemClock.elapsedRealtime();
        // Keep the overlay participating in drawing while it replaces OEM
        // content. A stale first draw must not hide stock indefinitely.
        if(card!=null && rendered)card.invalidate();
        if(card==null || host==null || source==null || !rendered || !host.isShown()
                || now<lastDrawAt || now-lastDrawAt>1200
                || !card.isAttachedToWindow() || card.getVisibility()!=View.VISIBLE || card.getAlpha()<=0f
                || !card.getGlobalVisibleRect(bounds) || bounds.isEmpty()
                || bounds.right-bounds.left<Math.min(card.getWidth(),120)
                || Math.abs(card.getTranslationY())>card.getHeight()-60){
            if(stockSuppressed){FrameLayout failed=source;clear();blockedSource=failed;}
            else restoreStock();
            return;
        }
        // The card is in its own window, so the whole stock OSD window goes transparent.
        // Only when this window shows nothing but the air-cleaning OSD: another OSD sharing it stays visible.
        int osdId=host.getResources().getIdentifier("osd_view","id","com.mobis.splitscreen.right");
        boolean dedicated=host==source || (osdId!=0 && host.getId()==osdId && host.getChildCount()==1 && host.getChildAt(0)==source);
        if(stockRoot==null || !dedicated){FrameLayout unsupported=source;clear();blockedSource=unsupported;return;}
        hide(stockRoot);
        stockSuppressed=true;
    }

    private boolean suppressHostBackground(){
        Drawable background=host.getBackground();
        if(background==null && !hostBackgroundOwned)return true;
        int osdId=host.getResources().getIdentifier("osd_view","id","com.mobis.splitscreen.right");
        boolean dedicated=host==source || (osdId!=0 && host.getId()==osdId
                && host.getChildCount()==1 && host.getChildAt(0)==source);
        if(!dedicated)return false;
        if(background==null)return true;
        hiddenHostBackground=background;hostBackgroundOwned=true;
        host.setBackground(null);
        return true;
    }

    private void hide(View view){
        float alpha=view.getAlpha();
        int index=hiddenChildren.indexOf(view);
        if(index<0){
            if(alpha==0f)return;
            hiddenChildren.add(view);childAlphas.add(alpha);
        }else if(alpha!=0f){
            // The stock animation may restore or change alpha while the OSD is active.
            childAlphas.set(index,alpha);
        }
        if(alpha!=0f)view.setAlpha(0f);
    }

    private void restoreStock(){
        stockSuppressed=false;
        for(int i=0;i<hiddenChildren.size();i++){
            View child=hiddenChildren.get(i);
            try { if(child.getAlpha()==0f)child.setAlpha(childAlphas.get(i)); }
            catch(RuntimeException ignored) { }
            catch(LinkageError ignored) { }
        }
        hiddenChildren.clear();childAlphas.clear();
        if(hostBackgroundOwned && host!=null){
            try{if(host.getBackground()==null)host.setBackground(hiddenHostBackground);}
            catch(RuntimeException ignored){}catch(LinkageError ignored){}
        }
        hiddenHostBackground=null;hostBackgroundOwned=false;
    }

    private static boolean visibleChild(ViewGroup root,String name){
        int id=root.getResources().getIdentifier(name,"id","com.mobis.splitscreen.right");
        View child=id==0?null:root.findViewById(id);
        while(child!=null && child!=root){
            if(child.getVisibility()!=View.VISIBLE)return false;
            android.view.ViewParent parent=child.getParent();
            child=parent instanceof View?(View)parent:null;
        }
        return child==root;
    }

    private static void collect(View view,StringBuilder lines){
        if(view.getVisibility()!=View.VISIBLE)return;
        if(view instanceof TextView){
            CharSequence text=((TextView)view).getText();
            if(text!=null && text.toString().trim().length()>0){
                if(lines.length()>0)lines.append('\n');
                lines.append(text.toString().trim());
            }
        }else if(view instanceof ViewGroup){
            ViewGroup group=(ViewGroup)view;
            for(int i=0;i<group.getChildCount();i++)collect(group.getChildAt(i),lines);
        }
    }
    void clear(){
        if(card!=null){
            try { if(visibilityDeadline!=null)card.removeCallbacks(visibilityDeadline); } catch(RuntimeException ignored) { } catch(LinkageError ignored) { }
            if(card instanceof CcncCard)((CcncCard)card).still();else try { card.animate().cancel(); } catch(RuntimeException ignored) { } catch(LinkageError ignored) { }
        }
        if(port!=null && shell!=null){try{port.remove(shell);}catch(RuntimeException ignored){}catch(LinkageError ignored){}}
        shell=null;port=null;BluetoothConnectionNotice.quit(place);
        restoreStock();
        stockRoot=null;
        host=null;source=null;card=null;body=null;message=null;rendered=false;lastDrawAt=0;exiting=false;visibilityDeadline=null;
    }
}
