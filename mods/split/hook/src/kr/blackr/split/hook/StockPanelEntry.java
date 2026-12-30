/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.net.Uri;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import hmgapi.hook.LoadedApp;
import hmgapi.hook.ModContext;
import hmgapi.hook.ModEntry;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import kr.blackr.split.addons.AddonDiscovery;
import kr.blackr.split.addons.AddonPager;
import kr.blackr.split.addons.PageSwipeFrame;
import kr.blackr.split.core.NaviLook;
import kr.blackr.split.core.RightMove;
import kr.blackr.split.core.MediaHomeSide;
import kr.blackr.split.core.RightSide;
import kr.blackr.split.core.RailSides;

/** Observes the stock panel; it never replaces the stock handle or opens the panel itself. */
public final class StockPanelEntry extends ModEntry {
    // Must remain false until the existing theme and diagnostic q.w() hooks
    // are removed and the target vehicle's window/priority inputs are verified.
    private static final boolean MEDIA_OFF_REPLACEMENT_READY=false;
    private static final Uri CONFIG = Uri.parse("content://kr.blackr.customsplit.config");
    private Handler ui;
    private MediaOffNoticeHook mediaOffNoticeHook;
    private boolean roundedPanel=true, themeStatusKnown, phoneStateObserved;
    private android.os.ResultReceiver pickerHost;
    private android.os.ResultReceiver airBlockHost;
    private AirBlockNotice airBlockNotice;
    private volatile android.os.ResultReceiver bluetoothNoticeReceiver;
    private volatile android.os.ResultReceiver smartVentNoticeReceiver;
    private BluetoothNoticeHost bluetoothNoticeHost;
    private volatile StockNoticeHost stockNoticeHost;
    /** Own panel over full-screen CarPlay, where the stock handle is hidden. */
    private ProjectionOverlay projectionOverlay;
    /** Heat/vent popup asked for while CarPlay is in front: it is shown in the CarPlay overlay panel (car, 1.3.1: nothing appeared). */
    private boolean climateProjection,climateOpenedProjection;
    private Boolean carplayForeground;
    private boolean carplayOverlayEnabled=true,attachingOverlay,connectedOsdHooked;
    /** The ccNC style is switched off: the stock shows its own notices, warnings and ringing calls. */
    private volatile boolean stockLook;
    private volatile boolean callBannerEnabled=true;
    private IncomingCallBanner incomingBanner;
    private boolean callBannerActive,answeredOpenPending;
    /** From the config snapshot; read on Binder threads. */
    private volatile boolean noticeCarplay=true,carplayAutoOpen;
    /** UI scan time when relayed stock cards were last drawable; 0 when not. */
    private volatile long stockNoticeReadyAt;
    private volatile android.os.ResultReceiver stockNoticeReceiver;
    private HandlerThread bluetoothNoticeReplyThread;
    private Handler bluetoothNoticeReplyWorker;
    private android.content.BroadcastReceiver airSafetyReceiver;
    private android.content.BroadcastReceiver cameraVisibilityReceiver;
    private final CameraVisibilityLease cameraVisibility=new CameraVisibilityLease();
    private android.content.BroadcastReceiver reverseEvidenceReceiver;
    private final ReverseEvidenceLease reverseEvidence=new ReverseEvidenceLease();
    private boolean airSafetyKnown,airSafetyReverse=true,airSafetyFullscreen=true;
    private long airSafetyAt;
    private android.app.Dialog appsDialog;
    private boolean railAppsDialog,railAppsLoading;
    private boolean pickerRegistrationLogged,pickerRegistrationErrorLogged;

    private boolean canShowApps() {
        return parent!=null && cover.attached() && !cover.showingStock() && active && mod!=null && mod.enabled()
                && !warmerShowing && climateRequest==0 && callGuard!=null && !callGuard.stockRequired()
                && Boolean.TRUE.equals(navigationForeground)
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE;
    }
    private void dismissApps(){
        if(appsDialog!=null){appsDialog.dismiss();appsDialog=null;}
        railAppsDialog=false;
    }
    private boolean moveAppsWindow(View decor,int dx,int dy,String tag){
        try{
            ViewGroup.LayoutParams raw=decor.getLayoutParams();
            if(!(raw instanceof WindowManager.LayoutParams))return false;
            WindowManager.LayoutParams current=(WindowManager.LayoutParams)raw;
            WindowManager.LayoutParams next=new WindowManager.LayoutParams();
            next.copyFrom(current);next.x+=dx;next.y+=dy;
            ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(decor,next);
            android.util.Log.i(tag,"picker correction via WindowManager: dx="+dx+", dy="+dy+", before="+current.x+","+current.y+", after="+next.x+","+next.y);
            return true;
        }catch(RuntimeException failure){android.util.Log.w(tag,"picker window correction failed",failure);return false;}
    }
    private boolean canShowRailApps(){return railAppsFrom(rail) || railAppsFrom(leftRail);}
    /** The bar at the left end has the Apps key when it is the only bar (RailSides.items). */
    private boolean railAppsFrom(kr.blackr.split.climate.ClimateRail bar){
        return bar!=null && bar.hasAppsControl() && bar.isShown() && bar.getWindowToken()!=null
                && (bar==leftRail?leftIn:bar==standaloneRail || bar==railHandedOver || (bar==panelRail && parent!=null && cover.attached() && !cover.showingStock()))
                && active && mod!=null && mod.enabled() && SystemClock.elapsedRealtime()-lastConfig<=3500
                && !warmerShowing && climateRequest==0 && callGuard!=null && !callGuard.stockRequired()
                && Boolean.TRUE.equals(navigationForeground)
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE;
    }
    private void openRailApps(){openRailApps(rail);}
    private void openRailApps(final kr.blackr.split.climate.ClimateRail requestedRail){
        if(railAppsFrom(requestedRail) && appDrawer!=null && appDrawer.open())return;
        if(!railAppsFrom(requestedRail) || railAppsLoading || (appsDialog!=null&&appsDialog.isShowing()))return;
        railAppsLoading=true;
        new Thread(()->{
            List<RailApps.Entry> found;
            try{found=RailApps.discover(context);}catch(RuntimeException failure){found=new ArrayList<>();}
            final List<RailApps.Entry> entries=found;
            ui.post(()->{
                railAppsLoading=false;
                if(!railAppsFrom(requestedRail) || (appsDialog!=null&&appsDialog.isShowing()))return;
                if(entries.isEmpty()){
                    android.widget.Toast.makeText(context,"실행 가능한 앱이 없습니다",android.widget.Toast.LENGTH_SHORT).show();return;
                }
                final ArrayList<String> labels=new ArrayList<>(),keys=new ArrayList<>();
                for(RailApps.Entry entry:entries){labels.add(entry.label);keys.add(entry.key);}
                dismissApps();
                try{
                    android.app.Dialog opened=dev.neev.ccnc_media.AppSlotSheet.show(context,requestedRail,lightTheme,"Apps",labels,keys,index->{
                        if(index>=0 && index<entries.size() && railAppsFrom(requestedRail)
                                && !RailApps.launch(context,entries.get(index)))
                            android.widget.Toast.makeText(context,"앱을 열 수 없습니다",android.widget.Toast.LENGTH_SHORT).show();
                    });
                    appsDialog=opened;railAppsDialog=true;
                    verifyRailAppsGeometry(opened);
                }catch(RuntimeException unavailable){
                    android.util.Log.w("CustomSplitApps","Cannot show rail Apps picker",unavailable);
                    android.widget.Toast.makeText(context,"앱 목록을 열 수 없습니다",android.widget.Toast.LENGTH_SHORT).show();
                }
            });
        },"split-rail-apps").start();
    }
    private void verifyRailAppsGeometry(final android.app.Dialog opened){
        final android.view.Window window=opened.getWindow();
        final View decor=window.getDecorView();
        final android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
        final boolean[] accepted={false};
        final long deadline=SystemClock.elapsedRealtime()+1800;
        decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
            private int corrections;
            private long correctionAt;
            public boolean onPreDraw(){
                if(!opened.isShowing())return true;
                int[] location=new int[2];decor.getLocationOnScreen(location);
                View card=decor.findViewWithTag(dev.neev.ccnc_media.AppSlotSheet.FULLSCREEN_CONTENT_TAG);
                int[] cardLocation=new int[2];if(card!=null)card.getLocationOnScreen(cardLocation);
                int dx=-location[0],dy=-location[1];
                long now=SystemClock.elapsedRealtime();
                boolean retry=AppsPickerGeometry.correctionAvailable(corrections,correctionAt,now);
                AppsPickerGeometry.Action action=AppsPickerGeometry.nextFullscreen(screen.widthPixels,screen.heightPixels,
                        decor.getWidth(),decor.getHeight(),location[0],location[1],card==null?0:card.getWidth(),card==null?0:card.getHeight(),
                        cardLocation[0],cardLocation[1],!retry,now<deadline);
                if(action==AppsPickerGeometry.Action.ADJUST){
                    corrections++;correctionAt=now;if(!moveAppsWindow(decor,dx,dy,"CustomSplitApps"))action=AppsPickerGeometry.Action.REJECT;
                }
                if(action==AppsPickerGeometry.Action.ADJUST || action==AppsPickerGeometry.Action.WAIT){
                    // WindowManager applies updated attributes asynchronously; wait for the new frame.
                    ui.postDelayed(decor::invalidate,50);return false;
                }
                decor.getViewTreeObserver().removeOnPreDrawListener(this);
                if(action==AppsPickerGeometry.Action.REJECT){
                    WindowManager.LayoutParams lp=window.getAttributes();
                    android.util.Log.w("CustomSplitApps","Rail picker geometry rejected: frame="+decor.getWidth()+"x"+decor.getHeight()+"@"+location[0]+","+location[1]+", content="+(card==null?"missing":card.getWidth()+"x"+card.getHeight()+"@"+cardLocation[0]+","+cardLocation[1])+", x="+lp.x+", y="+lp.y);
                    opened.dismiss();return false;
                }
                accepted[0]=true;return true;
            }
        });
        ui.postDelayed(()->{if(!accepted[0]&&opened.isShowing())opened.dismiss();},2000);
    }
    private void openApps(Bundle request){
        if(request==null)return;
        android.os.ResultReceiver reply=request.getParcelable("reply");
        if(reply==null){android.util.Log.w("CcncAppsPicker","request has no reply receiver");return;}
        ArrayList<String> labels=request.getStringArrayList("labels"),keys=request.getStringArrayList("keys");
        boolean stockCall=callGuard!=null && callGuard.stockRequired();
        if(warmerShowing || climateRequest!=0 || stockCall
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE){
            android.util.Log.i("CcncAppsPicker","split host blocked: warmer="+warmerShowing
                    +", climatePopup="+(climateRequest!=0)+", stockCall="+stockCall+", phone="+phoneState.kind);
            reply.send(2,null);return;
        }
        if(!canShowApps() || labels==null || keys==null || labels.isEmpty() || labels.size()!=keys.size()
                || SystemClock.elapsedRealtime()>=request.getLong("deadline",0)){
            android.util.Log.i("CcncAppsPicker","split host rejected: parent="+(parent!=null)+", attached="+cover.attached()+", stock="+cover.showingStock()+", active="+active+", mod="+(mod!=null&&mod.enabled())+", nav="+navigationForeground+", validList="+(labels!=null&&keys!=null&&!labels.isEmpty()&&labels.size()==keys.size())+", expired="+(SystemClock.elapsedRealtime()>=request.getLong("deadline",0)));
            reply.send(0,null);return;
        }
        dismissApps();
        try {
            final boolean[] rejected={false}, presented={false};
            final android.app.Dialog opened=dev.neev.ccnc_media.AppSlotSheet.show(context,parent,request.getBoolean("light"),
                    request.getString("heading"),labels,keys,index->{
                        if(!rejected[0]){
                            Bundle result=new Bundle();result.putInt("index",index);reply.send(2,result);
                        }
                    });
            appsDialog=opened;
            final android.view.Window window=opened.getWindow();
            final View decor=window.getDecorView();
            final android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
            ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
            decor.getViewTreeObserver().addOnPreDrawListener(new android.view.ViewTreeObserver.OnPreDrawListener(){
                private int corrections;
                private long correctionAt;
                public boolean onPreDraw(){
                    if(!opened.isShowing())return true;
                    int[] location=new int[2];decor.getLocationOnScreen(location);
                    View card=decor.findViewWithTag(dev.neev.ccnc_media.AppSlotSheet.FULLSCREEN_CONTENT_TAG);
                    int[] cardLocation=new int[2];if(card!=null)card.getLocationOnScreen(cardLocation);
                    int dx=-location[0],dy=-location[1];
                    long now=SystemClock.elapsedRealtime();
                    boolean timely=now<request.getLong("deadline",0);
                    boolean retry=AppsPickerGeometry.correctionAvailable(corrections,correctionAt,now);
                    AppsPickerGeometry.Action action=AppsPickerGeometry.nextFullscreen(screen.widthPixels,screen.heightPixels,
                            decor.getWidth(),decor.getHeight(),location[0],location[1],card==null?0:card.getWidth(),card==null?0:card.getHeight(),
                            cardLocation[0],cardLocation[1],!retry,timely);
                    if(action==AppsPickerGeometry.Action.ADJUST){
                        corrections++;correctionAt=now;
                        if(!moveAppsWindow(decor,dx,dy,"CcncAppsPicker"))action=AppsPickerGeometry.Action.REJECT;
                    }
                    if(action==AppsPickerGeometry.Action.ADJUST || action==AppsPickerGeometry.Action.WAIT){
                        // LayoutParams can take more than one traversal to reach the window manager.
                        ui.postDelayed(decor::invalidate,50);return false;
                    }
                    decor.getViewTreeObserver().removeOnPreDrawListener(this);
                    if(action==AppsPickerGeometry.Action.REJECT){
                        android.view.WindowManager.LayoutParams lp=window.getAttributes();
                        android.util.Log.w("CcncAppsPicker","split picker geometry rejected: timely="+timely+", frame="+decor.getWidth()+"x"+decor.getHeight()+"@"+location[0]+","+location[1]+", content="+(card==null?"missing":card.getWidth()+"x"+card.getHeight()+"@"+cardLocation[0]+","+cardLocation[1])+", x="+lp.x+", y="+lp.y);
                        rejected[0]=true;opened.dismiss();reply.send(0,null);return false;
                    }
                    presented[0]=true;android.util.Log.i("CcncAppsPicker","split picker geometry accepted");reply.send(1,null);return true;
                }
            });
            ui.postAtTime(()->{
                if(appsDialog==opened && opened.isShowing() && !presented[0]){
                    android.util.Log.w("CcncAppsPicker","split picker draw timed out");rejected[0]=true;opened.dismiss();reply.send(0,null);
                }
            },SystemClock.uptimeMillis()+2000);
        }catch(RuntimeException unavailable){android.util.Log.w("CcncAppsPicker","split picker window failed",unavailable);reply.send(0,null);}
    }
    private final StockPanelCover cover = new StockPanelCover();
    /** Over the stock page whenever its window is up without our card. */
    private final StockVeil veil = new StockVeil();

    private final StockVeil gripVeil = new StockVeil();
    /** Over the stock's round handle from its window's first picture until the theme has put its line there (a third child), 3 s at most. */
    private final StockVeil newGripVeil = new StockVeil();
    private void gripComes(final View root){
        if(ui==null || mod==null || !mod.enabled() || !(root instanceof ViewGroup))return;
        newGripVeil.set(root,true);
        final long until=SystemClock.uptimeMillis()+3000;
        ui.post(new Runnable(){public void run(){
            if(((ViewGroup)root).getChildCount()<=2 && SystemClock.uptimeMillis()<until && mod.enabled()){ui.postDelayed(this,50);return;}
            if(newGripVeil.over(root))newGripVeil.set(null,false);
        }});
    }
    /** The settings say that the theme's split is not used: then the stock one is. */
    private boolean splitOff;
    private HandlerThread workerThread;
    private Handler climateWorker;
    private Handler worker;
    private android.database.ContentObserver climateHostObserver;
    private android.database.ContentObserver splitStateObserver;
    private View openingWindow;
    private final OpeningDrawObserver openingDrawObserver = new OpeningDrawObserver(this::scanBeforeOpeningDraw);
    /** The stock page is never seen without our card, but for a split switched off in the settings. */
    private void veilStock() throws ReflectiveOperationException {
        boolean on=mod!=null && mod.enabled();
        View root=on?window("com.mobis.splitscreen.right",2045):null;
        veil.set(root,root!=null && StockVeil.wanted(on,lastConfig>0,splitOff,cover.attached() && root==panelRoot));
        if(veil.close(Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1,SystemClock.uptimeMillis())){
            kr.blackr.split.climate.RailLog.line("the stock page alone in the panel: closed");stockClose();
        }
    }
    private void observeOpeningWindow(View window) {
        openingWindow=window;
        openingDrawObserver.bind(window);
    }
    private boolean scanBeforeOpeningDraw() {
        if (ui==null || openingWindow==null || !openingWindow.isShown() || cover.attached()
                || mod==null || !mod.enabled() || !active) return true;
        if (Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)!=1) return true;
        // The new cover needs a layout pass. Only when it was actually attached,
        // cancel this frame; the next draw sees the laid-out cover. Phone, safety,
        // and stale-configuration checks remain in scan itself.
        ui.removeCallbacks(scan);
        scan.run();   // ends with veilStock(): without a card this very frame is already wiped
        return !cover.attached();
    }
    private long openingScanUntil;
    private final Runnable openingScan=new Runnable(){public void run(){
        if(ui==null || mod==null || !mod.enabled() || !active || cover.attached() || SystemClock.uptimeMillis()>=openingScanUntil)return;
        ui.removeCallbacks(scan);scan.run();
        if(!cover.attached() && SystemClock.uptimeMillis()<openingScanUntil)ui.postDelayed(this,16);
    }};
    private void scanOpeningSoon(){
        if(ui==null)return;
        openingScanUntil=SystemClock.uptimeMillis()+1000;
        ui.removeCallbacks(openingScan);ui.post(openingScan);
    }
    private Context context;
    private ModContext mod;
    private boolean active, lightTheme, mediaBottom, mediaPage, climatePage, mediaPageVisible;
    private kr.blackr.split.climate.ClimateCard climateCard;
    private kr.blackr.split.climate.ClimateCard climatePopupCard;
    private kr.blackr.split.phone.PhonePanelOverlay climateOverlay;
    private boolean railEnabled;
    private String[] railItems;
    /** Two bars with a list each; null: the one list is shared between them (RailSides). */
    private String[] railLeft,railRight;
    private int seatCycle,seatOrder;
    /** The climate bar in the ccNC look. */
    private boolean railCcnc;
    private boolean railCoversFooter=true;
    private kr.blackr.split.climate.ClimateRail rail;
    private View edgeWindow,widgetGripWindow,standaloneRail;
    /** Beside the open bar, where no handle is: a finger that lands a little left of a key still presses it, not the map. */
    private final ArrayList<View> railGuards=new ArrayList<View>();
    private View edgeAnchor;
    private boolean edgeExpanded;
    private boolean railRequested;
    private final kr.blackr.split.core.PanelRailState panelRailState=new kr.blackr.split.core.PanelRailState();
    private int previousSplitState=-1;
    private volatile long climateSession;
    private volatile boolean climateHostReady;
    private volatile long climateShownRequest;
    private long climateRequest;
    private long lastClimateRequest, lastClimateSession;
    private final kr.blackr.split.core.ClimatePanelOwnership climatePanelOwnership=new kr.blackr.split.core.ClimatePanelOwnership();
    private final kr.blackr.split.core.ClimateRailRestore climateRailRestore=new kr.blackr.split.core.ClimateRailRestore();
    private long climateRailToken=-1;
    private long climateCloseGestureAt;
    // When the popup opened a closed panel, keep its card covering the page
    // until the stock panel itself has closed.
    private boolean climateClosingOwnedCover;
    private void cancelClimateRestore(){
        climateRailRestore.cancel();climateRailToken=-1;
        climatePanelOwnership.cancelPendingOpening();climatePanelOwnership.release();climateCloseGestureAt=0;
    }
    private final kr.blackr.split.climate.RailMediaState railMediaState=new kr.blackr.split.climate.RailMediaState();
    private void refreshMediaActions(){
        if(mediaCard!=null && mediaController!=null)
            mediaCard.setAvailable(mediaController.canOpen(),mediaController.canSkip(),mediaController.canToggle());
        if(rail!=null){rail.setMediaAvailable(mediaController!=null && mediaController.canToggle());rail.setMediaPlayback(railMediaState.playback());}
        if(leftRail!=null){leftRail.setMediaAvailable(mediaController!=null && mediaController.canToggle());leftRail.setMediaPlayback(railMediaState.playback());}
    }
    /** Share one feed between a visible media page and an independently opened rail. */
    private void syncMediaController(){
        if(mediaController==null)return;
        boolean ready=mod!=null&&mod.enabled()&&active&&callGuard!=null&&SystemClock.elapsedRealtime()-lastConfig<=3500;
        boolean priority=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING
                ||phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE;
        try{priority=priority||(callGuard!=null&&callGuard.stockRequired());}
        catch(RuntimeException failure){ready=false;}
        boolean railVisible=rail!=null&&rail.hasMediaControl()&&rail.isShown()&&rail.getWindowToken()!=null
                || leftRail!=null&&leftRail.hasMediaControl()&&leftRail.isShown()&&leftRail.getWindowToken()!=null;
        boolean pageVisible=parent!=null&&!cover.showingStock()&&mediaPageVisible
                &&(climateOverlay==null||!climateOverlay.isShowing())
                &&(phoneOverlay==null||!phoneOverlay.isShowing());
        if(kr.blackr.split.core.MediaUsePolicy.needsFeed(ready,priority,pageVisible,railVisible))mediaController.start();
        else mediaController.stop();
        refreshMediaActions();
    }
    private kr.blackr.split.media.MediaCard mediaCard;
    private kr.blackr.split.media.BluetoothMediaController mediaController;
    private StockPhoneFeed phoneFeed;
    private boolean phoneFeedReady;
    private StockPhoneEndControl phoneEndControl;
    private StockPhoneUiProbe phoneUiProbe;
    private kr.blackr.split.phone.PhoneCard phoneCard;
    private kr.blackr.split.phone.PhoneReplyPanel phonePanel;
    private kr.blackr.split.phone.PhonePanelOverlay phoneOverlay;
    private kr.blackr.split.core.PhoneState phoneState=kr.blackr.split.core.PhoneState.fromStock(0,null,null,-1);
    private volatile boolean phonePanelReady;
    private volatile boolean phoneHostWilling;
    private volatile long phoneSession;
    private int phoneCapabilities;
    private String displayedCaller="";
    private int phonePrivacy=-1;
    private long phoneOpenAttempt,phoneAnswerAt;
    private StockCallGuard callGuard;
    /** The closed split that was opened for a call. */
    private final kr.blackr.split.core.CallPanelOwnership callPanel=new kr.blackr.split.core.CallPanelOwnership();
    private final kr.blackr.split.core.SettingsPanelClose settingsClose=new kr.blackr.split.core.SettingsPanelClose();
    private final kr.blackr.split.core.PanelAutoClosePolicy closePolicy=new kr.blackr.split.core.PanelAutoClosePolicy();
    private boolean bootStateReady, isNewBoot;
    private Boolean navigationForeground;
    private long stockVoiceSince,stockVoiceTold;
    private boolean warmerShowing;
    private PanelHeightLease heightLease;
    private View reservedRoot;
    private volatile int visibleRailWidth;
    private volatile boolean railIsShown;
    private volatile boolean geometrySafe, geometryPreparing;
    private int panelColor=0xff20242b;
    private boolean showWheel=true;
    private boolean themeEnabled, themeBarVisible;
    private long lastConfig, lastCloseRequest;
    private volatile long configAnswerAt;
    /** As long as the place for the theme's bottom bar is held without a word from here (PanelConfigProvider.BAR_LEASE_MS). */
    private static final long SILENT_MS=6000;
    /**
     * Nothing heard of the settings. An answer that waits behind a busy stock thread (day / night changes its whole screen)
     * is one, and so is a question still under way; a settings app that is gone ends it after 3.5 s (active, in poll).
     */
    private boolean settingsSilent(){long now=SystemClock.elapsedRealtime();return now-lastConfig>3500 && now-configAnswerAt>SILENT_MS;}
    private ArrayList<String> keys = new ArrayList<String>();
    private ViewGroup parent;
    private AddonPager pager;

    static final long VOICE_POPUP_MS=10000,VOICE_OPEN_WAIT_MS=8000;
    private int lastVoiceAnswerSeq=-1;private long voiceAnswerAt,voiceAnswerOpenAttempt,voiceShownAt;
    private Bundle voiceAnswer;private boolean voiceOwnsPanel,voiceClosing;
    private kr.blackr.split.voice.VoiceAnswerCard voiceCard;
    private VoiceAnswerWindow voiceWindow;
    private kr.blackr.split.phone.PhonePanelOverlay voicePopup;
    private TextView status, title;
    private LinearLayout indicator;
    private int indicatorPage=-1;

    private boolean barePage(){
        String key=pager==null?null:pager.selectedKey();
        return key!=null && (key.endsWith("#stock_calendar") || "builtin:map".equals(key)) && UiColors.widgetCcnc();
    }
    private void flashIndicator(){
        if(indicator==null)return;
        indicator.animate().cancel();
        indicator.setAlpha(1f);
        indicator.animate().alpha(0f).setStartDelay(2000).setDuration(400).start();
    }
    /** Used on the configuration worker only. */
    private final PanelTick tick=new PanelTick(new PanelTick.Provider(){private ConfigLink link;public Bundle call(String method,Bundle extras){if(link==null)link=new ConfigLink(context);return link.call(method,extras);}});
    private void askProvider(){
        tick.begin();
        tick.add("snapshot",null);
        Bundle picker=new Bundle();picker.putParcelable("apps_host",pickerHost);tick.add("apps_picker_register",picker);
        Bundle air=new Bundle();air.putParcelable("host",airBlockHost);tick.add("air_notice_register",air);
        try{Bundle host=new Bundle();boolean enabled=mod!=null&&mod.enabled();host.putParcelable("host",enabled?bluetoothNoticeReceiver:null);host.putParcelable("air_host",enabled?smartVentNoticeReceiver:null);host.putParcelable("stock_host",enabled?stockNoticeReceiver:null);tick.add("bt_notice_register",host);}
        catch(RuntimeException ignored){}
        tick.add("climate_bridge_state",null);
        Bundle climate=new Bundle();climate.putBoolean("available",climateHostReady);climate.putBoolean("opens",climateOpens);climate.putLong("shown",climateShownRequest);climate.putLong("refused",climateRefused);tick.add("climate_bridge_host",climate);
        Bundle phone=new Bundle();phone.putBoolean("ready",phonePanelReady);phone.putBoolean("willing",phoneHostWilling);phone.putLong("session",phoneSession);tick.add("phone_bridge_panel",phone);
        Bundle bar=new Bundle();bar.putBoolean("active",geometrySafe);bar.putBoolean("preparing",geometryPreparing);bar.putInt("rail_width",visibleRailWidth);bar.putBoolean("rail_shown",railIsShown);tick.add("theme_bar_heartbeat",bar);
        tick.add("theme_bar_state",null);
        tick.send(SystemClock.elapsedRealtime());
    }
    private final Runnable poll = new Runnable() { public void run() {
        final long askedAt=SystemClock.elapsedRealtime();
        askProvider();
        Bundle snapshot = null;
        try { snapshot = tick.ask("snapshot"); }
        catch (RuntimeException ignored) { }
        try {
            tick.ask("apps_picker_register");
            if(!pickerRegistrationLogged){android.util.Log.i("CcncAppsPicker","split host registered");pickerRegistrationLogged=true;}pickerRegistrationErrorLogged=false;
        } catch(RuntimeException failure) { pickerRegistrationLogged=false;if(!pickerRegistrationErrorLogged){android.util.Log.w("CcncAppsPicker","split host registration failed",failure);pickerRegistrationErrorLogged=true;} }
        try {tick.ask("air_notice_register");}
        catch(RuntimeException ignored){}
        try {tick.ask("bt_notice_register");}
        catch(RuntimeException ignored){}
        final long climateAt=SystemClock.elapsedRealtime();
        Bundle climateSnapshot=null;
        try { climateSnapshot=tick.ask("climate_bridge_state"); }
        catch(RuntimeException ignored) { }
        final Bundle receivedClimate=climateSnapshot;
        Bundle climateHost=null;
        try {climateHost=tick.ask("climate_bridge_host");}
        catch(RuntimeException ignored) { }
        final Bundle receivedClimateHost=climateHost;
        // 1.3.0 on the car: asking the providers (onDoCommand(1)) opened the EV charging station screen every five minutes.
        // That command is a button press of the stock page, not a data request: never sent again. Only the replay stays.
        try{StockStatusTap.replay(context);}catch(RuntimeException | LinkageError ignored){}
        final splitbar.ThemeModStatusReader.State themeStatus=splitbar.ThemeModStatusReader.read();
        final boolean themePresent = themeStatus==splitbar.ThemeModStatusReader.State.ENABLED;
        final Bundle result = snapshot;
        final long topAt=SystemClock.elapsedRealtime();
        final android.content.ComponentName top = readForegroundActivity();
        final boolean warmer = top != null && "com.hkmc.telematics.service.apps.climate".equals(top.getPackageName())
                && "com.hkmc.telematics.service.apps.climate.activities.SeatHeatVentPopup".equals(top.getClassName());
        // The restyled voice window is only a pill at the top.
        final boolean voiceTop = top != null && "com.mobis.voicehandler".equals(top.getPackageName());
        final boolean voiceOverlay = voiceTop && result != null && result.getBoolean("voice_overlay",false);
        // Held VR_START: hand it to the stock split only when the stock voice screen (not the pill) is up.
        final boolean voiceSkinOn = result == null || result.getBoolean("voice_skin_on",true);
        final int voiceAnswerSeq = result == null ? -1 : result.getInt("voice_answer_seq",-1);
        final boolean voiceAnswerOpen = result == null || result.getBoolean("voice_answer_open",true);
        Bundle latestAnswer=null;
        if(voiceAnswerOpen && voiceAnswerSeq>0 && lastVoiceAnswerSeq>=0 && voiceAnswerSeq>lastVoiceAnswerSeq){
            try{latestAnswer=ConfigGate.call(context,"voice_answer_latest",null);}catch(RuntimeException ignored){}
        }
        final Bundle receivedAnswer=latestAnswer;
        ui.post(new Runnable(){public void run(){

            // the stock VR_START goes to the stock split at once, as on a stock car, and the fold with it (VoiceFold).
            // Elsewhere the card stays while only the pill is up, and the stock split hears of it later or never (VoiceHold).
            voiceSkin=voiceSkinOn;

            if(voiceAnswerSeq>=0){
                if(lastVoiceAnswerSeq>=0 && voiceAnswerSeq>lastVoiceAnswerSeq && voiceAnswerOpen && receivedAnswer!=null && receivedAnswer.containsKey("seq")){

                    // (same place and look), not a page of the split widget; the widget is neither opened nor used.
                    voiceAnswer=receivedAnswer;
                    BluetoothNoticeHost.State where=stockNoticeEvidence();
                    boolean shown=false;
                    if(where!=null && where.permitted && where.layout!=null && where.layout.valid()){
                        if(voiceWindow==null)voiceWindow=new VoiceAnswerWindow(context,ui);
                        shown=voiceWindow.show(receivedAnswer,where.layout);
                    }
                    android.util.Log.i("CustomSplitVoice","answer window seq="+voiceAnswerSeq+" shown="+shown);
                }
                lastVoiceAnswerSeq=voiceAnswerSeq;
            }
            if(top!=null)VoiceSplitGate.look(topAt,voiceTop,voiceOverlay || result==null);
            // For the time the split is still open under a stock voice screen it goes see-through (stockVoiceCover, below).
            stockVoiceSince=voiceTop && !VoiceHold.pillUp(voiceOverlay,askedAt,stockVoiceTold) ? (stockVoiceSince==0?SystemClock.elapsedRealtime():stockVoiceSince) : 0;
            // The stock voice screens (result list, "이 장소로 안내할까요?") sit in the right half, under the open

            // split windows go see-through and let touches pass; the widget stays open and comes back after.

            // "이 장소로 안내할까요?" / list screens. On again: see-through while a stock voice screen (not the pill) is up.
            // Not before the pill of a voice screen that has just come up, though: the kept card went away and came back.
            stockVoiceCover(stockVoiceSince!=0 && !VoiceSplitGate.holding());
        }});
        // Voice recognition is never a departure from the map, also before the skin has reported in: the first

        final Boolean navForeground = top == null || warmer || voiceOverlay || "com.android.systemui".equals(top.getPackageName())
                || "com.mobis.voicehandler".equals(top.getPackageName())
                ? null : Boolean.valueOf("com.mnsoft.navi".equals(top.getPackageName()));
        final boolean callScreen=top!=null && CALL_SCREEN.equals(top.getClassName());
        final Boolean newBoot=readNewBoot();
        // Phone projection in front: CarPlay (dipo) or Android Auto (projection.sink, its one activity ui.MainActivity). Both are

        final Boolean carplayTop=top==null?null:Boolean.valueOf("com.daudio.app.dipo".equals(top.getPackageName())||"com.google.android.projection.sink".equals(top.getPackageName()));
        int currentPhoneCaps=0,currentPrivacy=-1;long currentPhoneSession=0;String currentCaller="";
        boolean phoneAnswered=false;
        try{Bundle phone=tick.ask("phone_bridge_panel");if(phone!=null){phoneAnswered=true;currentPhoneCaps=phone.getInt("capabilities",0);currentCaller=phone.getString("caller","");currentPrivacy=phone.getInt("privacy",-1);currentPhoneSession=phone.getLong("session",0);}}catch(RuntimeException ignored){}
        final boolean receivedPhone=phoneAnswered;
        final int receivedPhoneCaps=currentPhoneCaps;
        final String receivedCaller=currentCaller;
        final int receivedPrivacy=currentPrivacy;
        final long receivedSession=currentPhoneSession;
        boolean observedVisible=false;
        try { tick.ask("theme_bar_heartbeat");Bundle state=tick.ask("theme_bar_state");observedVisible=state!=null&&state.getBoolean("active",false)&&state.getBoolean("visible",false); } catch(RuntimeException ignored) { }
        final boolean barVisible=observedVisible;
        if(result!=null)configAnswerAt=SystemClock.elapsedRealtime();
        ui.post(new Runnable() { public void run() {
            warmerShowing=warmer;themeEnabled=themePresent;themeStatusKnown=themeStatus==splitbar.ThemeModStatusReader.State.ENABLED || themeStatus==splitbar.ThemeModStatusReader.State.DISABLED_OR_ABSENT;themeBarVisible=barVisible;foregroundSeen(top,navForeground,topAt);carplayForeground=carplayTop;if(top!=null)callScreenFront=callScreen;if(callScreen)callScreenAt=SystemClock.elapsedRealtime();
            // One answer missing does not take the card of a ringing call away either.
            if(receivedPhone || SystemClock.elapsedRealtime()-phoneAnswerAt>kr.blackr.split.core.PhoneBridgeState.TTL_MS){
                if(receivedPhone)phoneAnswerAt=SystemClock.elapsedRealtime();
                boolean otherCall=phoneSession!=receivedSession;
                phoneCapabilities=receivedPhoneCaps;displayedCaller=receivedCaller;phonePrivacy=receivedPrivacy;phoneSession=receivedSession;
                if(otherCall){ui.removeCallbacks(scan);ui.post(scan);}
            }
            renderPhone();
            climateSession=receivedClimate==null?0:receivedClimate.getLong("session",0);
            if(climatePresses!=null)climatePresses.answer(climateAt,climateSession,receivedClimate==null?null:receivedClimate.getIntArray("state"));
            if(!bootStateReady && newBoot!=null){bootStateReady=true;isNewBoot=newBoot.booleanValue();}
            boolean repaint=false;
            // One answer missing changes nothing: scan() itself closes everything when they stay away for 3.5 s.
            if (result == null) { if(SystemClock.elapsedRealtime()-lastConfig>3500){active = false; keys.clear();} }
            else {
                active = result.getBoolean("active", false);splitOff=!active;
                UiColors.mode(result.getString("ui_mode"));
                boolean nextLight=UiColors.light(context.getResources());
                String mediaMode=result.getString("media_mode","off");boolean nextMedia=result.getBoolean("keep_bottom_bar","bottom".equals(mediaMode)), nextPage=result.getBoolean("media_page_enabled","page".equals(mediaMode));
                boolean nextClimate=result.getBoolean("climate_page_enabled",false);boolean nextMap=result.getBoolean("map_page_enabled",false),nextNavi=result.getBoolean("navi_page_enabled",false);
                roundedPanel=result.getBoolean("rounded_panel",true);cover.setRounded(roundedPanel);
                boolean nextCoverage=result.getBoolean("rail_covers_footer",true);
                seatCycle=result.getInt("seat_cycle",0);seatOrder=kr.blackr.split.climate.RailPlan.order(result.getString("rail_seat_order"));railCcnc=result.getBoolean("climate_ccnc",false);
                railItems=result.getStringArray("rail_items");railLeft=result.getStringArray("rail_items_left");railRight=result.getStringArray("rail_items_right");
                if(rail!=null)dress(rail,false);
                if(leftRail!=null)dress(leftRail,true);topDark=result.getBoolean("top_bar_dark",false);
                boolean nextRail=result.getBoolean("climate_rail",false);int nextSide=RailSides.of(result.getString("rail_side"));
                carplayOverlayEnabled=result.getBoolean("carplay_overlay",true);
                quickOn=result.getBoolean("quick_control",false);drawerPleos=!"ccnc".equals(result.getString("drawer_style"));
                stockLook=result.getBoolean("stock_look",false);drawerTint=result.getInt(nextLight?"drawer_tint_light":"drawer_tint_dark",0);
                callBannerEnabled=result.getBoolean("call_banner",true);
                noticeCarplay=result.getBoolean("notice_carplay",true);carplayAutoOpen=result.getBoolean("carplay_auto_open",false);

                boolean styleChanged=BluetoothConnectionNotice.widgetStyle(result.getString("ui_style"));
                if(UiColors.widgetCcnc(result.getBoolean("split_ccnc",false)))styleChanged=true;
                String noticeStyle=result.getString("notice_style");
                if(BluetoothConnectionNotice.style(noticeStyle!=null?noticeStyle:result.getString("ui_style")))styleChanged=true;
                UiColors.tintLight=result.getInt("notice_tint_light",0);UiColors.tintDark=result.getInt("notice_tint_dark",0);
                int nextColor=UiColors.background(nextLight,result.getInt(nextLight?"palette_light":"palette_dark",nextLight?0xff243547:0xff2e3747));
                boolean nextWheel=result.getBoolean("wheel_button",true);
                boolean otherParts=nextWheel!=showWheel || nextRail!=railEnabled || nextSide!=railSide || nextCoverage!=railCoversFooter || styleChanged || nextMedia!=mediaBottom || nextPage!=mediaPage || nextClimate!=climatePage || nextMap!=mapPage || nextNavi!=naviPage;
                if(!otherParts && (nextColor!=panelColor || nextLight!=lightTheme)){panelColor=nextColor;lightTheme=nextLight;repaint=true;}
                if(otherParts){panelColor=nextColor;showWheel=nextWheel;railEnabled=nextRail;railSide=nextSide;railCoversFooter=nextCoverage;kr.blackr.split.climate.RailLog.state("closed for new settings");closeRailEdge();if(naviLook)endKept(false);lightTheme=nextLight;mediaBottom=nextMedia;mediaPage=nextPage;climatePage=nextClimate;mapPage=nextMap;naviPage=nextNavi;detach();ui.removeCallbacks(scan);ui.post(scan);}
                ArrayList<String> next = result.getStringArrayList("selected");
                keys = next == null ? new ArrayList<String>() : next;
                long now=SystemClock.elapsedRealtime();lastConfig=now;
                long requested=result.getLong("close_at",0);
                if(active && requested>lastCloseRequest && requested<=now && now-requested<3000 && !callPanel.closing(now)){
                    lastCloseRequest=requested;callPanel.forget();
                    if(Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)stockClose();
                }
                // Also with the split panel switched off: the stock panel covers the 사용 switch just the same.
                long settingsAt=result.getLong("settings_at",0);
                boolean call=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING||phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE;
                if(mod!=null && mod.enabled() && !callPanel.closing(now) && settingsClose.due(settingsAt,now,Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1),call)){
                    if(climateRequest!=0)closeClimatePopup(false);else climatePanelOwnership.release();
                    callPanel.forget();
                    boolean[] dispatched={false};stockClose(dispatched);
                    if(dispatched[0]){settingsClose.closed(settingsAt);android.util.Log.i("CustomSplitUi","split closed for the theme settings");}
                }
                if(repaint)repaint();
            }
            long requestedClimate=receivedClimateHost==null?0:receivedClimateHost.getLong("request",0);
            boolean wanted=receivedClimateHost!=null&&receivedClimateHost.getBoolean("wanted",false);
            int splitState=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            if(wanted && climateHostReady && climateSession>0 && (splitState==0||splitState==1)
                    && requestedClimate>0 && (requestedClimate!=lastClimateRequest||climateSession!=lastClimateSession)){
                lastClimateSession=climateSession;
                lastClimateRequest=requestedClimate;
                climateRequest=requestedClimate;
                climateClosingOwnedCover=false;
                climatePanelOwnership.keepForNewPopup();
                climateRailRestore.reopened(climateRailToken);
                if(climatePopupCard!=null){climatePopupCard.animate().cancel();climatePopupCard.setTranslationX(0);}
                if(splitState==0 && Boolean.TRUE.equals(carplayForeground)){
                    // The stock split panel cannot open over CarPlay; the overlay panel hosts the popup instead (see scan).
                    climateProjection=true;android.util.Log.i("SplitClimatePopup","carplay overlay host requested");
                }else if(splitState==0 && !climatePanelOwnership.ownsPanel() && !climatePanelOwnership.openingPending()){
                    climateRailToken=climateRailRestore.capture(SystemClock.uptimeMillis(),splitState,railRequested);
                    boolean[] dispatched={false};stockClose(dispatched);
                    if(dispatched[0])climatePanelOwnership.openingDispatched(SystemClock.uptimeMillis());
                    else refuseClimate("no split handle on this screen");
                }
                ui.removeCallbacks(scan);ui.post(scan);
            }else if(!wanted&&climateRequest!=0&&(requestedClimate==0||requestedClimate==climateRequest)){closeClimatePopup(true);ui.removeCallbacks(scan);ui.post(scan);}
        }});
        if (worker != null) worker.postDelayed(this, 1000);
    }};
    private final AirCleaningNotice airNotice=new AirCleaningNotice();
    private final Runnable scan = new Runnable() { public void run() {
        try {
            if(appsDialog!=null && (!appsDialog.isShowing() || !(railAppsDialog?canShowRailApps():canShowApps())))dismissApps();
            placeBelowClock();quickControl();appDrawer();
            makeWayForCamera();
            lookAside();
            mapAside();
            phoneHostWilling=!stockLook&&mod!=null&&mod.enabled()&&active&&callGuard!=null&&phoneFeedReady&&SystemClock.elapsedRealtime()-lastConfig<=3500;
            boolean incoming=!stockLook && phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING && (phoneCapabilities&3)==3;
            boolean activePhone=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE&&phoneEndControl!=null&&phoneEndControl.canEnd();
            boolean noticeEnabled=!stockLook && mod!=null && mod.enabled() && active && callGuard!=null && !callGuard.stockRequired()
                    && !incoming && !activePhone && !warmerShowing && SystemClock.elapsedRealtime()-lastConfig<=3500;
            airNotice.update(noticeEnabled?window("SS_OSD_Window",2046):null, rail!=null && rail.isShown()?rail.getWidth():0);
            if(airBlockNotice!=null)airBlockNotice.validate();
            climateHostReady=mod!=null&&mod.enabled()&&active&&callGuard!=null&&!incoming&&!activePhone
                    &&!callGuard.stockRequired()&&climateSession>0&&SystemClock.elapsedRealtime()-lastConfig<=3500;
            // While the split slides in or out there is no handle for a moment; only a lasting "no" counts.
            if(climateCanOpen())climateOpenAt=SystemClock.uptimeMillis();
            boolean opens=climateHostReady && climateOpenAt!=0 && SystemClock.uptimeMillis()-climateOpenAt<600;
            if(opens!=climateOpens){climateOpens=opens;wakeConfigWorker();}
            if(incoming||activePhone||(callGuard!=null&&callGuard.stockRequired())){
                climateRailRestore.cancel();climateRailToken=-1;climateCloseGestureAt=0;
                if(climateRequest!=0)closeClimatePopup(false);
                else climatePanelOwnership.release();
            }
            // A call the stock knows of and we do not (yet) changes nothing here: its own page in this panel says only that the

            if (mod == null || !mod.enabled() || !active || callGuard == null || settingsSilent()) {
                cancelClimateRestore();
                observeOpeningWindow(null);
                if(projectionOverlay!=null)projectionOverlay.destroy();
                kr.blackr.split.climate.RailLog.state("away: on="+(mod!=null&&mod.enabled()&&active)+" call="+(callGuard==null||callGuard.stockRequired())+" settings "+(settingsSilent()?"silent":"ok"));
                endCallBanner();closeRailEdge();removeAllLeaving();detach();
                if(callPanel.watching())callPanel.closeNow(SystemClock.elapsedRealtime(),Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1),splitNotes(),false,false,true);
            } else {
                View root = window("com.mobis.splitscreen.right", 2045);
                observeOpeningWindow(root);
                int state = Settings.System.getInt(context.getContentResolver(), "split_screen_status", -1);
                panelRailState.onSplitState(state);
                if((state==0||state==1)&&state!=previousSplitState){
                    if(!naviLook)railRequested=false;   // in the ccNC look the card's coming and going leaves the bar as it is
                    previousSplitState=state;splitTurnedAt=SystemClock.uptimeMillis();
                    lookUntil=SystemClock.uptimeMillis()+8000;
                }
                boolean phonePriority=incoming||activePhone||(callGuard!=null&&callGuard.stockRequired());
                long climateNow=SystemClock.uptimeMillis();
                boolean openingAsked=climatePanelOwnership.openingPending();
                if(climatePanelOwnership.observeOpening(climateNow,state,phonePriority,climateRequest!=0))climateRailRestore.openedOwned(climateRailToken);
                else if(openingAsked && !climatePanelOwnership.openingPending() && state==0 && climateRequest!=0 && climateShownRequest!=climateRequest)refuseClimate("the split did not open");
                if(!climatePanelOwnership.openingPending()&&!climatePanelOwnership.ownsPanel()&&climateCloseGestureAt==0){climateRailRestore.cancel();climateRailToken=-1;}
                if(state==0 && climateCloseGestureAt!=0){
                    climateCloseGestureAt=0;climatePanelOwnership.release();
                    if(climateRequest!=0&&!phonePriority){
                        boolean[] dispatched={false};stockClose(dispatched);
                        if(dispatched[0])climatePanelOwnership.openingDispatched(climateNow);
                        else {climateRailRestore.cancel();climateRailToken=-1;}
                    }else{
                        Boolean restore=climateRailRestore.observe(climateRailToken,climateNow,state,phonePriority);
                        if(restore!=null)railRequested=restore.booleanValue();
                        climateRailToken=-1;
                    }
                }
                if(climatePanelOwnership.shouldClose(climateNow,state,phonePriority) && climateRequest==0
                        && (climateCloseGestureAt==0 || climateNow-climateCloseGestureAt>=1200)){
                    boolean[] dispatched={false};stockClose(dispatched);
                    if(dispatched[0])climateCloseGestureAt=climateNow;
                }
                if(climateClosingOwnedCover && climateRequest==0
                        && !climatePanelOwnership.ownsPanel() && !climatePanelOwnership.openingPending()){
                    climateClosingOwnedCover=false;
                    if(climateOverlay!=null)climateOverlay.hide();
                }
                if(!climatePanelOwnership.ownsPanel()&&!climatePanelOwnership.openingPending()&&climateCloseGestureAt!=0&&state!=0){
                    climateRailRestore.cancel();climateRailToken=-1;climateCloseGestureAt=0;
                }
                if(edgeRestorePending||(stockGripLease!=null&&!stockGripLease.acquired()))closeRailEdge();
                // A call has the map for itself: the bar over the whole height goes at the moment of the word, and is back after it.
                boolean railStays=!warmerShowing && !(belowClock && phonePriority);railStaysNow=railStays;
                if(railHandedOver!=null){
                    if(naviLook){if(!keptStays(state,railStays))endKept(railStays && mapNow && belowClock && !atOnce() && !cameraAside.on());}
                    else if(state!=1 || !railStays || SystemClock.uptimeMillis()-railHandedAt>HAND_OVER_MS)endHandOver();
                }
                if (state==0 && railEnabled && Boolean.TRUE.equals(navigationForeground) && railStays) {
                    View anchor=window("SS_Button_Window",2026);
                    boolean present=anchor!=null && anchor.isShown() && anchor.getWindowToken()!=null, inPlace=present && stockGripPositionValid(anchor);
                    boolean gone=railPresence.handleGone(!inPlace,standaloneRail!=null&&present&&!cameraShown(SystemClock.elapsedRealtime()),SystemClock.elapsedRealtime());
                    if(inPlace) {
                        boolean wanted=naviLook?stripWanted():railRequested;
                        if((edgeWindow!=null)!=stripGripHere() || edgeAnchor!=anchor || edgeExpanded!=wanted || !stockGripPositionMatches(anchor) || !standsAt(edgeWindow,NaviLook.grip(belowClock,anchor.getResources().getDisplayMetrics().heightPixels,STOCK_HANDLE_TOP))) showRailEdge(anchor,wanted,false);
                        kr.blackr.split.climate.RailLog.state(edgeWindow==null?"no window could be added":standaloneRail!=null?"open over the map":"handle over the map");
                    } else if(gone && naviLook && railHandedOver!=null && SystemClock.uptimeMillis()-splitTurnedAt<CARD_FOLD_MS) {
                        // The card has just folded and the stock handle is on its way to the edge (about 0.4 s): the bar that stood
                        // beside the card stands on as it is, and is taken over when the handle has arrived (showRailEdge).
                        kr.blackr.split.climate.RailLog.state("stays while the card folds");
                    } else if(gone) {
                        kr.blackr.split.climate.RailLog.state("away: the stock handle is "+(anchor==null?"missing":present?"elsewhere":"hidden"));
                        closeRailEdge();if(naviLook)endKept(false);
                    }
                } else {
                    railPresence.handleGone(false,false,0);
                    kr.blackr.split.climate.RailLog.state(state!=0?"in the panel, split="+state:!railEnabled?"off in the settings":warmerShowing?"away: heat / vent popup":!railStays?"away: call":"away: in front is "+foregroundName);
                    if(state==1 && belowClock && railStays && railEnabled && standaloneRail!=null && standaloneRail.isAttachedToWindow() && !cameraAside.on()){
                        // The split opens beside the open bar: it stands still, and so does the clock.
                        railHandedOver=standaloneRail;railHandedAt=SystemClock.uptimeMillis();
                        if(rail==standaloneRail && !naviLook)rail=null;standaloneRail=null;
                    }
                    closeRailEdge();
                    if(state==0 && railEnabled && SystemClock.uptimeMillis()<lookUntil)lookForNavigation();
                }
                // Incoming call as a top banner (받기·끊기); answering opens the widget on the call.
                callBannerActive=incoming && callBannerEnabled && showIncomingBanner();
                if(!callBannerActive)endCallBanner();
                if(callBannerActive){
                    answeredOpenPending=true;
                    phoneCardUp(incomingBanner.visible());
                }else if(activePhone && answeredOpenPending){
                    answeredOpenPending=false;
                    if(state==0)openForCall();
                }else if(!incoming && !activePhone)answeredOpenPending=false;
                if(voiceAnswerAt!=0){
                    long now=SystemClock.elapsedRealtime();
                    if(now-voiceAnswerAt>VOICE_OPEN_WAIT_MS||phonePriority||climateRequest!=0||warmerShowing){voiceAnswerAt=0;if(voiceShownAt==0)voiceOwnsPanel=false;}
                    else if(state==0&&now-voiceAnswerOpenAttempt>2500){
                        voiceAnswerOpenAttempt=now;
                        boolean[] dispatched={false};stockClose(dispatched);
                        if(dispatched[0])voiceOwnsPanel=true;
                    }
                }
                if(voiceShownAt!=0&&!voiceClosing&&(phonePriority||climateRequest!=0||SystemClock.elapsedRealtime()-voiceShownAt>VOICE_POPUP_MS))closeVoicePopup(!phonePriority&&climateRequest==0);
                if(!callBannerActive&&incoming&&state==0&&SystemClock.elapsedRealtime()-phoneOpenAttempt>2500)openForCall();
                boolean leavingCall=closeAfterCall(state,phonePriority);
                if(state>=0&&!incoming&&!activePhone&&climateRequest==0&&!climatePanelOwnership.ownsPanel()&&!climatePanelOwnership.openingPending()){boolean open=state==1&&!leavingCall&&!callPanel.closing(SystemClock.elapsedRealtime());boolean booted=bootStateReady&&closePolicy.onBoot(isNewBoot,open,false);

                    boolean close=booted || closePolicy.onForeground(callScreenFront?null:navigationForeground,open,false);if(close){callPanel.forget();kr.blackr.split.climate.RailLog.line("the theme closes the open panel: "+(booted?"first look after a start":"the map was left"));lookUntil=SystemClock.uptimeMillis()+8000;stockClose();detach();syncMediaController();ui.postDelayed(this,250);return;}}
                boolean cameraShown=cameraShown(SystemClock.elapsedRealtime());
                boolean climateOverCarplay=climateProjection && climateRequest!=0 && Boolean.TRUE.equals(carplayForeground) && state==0
                        && !phonePriority && !cameraShown;
                boolean climateLeaving=climateOpenedProjection && climateRequest==0 && climateOverlay!=null && climateOverlay.isShowing();
                boolean projectionAllowed=(carplayOverlayEnabled && Boolean.TRUE.equals(carplayForeground) && state==0
                        && !phonePriority && !warmerShowing && !cameraShown) || climateOverCarplay || climateLeaving;
                if(projectionOverlay==null)projectionOverlay=new ProjectionOverlay(context,projectionPort());
                projectionOverlay.update(projectionAllowed,railEnabled);
                if(climateOverCarplay && !projectionOverlay.isOpen()){
                    projectionOverlay.open();climateOpenedProjection=projectionOverlay.isOpen();
                    android.util.Log.i("SplitClimatePopup","carplay overlay opened="+climateOpenedProjection);
                    ui.postDelayed(scan,80);ui.postDelayed(scan,250);
                }
                if(climateRequest==0 && !climateLeaving){
                    // The panel was opened only for the popup: fold it again once the card has left.
                    if(climateOpenedProjection){climateOpenedProjection=false;projectionOverlay.close();}
                    climateProjection=false;
                }
                if(projectionOverlay.isOpen()){
                    FrameLayout overlayFrame=projectionOverlay.frame();
                    if(projectionOverlay.owns(parent) && climateRequest!=0 && climateOverlay!=null && climatePopupCard!=null && !cover.showingStock()
                            && !(phoneOverlay!=null&&phoneOverlay.isShowing())){
                        boolean alreadyShowing=climateOverlay.isShowing();
                        if(climateOverlay.show()){
                            if(climateShownRequest!=climateRequest){climateShownRequest=climateRequest;wakeConfigWorker();android.util.Log.i("SplitClimatePopup","shown over carplay");}
                            if(!alreadyShowing && overlayFrame!=null){climatePopupCard.setTranslationX(overlayFrame.getWidth());climatePopupCard.animate().translationX(0).setDuration(280).start();}
                        }
                    }else if(climateRequest!=0 && climateProjection)ui.postDelayed(scan,120);
                    if(!projectionOverlay.owns(parent) && overlayFrame!=null && overlayFrame.getWidth()>0 && overlayFrame.getHeight()>0){
                        detach();attachingOverlay=true;try{attach(overlayFrame);}finally{attachingOverlay=false;}
                    }
                    if(projectionOverlay.owns(parent) && cover.attached() && pager!=null){
                        // 1.3.3 on the car: the clock page covered the heat/vent card here; pages stay hidden while a card is up, as on the map.
                        boolean cardUp=(climateOverlay!=null&&climateOverlay.isShowing())||(phoneOverlay!=null&&phoneOverlay.isShowing())||(voicePopup!=null&&voicePopup.isShowing());
                        if(!cardUp)updatePages();
                        // 1.3.4 on the car: the page's "연결 중" line stayed above the card (the page was hidden before it connected).
                        if(cardUp){if(status!=null)status.setVisibility(View.GONE);if(indicator!=null)indicator.setVisibility(View.GONE);}
                        else if(indicator!=null)indicator.setVisibility(View.VISIBLE);
                        pager.setVisible(!cover.showingStock()&&!cardUp);
                    }
                } else {
                int id = root == null ? 0 : root.getResources().getIdentifier("main_view", "id", "com.mobis.splitscreen.right");
                View candidate = id == 0 ? null : root.findViewById(id);
                if (state != 1 || root == null || !root.isShown() || !(candidate instanceof FrameLayout)
                        || !candidate.isShown() || candidate.getWidth() <= 0 || candidate.getHeight() <= 0) detach();
                else {
                    if (candidate != parent || !cover.attached()) { detach(root==panelRoot); attach((FrameLayout) candidate); panelRoot=root; }
                    if((incoming||activePhone)&&climateRequest!=0)closeClimatePopup(false);
                    if(phoneOverlay!=null){if(((incoming&&!callBannerActive)||activePhone)&&!cover.showingStock()){phoneOverlay.show();renderPhone();}else if((!incoming||callBannerActive)&&!activePhone&&!leavingCall)phoneOverlay.hide();}
                    boolean displayingPhone=phoneOverlay!=null&&phoneOverlay.isShowing();
                    if(!displayingPhone&&climateRequest!=0&&climateOverlay!=null&&!cover.showingStock()){
                        boolean alreadyShowing=climateOverlay.isShowing();
                        if(climateOverlay.show()){
                            if(climateShownRequest!=climateRequest){climateShownRequest=climateRequest;wakeConfigWorker();}
                            if(!alreadyShowing){climatePopupCard.setTranslationX(candidate.getWidth());climatePopupCard.animate().translationX(0).setDuration(280).start();}
                        }
                    }
                    if(!displayingPhone&&climateRequest==0&&voiceAnswerAt!=0&&voicePopup!=null&&!cover.showingStock()&&!(climateOverlay!=null&&climateOverlay.isShowing())){
                        voiceCard.render(voiceAnswer);
                        if(voicePopup.isShowing()||voicePopup.show()){
                            voiceCard.animate().cancel();voiceClosing=false;
                            if(voiceShownAt==0){voiceCard.setTranslationX(candidate.getWidth());voiceCard.animate().translationX(0).setDuration(280).start();}
                            voiceShownAt=SystemClock.elapsedRealtime();voiceAnswerAt=0;
                            android.util.Log.i("CustomSplitVoice","answer popup shown ownsPanel="+voiceOwnsPanel);
                        }
                    }
                    boolean displayingClimate=(climateOverlay!=null&&climateOverlay.isShowing())||(voicePopup!=null&&voicePopup.isShowing());
                    if(indicator!=null)indicator.setVisibility(displayingPhone||displayingClimate?View.GONE:View.VISIBLE);if(displayingPhone||displayingClimate){if(title!=null)title.setVisibility(View.GONE);if(status!=null)status.setVisibility(View.GONE);}
                    if(!callBannerActive)phoneCardUp(incoming&&phoneOverlay!=null&&phoneOverlay.isShowing()&&candidate.isShown());
                    boolean panelRailAvailable=railEnabled && !cover.showingStock() && railStays;
                    boolean showPanelRail=naviLook?panelRailAvailable && stripWanted() && belowClock:panelRailState.showPanelRail(panelRailAvailable);
                    if(naviLook){dropPanelRail();keepRail(showPanelRail && !leftOnly());}
                    else if(!railStays)dropPanelRail();else updatePanelRail(root, candidate, showPanelRail && !leftOnly());
                    updatePanelRailGrip(root, naviLook?panelRailAvailable && mapNow && belowClock && !leftOnly():panelRailAvailable, showPanelRail);
                    cover.setWarmerDimmed(warmerShowing);
                    updateReservation(root);
                    if (pager != null) { boolean showingPhone=phoneOverlay!=null&&phoneOverlay.isShowing();if(!showingPhone&&!displayingClimate)updatePages();pager.setVisible(!cover.showingStock()&&!showingPhone&&!displayingClimate); }
                }
                }
            }
        } catch (RuntimeException ignored) { kr.blackr.split.climate.RailLog.state("scan failed: "+ignored);airNotice.clear(); if(incomingBanner!=null)incomingBanner.clear(); callBannerActive=false; if(projectionOverlay!=null)projectionOverlay.destroy(); detach(); }
          catch (ReflectiveOperationException ignored) { airNotice.clear(); detach(); }
          catch (LinkageError failure) { airNotice.clear(); android.util.Log.e("CustomSplitMedia","Panel API unavailable",failure); detach(); }
        if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
        if(connectedOsdHooked){
            BluetoothNoticeHost.State ready=stockNoticeHost==null?null:stockNoticeEvidence();
            // Also when only the camera's state is missing: the card waits a moment for it (StockNoticeHost).
            stockNoticeReadyAt=ready!=null && (ready.later || ready.permitted && ready.layout!=null && ready.layout.valid())?SystemClock.elapsedRealtime():0;
        }
        try{veilStock();}
        catch(ReflectiveOperationException | RuntimeException | LinkageError unavailable){veil.set(null,false);}
        syncMediaController();
        try{standHandle();panelTouch.look(panelRoot);makeWayForCamera();tellNavigation();}
        catch(RuntimeException | LinkageError unavailable){android.util.Log.w("CustomSplitMedia","right end of the map: "+unavailable);}
        if(rail!=null)rail.setAppsAvailable(railAppsFrom(rail));if(leftRail!=null)leftRail.setAppsAvailable(railAppsFrom(leftRail));
        int width=railCoversFooter && rail!=null && rail.isShown() && rail.getWindowToken()!=null ? rail.getWidth() : 0;
        boolean shown=rail!=null && rail.isShown() && rail.getWindowToken()!=null;
        if(width!=visibleRailWidth || shown!=railIsShown){visibleRailWidth=width;railIsShown=shown;postHeartbeat();}
        ui.postDelayed(this, 250);
    }};





    @Override public void zygoteInit(ModContext m) {
        removeStockTiles();
        // The voice app starts ~10 s after boot; on some boots its own appLoaded never hooked the skin

        VoiceSkin.install(m,null);
    }
    /** HMG-API reads its tile list when the menu loads; trimmed again in the menu apps themselves. */
    static void removeStockTiles() {
        try{
            Class<?> mods=Class.forName("hmgapi.hook.Mods");
            java.lang.reflect.Field list=mods.getDeclaredField("launcher");list.setAccessible(true);
            java.util.List<?> entries=(java.util.List<?>)list.get(null);
            int removed=0;
            synchronized(mods){
                for(java.util.Iterator<?> it=entries.iterator();it.hasNext();){
                    Object e=it.next();
                    java.lang.reflect.Field pkg=e.getClass().getDeclaredField("packageName");pkg.setAccessible(true);
                    Object name=pkg.get(e);

                    it.remove();removed++;
                }
            }
            android.util.Log.i("CustomSplitMenu","stock menu tiles removed="+removed);
        }catch(Exception | LinkageError failure){android.util.Log.w("CustomSplitMenu","stock menu tiles kept: "+failure);}
    }
    @Override public void appLoaded(ModContext m, LoadedApp app) {
        if(app==null)return;
        StockShape.use(m);
        StockPopup.install(m,app);   // the stock popups of every stock program, in the ccNC style (PopupLook)
        if("com.android.launcher3".equals(app.packageName)||"com.hkmc.system.app.homesetting".equals(app.packageName)){

            removeStockTiles();
            CcncHome.install(m,app);
            return;
        }
        if("com.daudio.app.dipo".equals(app.packageName)){
            kr.blackr.split.media.CarPlayControlBridge.install(m,app);
            kr.blackr.split.media.CarPlayCallKeyHook.install(m,app);
            kr.blackr.split.media.CarPlayHint.install(m,app);
            StockNoticeRelay.install(m,app);
            return;
        }
        if("com.hkmc.telematics.service.apps.climate".equals(app.packageName)
                || "com.android.vehiclesettings".equals(app.packageName)
                || "com.android.btsettings".equals(app.packageName)
                || "com.daudio.app.dvrs".equals(app.packageName)
                || "com.google.android.projection.sink".equals(app.packageName)){
            StockNoticeRelay.install(m,app);
            return;
        }
        if("com.mnsoft.navi".equals(app.packageName)){
            NaviVoiceFocus.install(m,app);
            StockNoticeRelay.install(m,app);
            HomeTurnRelay.install(m,app);
            NaviCardRelay.install(m,app);
            return;
        }
        if(VoiceSkin.PACKAGE.equals(app.packageName)){
            VoiceSkin.install(m,app);
            StockNoticeRelay.install(m,app);
            return;
        }
        if("com.hkmc.bluetooth".equals(app.packageName)){
            StockNoticeRelay.install(m,app);
            try{if(phoneUiProbe==null)phoneUiProbe=new StockPhoneUiProbe(app.context,app.context.getClassLoader());if(m.enabled())phoneUiProbe.start();}catch(Exception ignored){}catch(LinkageError ignored){}
            return;
        }
        // SystemUI: the engine names the first package in its process, which is the keyguard's.
        if("com.android.keyguard".equals(app.packageName)||"com.android.systemui".equals(app.packageName)){TopBand.install(m,app);StartScreens.install(m,app);return;}
        if (MediaHome.PACKAGE.equals(app.packageName)) {   // the window that MEDIA pressed long opens
            StockNoticeRelay.install(m,app);MediaHome.install(m,app);
            return;
        }
        if (!"com.mobis.splitscreen.right".equals(app.packageName)) {
            StockNoticeRelay.install(m,app);   // every other stock app: unlisted notices are written to the mod log
            return;
        }
        mod = m; context = app.context;
        VoiceSplitGate.install(m);
        VoiceSplitGate.setCheck(new VoiceSplitGate.Check(){
            @Override public boolean mayFold(){return voiceMayFold();}
            @Override public boolean mayHold(){return voiceMayHold();}
        });
        OpenGripShift.install(m);
        StockVeil.watch(m,new StockVeil.Comes(){
            @Override public void window(View root){if(ui!=null && StockVeil.wanted(mod!=null && mod.enabled(),lastConfig>0,splitOff,false))veil.set(root,true);}
            @Override public void grip(View root){gripComes(root);}
        });

        if(heightLease==null)heightLease=new PanelHeightLease((WindowManager)context.getSystemService(Context.WINDOW_SERVICE));
        try { Class<?> home=Class.forName("com.mobis.splitscreen.right.SplitScreenHome",false,context.getClassLoader());callGuard=new StockCallGuard(home);phoneEndControl=new StockPhoneEndControl(home); }
        catch(Exception e){callGuard=null;} catch(LinkageError e){callGuard=null;}
        if (ui == null) ui = new Handler(Looper.getMainLooper());
        if(MEDIA_OFF_REPLACEMENT_READY && mediaOffNoticeHook==null){
            mediaOffNoticeHook=MediaOffNoticeHook.create(m,app,ui,()->mediaOffEvidence());
            if(mediaOffNoticeHook!=null && !mediaOffNoticeHook.install(m,app))mediaOffNoticeHook=null;
        }
        try{StockExtraFeed.borrowStockNavi(app.context.getClassLoader());}catch(RuntimeException | LinkageError ignored){}
        try{if(app.context!=null)StockExtraFeed.start(app.context.getApplicationContext()!=null?app.context.getApplicationContext():app.context);}catch(RuntimeException | LinkageError ignored){}
        if(app.context!=null)StockStatusTap.install(app.context.getClassLoader(),app.context.getApplicationContext()!=null?app.context.getApplicationContext():app.context);
        final long hookedAt=SystemClock.elapsedRealtime();
        if(!connectedOsdHooked)connectedOsdHooked=ConnectedOsdHook.install(m,app,ui,new ConnectedOsdHook.Target(){
            private final ConnectedWait wait=new ConnectedWait(ui);
            private boolean ready(){
                long at=stockNoticeReadyAt,now=SystemClock.elapsedRealtime();
                return stockNoticeHost!=null && at>0 && now>=at && now-at<=700;
            }
            /** This process has just come up and the settings app has not answered yet: the banner may still be on its way. */
            private boolean starting(){return m.enabled() && lastConfig==0 && SystemClock.elapsedRealtime()-hookedAt<=60000;}
            public boolean wanted(int type){
                if(stockLook)ui.post(()->follow(type));
                return (type==ConnectedOsdHook.CARPLAY || type==ConnectedOsdHook.ANDROID_AUTO) && noticeCarplay && (ready() || starting());
            }
            /** Without the ccNC style the stock shows its own card; what is chosen to follow the connection still does. */
            private void follow(int type){
                if(stockLook && type==ConnectedOsdHook.CARPLAY && carplayAutoOpen && active && m.enabled() && !cameraShown(SystemClock.elapsedRealtime()))StockNoticeRelay.openCarPlay(context);
            }
            public void show(int type,String name,Runnable stock){
                // Held back before the settings app had answered: the stock's card comes from here then.
                final Runnable fallback=()->{stock.run();follow(type);};
                final long until=SystemClock.elapsedRealtime()+ConnectedWait.HOLD_MS;   // for the host and the camera together
                wait.show(()->!noticeCarplay || !m.enabled() || cameraShown(SystemClock.elapsedRealtime())?ConnectedWait.STOCK:ready()?ConnectedWait.READY:ConnectedWait.NOT_YET,()->card(type,name,until,fallback),fallback);
            }
            private void card(int type,String name,long until,Runnable fallback){
                StockNoticeHost host=stockNoticeHost;
                if(host==null){fallback.run();return;}
                if(type==ConnectedOsdHook.ANDROID_AUTO){
                    host.showLocal(StockNoticeKind.ANDROID_AUTO_CONNECTED,StockNoticeKind.connectedText(name),false,until,fallback);
                    return;
                }
                boolean open=carplayAutoOpen;
                host.showLocal(StockNoticeKind.CARPLAY_CONNECTED,StockNoticeKind.connectedText(name),open,until,fallback);
                if(open)StockNoticeRelay.openCarPlay(context);
            }
            public void cancel(int type){wait.cancel();StockNoticeHost host=stockNoticeHost;if((type==ConnectedOsdHook.CARPLAY || type==ConnectedOsdHook.ANDROID_AUTO) && host!=null)host.clearLocal();}
        });
        if(airBlockNotice==null)airBlockNotice=new AirBlockNotice(ui,context,()->airBlockLayout());
        if(airSafetyReceiver==null){
            airSafetyReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                long now=SystemClock.elapsedRealtime(),sent=i.getLongExtra("time",-1);
                airSafetyKnown=i.getBooleanExtra("reverse_known",false)&&sent>=0&&sent<=now&&now-sent<=1000;
                airSafetyReverse=i.getBooleanExtra("reverse",true);
                airSafetyFullscreen=i.getBooleanExtra("fullscreen",true);airSafetyAt=sent;
                if(airBlockNotice!=null)airBlockNotice.validate();
                if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            }};
            try{context.registerReceiver(airSafetyReceiver,new android.content.IntentFilter("dev.blackr.ccnc.shortcuts.AIR_SAFETY_STATUS"),"android.permission.STATUS_BAR_SERVICE",ui);}
            catch(RuntimeException failure){airSafetyReceiver=null;airSafetyKnown=false;}
        }
        listenForCamera();
        if(cameraVisibilityReceiver==null){
            cameraVisibilityReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                long now=SystemClock.elapsedRealtime();
                if(i==null || !i.hasExtra("known") || !i.hasExtra("session") || !i.hasExtra("sequence") || !i.hasExtra("time")
                        || (i.getBooleanExtra("known",false) && !i.hasExtra("visible"))){
                    cameraVisibility.clear();
                }else{
                    cameraVisibility.accept(i.getLongExtra("session",0),i.getLongExtra("sequence",0),
                            i.getLongExtra("time",0),now,i.getBooleanExtra("known",false),i.getBooleanExtra("visible",false));
                }
                if(cameraShown(now)!=cameraAside.on()){
                    try{makeWayForCamera();}catch(RuntimeException | LinkageError ignored){}
                    ui.removeCallbacks(scan);ui.post(scan);
                }
                if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            }};
            try{context.registerReceiver(cameraVisibilityReceiver,new android.content.IntentFilter("dev.blackr.ccnc.shortcuts.CAMERA_VISIBILITY"),"android.permission.STATUS_BAR_SERVICE",ui);}
            catch(RuntimeException failure){cameraVisibilityReceiver=null;cameraVisibility.clear();}
        }
        if(reverseEvidenceReceiver==null){
            reverseEvidenceReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                long now=SystemClock.elapsedRealtime();
                if(i==null || !i.hasExtra("known") || !i.hasExtra("session") || !i.hasExtra("sequence") || !i.hasExtra("time")
                        || (i.getBooleanExtra("known",false) && !i.hasExtra("reverse"))){reverseEvidence.clear();}
                else reverseEvidence.accept(i.getLongExtra("session",0),i.getLongExtra("sequence",0),
                        i.getLongExtra("time",0),now,i.getBooleanExtra("known",false),i.getBooleanExtra("reverse",false));
                if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            }};
            try{context.registerReceiver(reverseEvidenceReceiver,new android.content.IntentFilter("dev.blackr.ccnc.shortcuts.REVERSE_EVIDENCE"),"android.permission.STATUS_BAR_SERVICE",ui);}
            catch(RuntimeException failure){reverseEvidenceReceiver=null;reverseEvidence.clear();}
        }
        if(stockVoiceReceiver==null){
            stockVoiceReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                // The voice app shows one of its own screens: the kept card leaves its place at once, not at the next look.
                try{if(VoiceSplitGate.release()){stockVoiceSince=stockVoiceTold=SystemClock.elapsedRealtime();stockVoiceCover(true);}}catch(RuntimeException | LinkageError ignored){}
            }};
            android.content.IntentFilter screens=new android.content.IntentFilter(NaviVoiceFocus.STOCK_SCENE);screens.addAction(VoiceSkin.STOCK_VIEW);
            try{context.registerReceiver(stockVoiceReceiver,screens,null,ui);}
            catch(RuntimeException failure){stockVoiceReceiver=null;}
        }
        if(pictureReceiver==null){
            pictureReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                if(i!=null && picture.word(i.getLongExtra("run",0),i.getLongExtra("time",0),i.getBooleanExtra("shown",false),i.getBooleanExtra("more",false),SystemClock.elapsedRealtime())){slidePicture(i);lookAside();}
            }};
            try{context.registerReceiver(pictureReceiver,new android.content.IntentFilter(kr.blackr.split.core.PictureAside.WORD),null,ui);}
            catch(RuntimeException failure){pictureReceiver=null;}
        }
        if(rightReceiver==null){
            rightReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){rightSide.asked();leftTold.asked();tellNavigation();}};
            try{context.registerReceiver(rightReceiver,new android.content.IntentFilter(RightSide.ASK),null,ui);}
            catch(RuntimeException failure){rightReceiver=null;}
        }
        if(screenReceiver==null){
            screenReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
                if(i==null)return;
                mapStrip.said(i.getBooleanExtra("map",true),i.getLongExtra("time",0),SystemClock.elapsedRealtime());
                movedMap.said(i.getStringExtra("kind"),i.getLongExtra("time",0),SystemClock.elapsedRealtime());
                ui.removeCallbacks(scan);ui.post(scan);
            }};
            try{context.registerReceiver(screenReceiver,new android.content.IntentFilter(kr.blackr.split.core.MapStrip.SCREEN),null,ui);}
            catch(RuntimeException failure){screenReceiver=null;}
        }
        if(mediaHomeReceiver==null){
            mediaHomeReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){if(i!=null){mediaHome.page(i.getBooleanExtra("up",false));tellNavigation();}}};
            try{context.registerReceiver(mediaHomeReceiver,new android.content.IntentFilter(MediaHomeSide.UP),null,ui);}
            catch(RuntimeException failure){mediaHomeReceiver=null;}
        }
        if(airBlockHost==null)airBlockHost=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(new android.os.ResultReceiver(ui){
            @Override protected void onReceiveResult(int code,Bundle request){airBlockNotice.receive(code,request);}
        });
        if(splitStateObserver==null){
            splitStateObserver=new android.database.ContentObserver(ui){@Override public void onChange(boolean selfChange){
                try{
                    tellNavigation();
                    if(Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)scanOpeningSoon();
                    else{ui.removeCallbacks(openingScan);ui.removeCallbacks(scan);ui.post(scan);}
                }catch(RuntimeException ignored){ui.removeCallbacks(scan);ui.post(scan);}
            }};
            try{context.getContentResolver().registerContentObserver(Settings.System.getUriFor("split_screen_status"),false,splitStateObserver);}
            catch(RuntimeException ignored){splitStateObserver=null;}
        }
        if(pickerHost==null)pickerHost=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(new android.os.ResultReceiver(ui){
            @Override protected void onReceiveResult(int code,Bundle request){if(code==1)openApps(request);}
        });
        if(phoneFeed==null)phoneFeed=new StockPhoneFeed(ui,new StockPhoneFeed.Listener(){public void onUpdate(int state,String name,String number,long duration){phoneStateObserved=true;kr.blackr.split.core.PhoneState.Kind before=phoneState.kind;phoneState=kr.blackr.split.core.PhoneState.fromStock(state,name,number,duration);if(phoneState.kind!=before){ui.removeCallbacks(scan);ui.post(scan);}renderPhone();if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();}});
        phoneFeedReady=phoneFeed.start(context.getClassLoader());
        if (mediaController == null) mediaController=new kr.blackr.split.media.BluetoothMediaController(context,ui,new kr.blackr.split.media.BluetoothMediaController.Listener(){
            public void onBluetoothArtwork(String title,android.graphics.Bitmap image){if(mediaCard!=null)mediaCard.setPanelArtwork(title,image);}
            public void onArtwork(String title,byte[] data){if(mediaCard!=null)mediaCard.setArtwork(title,data);}
            public void onMedia(splitmedia.MediaSnapshot value){railMediaState.update(value.mode,value.playback==splitmedia.MediaSnapshot.Playback.PLAYING?kr.blackr.split.climate.RailMediaState.Playback.PLAYING:value.playback==splitmedia.MediaSnapshot.Playback.PAUSED?kr.blackr.split.climate.RailMediaState.Playback.PAUSED:kr.blackr.split.climate.RailMediaState.Playback.UNKNOWN);if(mediaCard!=null){mediaCard.track(value.title);mediaCard.setTimes(value.positionMs,value.durationMs);}if(mediaCard!=null)mediaCard.render(value.title,value.artist,value.playback==splitmedia.MediaSnapshot.Playback.PLAYING ? kr.blackr.split.media.MediaCard.Playback.PLAYING : value.playback==splitmedia.MediaSnapshot.Playback.PAUSED ? kr.blackr.split.media.MediaCard.Playback.PAUSED : kr.blackr.split.media.MediaCard.Playback.UNKNOWN);refreshMediaActions();}
            public void onSourceMode(int mode,boolean avOff){railMediaState.source(mode,avOff);if(mediaCard!=null)mediaCard.setSourceMode(mode,avOff);refreshMediaActions();}
            public void onUnavailable(){railMediaState.unavailable();if(mediaCard!=null)mediaCard.clear();refreshMediaActions();}
        });
        if (workerThread == null) {
            workerThread = new HandlerThread("custom-split-config"); workerThread.start();
            HandlerThread commands=new HandlerThread("custom-split-climate");commands.start();
            climateWorker=new Handler(commands.getLooper());
            climatePresses=new ClimatePresses(ui,climateWorker,new ClimatePresses.Bridge(){public Bundle call(String method,Bundle extras){return ConfigGate.call(context,method,extras);}},
                    new ClimatePresses.Screen(){public void show(int[] state){
                        if(rail!=null)rail.render(state);
                        if(leftRail!=null)leftRail.render(state);
                        if(climateCard!=null)climateCard.render(state);
                        if(climatePopupCard!=null)climatePopupCard.render(state);
                    }});
            worker = new Handler(workerThread.getLooper());
            prepareBluetoothNotice();worker.post(poll);
            climateHostObserver=new android.database.ContentObserver(worker){@Override public void onChange(boolean selfChange){worker.removeCallbacks(poll);worker.post(poll);}};
            try{context.getContentResolver().registerContentObserver(Uri.withAppendedPath(CONFIG,"climate-host"),false,climateHostObserver);}
            catch(RuntimeException ignored){} // The existing polling path remains available.
        }
        if(bluetoothNoticeHost==null && worker!=null)prepareBluetoothNotice();
        ui.removeCallbacks(scan); ui.post(scan);
    }
    @Override public void onEnabled(ModContext m, boolean enabled) {
        if(!enabled && airBlockNotice!=null)airBlockNotice.clear();
        if(!enabled && bluetoothNoticeHost!=null && ui!=null)ui.post(()->bluetoothNoticeHost.clear());
        if(!enabled && stockNoticeHost!=null && ui!=null)ui.post(()->stockNoticeHost.clear());
        if(!enabled && mediaOffNoticeHook!=null)mediaOffNoticeHook.stop();
        if(phoneUiProbe!=null){if(enabled)phoneUiProbe.start();else phoneUiProbe.stop();}
        if(!enabled && phoneFeed!=null){phoneFeed.stop();phoneFeedReady=false;phoneStateObserved=false;phoneHostWilling=false;phoneState=kr.blackr.split.core.PhoneState.fromStock(0,null,null,-1);}
        else if(enabled && phoneFeed!=null && context!=null)phoneFeedReady=phoneFeed.start(context.getClassLoader());
        if (!enabled && ui != null) ui.post(new Runnable() { public void run() { VoiceSplitGate.release();callPanel.forget();airNotice.clear(); if(incomingBanner!=null)incomingBanner.clear(); callBannerActive=false; if(projectionOverlay!=null)projectionOverlay.destroy(); closeRailEdge();removeAllLeaving();dropLeft();cameraAside.back();lookAside(); detach();belowClock=false;cover.setMap(false);standHandle();veil.set(null,false);panelTouch.look(null);tellNavigation(); syncMediaController(); }});
    }
    private void prepareBluetoothNotice(){
        if(bluetoothNoticeHost!=null || context==null || ui==null || worker==null)return;
        try {
            int uid=context.getPackageManager().getApplicationInfo("com.android.btsettings",0).uid;
            int airUid;
            try{airUid=context.getPackageManager().getApplicationInfo("com.hkmc.telematics.service.apps.climate",0).uid;}
            catch(android.content.pm.PackageManager.NameNotFoundException missing){airUid=-1;}
            if(bluetoothNoticeReplyWorker==null){
                bluetoothNoticeReplyThread=new HandlerThread("custom-split-bt-reply");
                bluetoothNoticeReplyThread.start();
                bluetoothNoticeReplyWorker=new Handler(bluetoothNoticeReplyThread.getLooper());
            }
            BluetoothConnectionNotice view=new BluetoothConnectionNotice(context,ui,new BluetoothNoticeWindow(context));
            bluetoothNoticeHost=new BluetoothNoticeHost(uid,airUid,ui,bluetoothNoticeReplyWorker,()->bluetoothNoticeEvidence(),view);
            bluetoothNoticeReceiver=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(bluetoothNoticeHost);
            android.os.ResultReceiver airEndpoint=bluetoothNoticeHost.airEndpoint();
            smartVentNoticeReceiver=airEndpoint==null?null:dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(airEndpoint);
        }catch(Exception | LinkageError ignored){bluetoothNoticeHost=null;bluetoothNoticeReceiver=null;smartVentNoticeReceiver=null;}
        prepareStockNotice();
    }
    /** Relayed stock notices: CarPlay connection, smart ventilation, driver position memory. */
    private void prepareStockNotice(){
        if(stockNoticeHost!=null || context==null || ui==null || bluetoothNoticeReplyWorker==null)return;
        try{
            java.util.EnumMap<StockNoticeKind,Integer> uids=new java.util.EnumMap<StockNoticeKind,Integer>(StockNoticeKind.class);
            for(StockNoticeKind kind:StockNoticeKind.values()){
                try{uids.put(kind,context.getPackageManager().getApplicationInfo(kind.packageName,0).uid);}
                catch(android.content.pm.PackageManager.NameNotFoundException missing){}
            }
            BluetoothConnectionNotice view=new BluetoothConnectionNotice(context,ui,new BluetoothNoticeWindow(context));
            final Context launcher=context;
            stockNoticeHost=new StockNoticeHost(uids,ui,bluetoothNoticeReplyWorker,()->stockNoticeEvidence(),view,
                    ()->StockNoticeRelay.openCarPlay(launcher));
            try{stockNoticeHost.setStore(context,context.getSharedPreferences("custom_split_notice",Context.MODE_PRIVATE));}catch(RuntimeException ignored){}
            stockNoticeReceiver=dev.neev.ccnc_media.AppSlotSheet.remoteReceiver(stockNoticeHost);
        }catch(Exception | LinkageError ignored){stockNoticeHost=null;stockNoticeReceiver=null;}
    }
    /**
     * Gate for relayed stock notices. Unlike the Bluetooth path it does not
     * wait for the theme's reverse/air-safety broadcasts, which the installed
     * theme does not send; the camera window, calls and panel geometry must
     * still be confirmed, otherwise the stock notice is kept.
     */
    private String lastRefusal;
    private BluetoothNoticeHost.State stockNoticeEvidence(){
        try{
            long now=SystemClock.elapsedRealtime();
            boolean phoneIdle=!phoneStateObserved || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.IDLE;
            boolean permitted=active && mod!=null && mod.enabled() && lastConfig>0 && now>=lastConfig && now-lastConfig<=1500
                    && themeStatusKnown && phoneFeedReady && phoneIdle && callGuard!=null && !callGuard.stockRequired()
                    && cameraHidden(now);
            MediaOffNoticeHook.Snapshot snapshot=mediaOffEvidence();
            if(snapshot==null)return null;

            // the split is open or its config is fresh. Only the reverse camera keeps the stock notice.
            boolean strict=permitted && snapshot.panelHeight>0 && snapshot.railWidth>=0;
            boolean ok=strict || (mod!=null && mod.enabled() && cameraHidden(now));
            if(ok && !strict){
                int height=snapshot.panelHeight==635||snapshot.panelHeight==720?snapshot.panelHeight:635;
                int rail=snapshot.railWidth==76?76:0;
                return new BluetoothNoticeHost.State(true,new BluetoothConnectionNotice.Layout(rail,height,snapshot.rounded,snapshot.light));
            }

            if(!ok){String why="active="+active+" mod="+(mod!=null&&mod.enabled())+" config="+(lastConfig>0?now-lastConfig:-1)
                    +" theme="+themeStatusKnown+" phoneFeed="+phoneFeedReady+" phoneIdle="+phoneIdle+" callGuard="+(callGuard!=null&&!callGuard.stockRequired())
                    +" cameraHidden="+cameraHidden(now)+" height="+snapshot.panelHeight+" rail="+snapshot.railWidth;
                String key=why.replaceAll("config=\\d+","config="+(now-lastConfig>1500?"stale":"fresh"));
                if(!key.equals(lastRefusal)){lastRefusal=key;android.util.Log.i("CustomSplitNotice","stock evidence refused: "+why);}}else lastRefusal=null;
            return new BluetoothNoticeHost.State(ok,
                    new BluetoothConnectionNotice.Layout(snapshot.railWidth,snapshot.panelHeight,snapshot.rounded,snapshot.light),
                    mod!=null && mod.enabled() && cameraVisibility.unknown(now));
        }catch(RuntimeException | LinkageError ignored){return null;}
    }
    private BluetoothNoticeHost.State bluetoothNoticeEvidence(){
        MediaOffNoticeHook.Snapshot snapshot=mediaOffEvidence();
        if(snapshot==null)return null;
        return new BluetoothNoticeHost.State(snapshot.enabled && snapshot.priorityVerified,
                new BluetoothConnectionNotice.Layout(snapshot.railWidth,snapshot.panelHeight,snapshot.rounded,snapshot.light));
    }
    /** UI-thread evidence only; any unavailable input keeps the original OSD. */
    private MediaOffNoticeHook.Snapshot mediaOffEvidence(){
        try {
            long now=SystemClock.elapsedRealtime();
            boolean permitted=MediaOffEvidencePolicy.permitted(active,mod!=null&&mod.enabled(),
                    lastConfig>0&&now>=lastConfig&&now-lastConfig<=1500,themeStatusKnown,
                    phoneFeedReady,phoneStateObserved,phoneState.kind==kr.blackr.split.core.PhoneState.Kind.IDLE,
                    callGuard!=null&&!callGuard.stockRequired(),airSafetyKnown&&now>=airSafetyAt&&now-airSafetyAt<=1000,
                    !airSafetyReverse && reverseEvidence.confirmedForward(now),!airSafetyFullscreen,Boolean.TRUE.equals(navigationForeground),
                    !warmerShowing,climateRequest==0,cameraHidden(now));
            int state=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            int height=-1;
            // The theme's media bar stays only over navigation; elsewhere the card runs to the bottom.
            if(state==0)height=AirCleaningNotice.closedPanelHeight(themeStatusKnown,themeEnabled,barStays() && Boolean.TRUE.equals(navigationForeground));
            else if(state==1){
                View root=window("com.mobis.splitscreen.right",2045);
                if(root!=null && root.isShown() && root.getWidth()==644 && (root.getHeight()==635 || root.getHeight()==720)
                        && root.getLayoutParams() instanceof WindowManager.LayoutParams){
                    WindowManager.LayoutParams p=(WindowManager.LayoutParams)root.getLayoutParams();
                    if(p.type==2045 && p.x==1276 && p.y==0 && p.width==644)height=root.getHeight();
                }
            }
            View currentRail=window("CustomSplitClimateRail",0);
            int rightInset=currentRail==null || !currentRail.isShown()?0:
                    currentRail.isAttachedToWindow()&&currentRail.getWidth()==76?76:-1;
            View osd=window("SS_OSD_Window",2046);
            if(height<0 || rightInset<0)permitted=false;
            return new MediaOffNoticeHook.Snapshot(active,permitted,osd,rightInset,height,roundedPanel,lightTheme,panelColor);
        }catch(Exception | LinkageError ignored){return null;}
    }
    /** UI thread. False keeps the old full-panel incoming card. */
    private boolean showIncomingBanner(){
        try{
            MediaOffNoticeHook.Snapshot snapshot=mediaOffEvidence();
            boolean placed=snapshot!=null && snapshot.panelHeight>0 && snapshot.railWidth>=0;
            if(!placed && (incomingBanner==null || !incomingBanner.showing()))return false;
            Runnable answer=phoneAction(1),reject=phoneAction(2);
            if(answer==null || reject==null)return false;
            if(incomingBanner==null)incomingBanner=new IncomingCallBanner(context,ui,new BluetoothNoticeWindow(context));
            String caller=kr.blackr.split.core.CallerText.ringing(displayedCaller,phonePrivacy,phoneState);
            CcncCall.More more=new CcncCall.More();more.number=kr.blackr.split.core.CallerText.number(caller,phonePrivacy,phoneState);
            more.hold=phoneAction(3);more.privacy=phonePrivacy<0?null:phoneAction(4);more.hidden=phonePrivacy==1;incomingBanner.more(more);
            // The first signs of a call take the open panel's climate bar away for a moment. It comes back, so its place stays free.
            int rail=placed && (naviLook?railEnabled && stripWanted() && belowClock:panelRailState.showPanelRail(railEnabled))?76:placed?snapshot.railWidth:0;
            return incomingBanner.show(placed?new BluetoothConnectionNotice.Layout(rail,snapshot.panelHeight,snapshot.rounded,snapshot.light):null,
                    phoneSession,caller,answer,reject);
        }catch(RuntimeException | LinkageError failure){
            if(incomingBanner!=null)incomingBanner.clear();
            return false;
        }
    }
    /** The call is over, answered, or the split has stopped listening: the card and its buttons go. */
    private void endCallBanner(){callBannerActive=false;if(incomingBanner!=null)incomingBanner.leave();}
    /** Whether a card of ours shows the ringing call now: only then the phone's process keeps the stock window hidden. */
    private void phoneCardUp(boolean up){if(phonePanelReady!=up){phonePanelReady=up;postPhoneHeartbeat();}}
    /** The split is closed and a call needs it. */
    private void openForCall(){
        long now=SystemClock.elapsedRealtime();phoneOpenAttempt=now;
        int notes=splitNotes();
        boolean[] dispatched={false};stockClose(dispatched);
        if(dispatched[0])callPanel.openingForCall(now,notes);
    }
    /** Where the stock notes, for each driver, whether the split is wanted. A press on the handle changes it; the camera or the home screen does not. */
    private static final String[] SPLIT_NOTES={"split_screen_on","split_screen_on_dr1","split_screen_on_dr2"};
    private int splitNotes(){
        int notes=0;
        for(int i=0;i<SPLIT_NOTES.length;i++)if(Settings.System.getInt(context.getContentResolver(),SPLIT_NOTES[i],0)==1)notes|=1<<i;
        return notes;
    }
    /** Closes the panel that only a call had opened. True while it is on its way out: the card of the call stays on it so long. */
    private boolean closeAfterCall(int state,boolean phonePriority){
        long now=SystemClock.elapsedRealtime();
        boolean ended=callEnded(),camera=cameraShown(now) || reverseEvidence.confirmedReverse(now);
        if(!callPanel.watching())return false;
        if(camera)callPanel.camera(now);
        boolean busy=camera || warmerShowing || climateRequest!=0 || climatePanelOwnership.ownsPanel() || climatePanelOwnership.openingPending()
                || voiceAnswerAt!=0 || voiceShownAt!=0 || VoiceSplitGate.holding();
        if(callPanel.closeNow(now,state,splitNotes(),ended,ended&&!phonePriority,busy)){
            boolean[] dispatched={false};stockClose(dispatched);
            if(dispatched[0]){callPanel.pressed(now);android.util.Log.i("CustomSplitUi","split closed after the call it was opened for");}
        }
        return callPanel.leaving(now);
    }
    /** The stock state goes back first; what the split is told about the call follows up to two seconds later. */
    private boolean callEnded(){
        return phoneState.kind==kr.blackr.split.core.PhoneState.Kind.IDLE
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE && callGuard!=null && !callGuard.stockRequired();
    }
    private void renderPhone(){
        if(phoneCard==null)return;
        // On the panel that leaves with its call the card stays as it was.
        if(callPanel.owned() && callEnded() && phoneOverlay!=null && phoneOverlay.isShowing())return;
        kr.blackr.split.phone.PhoneCard.CallState viewState=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING?kr.blackr.split.phone.PhoneCard.CallState.INCOMING:phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE?kr.blackr.split.phone.PhoneCard.CallState.ACTIVE:kr.blackr.split.phone.PhoneCard.CallState.UNAVAILABLE;
        String elapsed=null;if(phoneState.elapsedMillis>=0){long seconds=phoneState.elapsedMillis/1000;elapsed=String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60);}
        Runnable reject=viewState==kr.blackr.split.phone.PhoneCard.CallState.ACTIVE?phoneEndAction():phoneAction(2);
        String caller=viewState==kr.blackr.split.phone.PhoneCard.CallState.INCOMING?kr.blackr.split.core.CallerText.ringing(displayedCaller,phonePrivacy,phoneState):phoneState.caller;
        phoneCard.render(viewState,caller,elapsed,phonePrivacy==1,phonePrivacy<0?null:phoneAction(4),phoneAction(1),reject,null,phoneAction(3));
    }
    private Runnable phoneEndAction(){final long targetCall=phoneFeed==null?0:phoneFeed.activeCallToken();if(targetCall==0||phoneEndControl==null||!phoneEndControl.canEnd())return null;return new Runnable(){public void run(){if(worker!=null)worker.post(new Runnable(){public void run(){if(phoneFeed!=null&&phoneFeed.activeCallToken()==targetCall&&phoneEndControl!=null)phoneEndControl.endActiveCall();}});}};}
    private Runnable phoneAction(final int action){final long targetSession=phoneSession;if(targetSession<=0||(phoneCapabilities&(1<<(action-1)))==0)return null;return new Runnable(){public void run(){if(worker==null)return;worker.post(new Runnable(){public void run(){try{Bundle request=new Bundle();request.putInt("action",action);request.putLong("session",targetSession);ConfigGate.call(context,"phone_bridge_command",request);}catch(RuntimeException ignored){}}});}};}
    private void postPhoneHeartbeat(){Handler target=worker;if(target==null)return;target.post(new Runnable(){public void run(){try{Bundle beat=new Bundle();beat.putBoolean("ready",phonePanelReady);beat.putBoolean("willing",phoneHostWilling);beat.putLong("session",phoneSession);ConfigGate.call(context,"phone_bridge_panel",beat);}catch(RuntimeException ignored){}}});}
    private final kr.blackr.split.core.RailPresence railPresence=new kr.blackr.split.core.RailPresence();
    private String foregroundName="not known";
    private long lookUntil,lookedAt;
    private static final String NAVIGATION="com.mnsoft.navi";
    /** The stock screen of a running call. It stays some seconds after the end, and fills the whole width behind the split. */
    private static final String CALL_SCREEN="com.android.phone.InCallScreen";
    /** It is still drawn for a moment when another screen is already named as the one in front. */
    private static final long CALL_SCREEN_LEAVES_MS=3000;
    private boolean callScreenFront;
    private long callScreenAt;
    /** The navigation's own clock stands at the right end (NaviLook): the card, the climate bar and the notices start below it. */
    private boolean belowClock;
    private long cardSeen;
    /** UI thread, at the start of each scan. */
    private void placeBelowClock(){
        boolean cardUp=parent!=null && cover.attached() && !(projectionOverlay!=null && projectionOverlay.owns(parent));
        naviLook=NaviLook.on();
        boolean next=NaviLook.below(naviLook,navigationForeground,belowClock,cardUp);
        if(next!=belowClock){belowClock=next;android.util.Log.i("CustomSplitMedia","below the navigation's clock="+next);if(rail!=null)dress(rail,false);}
        boolean map=mapStrip.shows(naviLook,navigationForeground,belowClock,SystemClock.elapsedRealtime());
        if(map!=mapNow){mapNow=map;mapTurned=SystemClock.uptimeMillis();android.util.Log.i("CustomSplitMedia","climate bar over this screen="+map+" (the navigation says "+mapStrip.says(SystemClock.elapsedRealtime())+")");}
        cover.setMap(next);
        if(pager!=null)pager.setPanelWidth(narrowWidth());if(mediaCard!=null)mediaCard.setNarrow(next);
        BluetoothConnectionNotice.lower(next?NaviLook.CLOCK:0);
        long now=SystemClock.uptimeMillis();if(cardUp || !next)cardSeen=now;   // the map that comes to the front may bring its card a moment later
        boolean whole=NaviLook.whole(next,now-cardSeen),stock=BluetoothConnectionNotice.stock();
        BluetoothConnectionNotice.aside(NaviLook.aside(whole,stock));
        if(stock && routeWatch==null)routeWatch=RouteWatch.of(context,ui);
        if(routeWatch!=null)routeWatch.want(whole && stock,now);
        CcncShape.scene(stock?cover.box():null,stock && whole && routeWatch.route());
    }
    /** Only once the notices have their ccNC look. */
    private RouteWatch routeWatch;
    private int[] railPlace(int screenHeight){return NaviLook.rail(belowClock,railCoversFooter,screenHeight,PanelHeightLease.BAR_TOP);}
    private static boolean standsAt(View window,int[] place){
        ViewGroup.LayoutParams p=window==null?null:window.getLayoutParams();
        return !(p instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)p).y==place[0] && ((WindowManager.LayoutParams)p).height==place[1];
    }
    /** What the pages in the card are told of its width: only where it is another one than everywhere else. */
    private int narrowWidth(){int[] card=NaviLook.card(false);return belowClock?card[2]-card[0]:0;}

    private String[] railWhole(boolean left){return (left||belowClock) && railSide==RailSides.BOTH?kr.blackr.split.climate.ClimateRail.overMap(railItems):null;}
    private String[] railItemsHere(){return belowClock&&railSide==RailSides.BOTH&&railRight!=null?railRight:belowClock?RailSides.items(railSide,false,kr.blackr.split.climate.ClimateRail.overMap(railItems,railSide!=RailSides.BOTH),railItems==null):railItems;}
    private void dress(kr.blackr.split.climate.ClimateRail bar,boolean left){
        bar.setCcnc(railCcnc);bar.setOrder(seatCycle);bar.setSeatOrder(seatOrder);bar.setWheelVisible(railItems!=null || showWheel);
        bar.setMap(left || belowClock);bar.setWhole(railWhole(left));bar.setItems(left?leftItems():railItemsHere());
    }

    // handle only, and the bar stands over the navigation's map screens only (MapStrip).
    private final kr.blackr.split.core.MapStrip mapStrip=new kr.blackr.split.core.MapStrip();
    private boolean naviLook,mapNow=true,topDark;
    private long mapTurned;
    private android.content.BroadcastReceiver screenReceiver;
    /** The screen has just changed below the bar: it is there or gone at once, without the way of 76. */
    private boolean atOnce(){return SystemClock.uptimeMillis()-mapTurned<600;}
    private boolean stripWanted(){return railRequested && mapNow;}
    /** In that look the bar is one window of its own also beside the open card (railHandedOver): whether it goes on standing. */
    private boolean keptStays(int state,boolean railStays){
        return railStays && railEnabled && stripWanted() && belowClock && !leftOnly()
                && (state==0 || state==1 && !(parent!=null && cover.attached() && cover.showingStock()));
    }
    /** When the split's state last turned, SystemClock.uptimeMillis(), and how long the stock handle may be under way after it. */
    private long splitTurnedAt;
    private static final long CARD_FOLD_MS=2000;
    private void endKept(boolean slide){
        View old=railHandedOver;if(old==null)return;
        if(slide && old!=railWaiting && old.isAttachedToWindow() && old instanceof kr.blackr.split.climate.ClimateRail){
            railHandedOver=null;setOut();leave((kr.blackr.split.climate.ClimateRail)old);cover.reserveRight(0,moveAt);
        }else{
            if(railWaiting==old)railWaiting=null;if(rail==old)rail=null;
            endHandOver();cover.reserveRight(0);
        }
        standHandle();tellNavigation();
    }

    private void keepRail(boolean want){
        if(!want)return;   // that it goes is seen at the start of the look (keptStays)
        if(railHandedOver!=null){if(railHandedOver!=railWaiting)cover.reserveRight(kr.blackr.split.climate.ClimateRail.WIDTH);return;}
        if(cameraAside.on())return;
        final kr.blackr.split.climate.ClimateRail next=new kr.blackr.split.climate.ClimateRail(context,climateActions());
        next.setTouched(callPanel::used);
        next.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
        next.setMediaPlayback(railMediaState.playback());
        next.setAppsAction(this::openRailApps);
        dress(next,false);next.render(climateNow());
        boolean slides=!atOnce();
        int[] place=railPlace(context.getResources().getDisplayMetrics().heightPixels);
        railHandedOver=next;rail=next;
        if(slides)awaitRail(next);
        try{addEdgeWindow(next,"CustomSplitClimateRail",kr.blackr.split.climate.ClimateRail.WIDTH,place[1],0,place[0],null);}
        catch(RuntimeException unavailable){
            railHandedOver=null;if(rail==next)rail=null;if(railWaiting==next)railWaiting=null;
            android.util.Log.w("CustomSplitMedia","climate bar beside the card unavailable: "+unavailable);return;
        }
        if(!slides)cover.reserveRight(kr.blackr.split.climate.ClimateRail.WIDTH);
        standHandle();tellNavigation();
    }

    // --- the right end of the ccNC map: the climate bar, the card beside it, the handle, and the navigation's own things
    /** When the way of 76 px begins that is made now, SystemClock.uptimeMillis(). */
    private long moveAt;
    private final RightSide rightSide=new RightSide();
    private android.content.BroadcastReceiver rightReceiver;
    /** The media home, which lies over the map without having taken its place. */
    private final MediaHomeSide mediaHome=new MediaHomeSide();
    private android.content.BroadcastReceiver mediaHomeReceiver;
    private final long rightRun=SystemClock.elapsedRealtime();
    /** Bars that slide out of the screen; their windows go when they are out, or at once. */
    private final ArrayList<View> railsLeaving=new ArrayList<View>();
    /** The bar that stood alone when the split was opened: it stays until the one beside the card is there. */
    private View railHandedOver;
    private long railHandedAt;
    private static final long HAND_OVER_MS=1500;
    private void leave(final kr.blackr.split.climate.ClimateRail bar){
        if(bar==rail)rail=null;
        railsLeaving.add(bar);
        bar.goOut(moveAt,new Runnable(){public void run(){removeLeaving(bar);}});
    }
    private void removeLeaving(View bar){
        if(railsLeaving.contains(bar) && removeEdgeView((WindowManager)context.getSystemService(Context.WINDOW_SERVICE),bar))railsLeaving.remove(bar);
    }
    private void removeAllLeaving(){
        for(View bar:new ArrayList<View>(railsLeaving))removeLeaving(bar);
        endHandOver();
    }
    private void endHandOver(){
        View old=railHandedOver;railHandedOver=null;
        if(old!=null && !removeEdgeView((WindowManager)context.getSystemService(Context.WINDOW_SERVICE),old))railsLeaving.add(old);
    }
    /** After the bar has come or gone: card, handle and navigation set out together. */
    private void setOut(){
        moveAt=SystemClock.uptimeMillis()+RightMove.LEAD;
    }
    /** A bar that is in its window already, but not drawn yet: nothing gives way to it before that, else all others move first and it jumps in behind them. */
    private View railWaiting;
    private void awaitRail(final kr.blackr.split.climate.ClimateRail bar){
        railWaiting=bar;bar.comeIn(Long.MAX_VALUE/2);
        Runnable ready=new Runnable(){public void run(){
            if(railWaiting!=bar)return;
            railWaiting=null;if(bar!=panelRail && bar!=standaloneRail && bar!=railHandedOver)return;
            setOut();bar.comeIn(moveAt);
            if(bar==panelRail || bar==railHandedOver)cover.reserveRight(kr.blackr.split.climate.ClimateRail.WIDTH,moveAt);
            standHandle();tellNavigation();
            if(bar==standaloneRail && edgeWindow!=null){
                final View line=edgeWindow;ui.postDelayed(new Runnable(){public void run(){line.setVisibility(View.VISIBLE);}},RightMove.LEAD+RightMove.MS);
            }
        }};
        bar.whenDrawn(ready);ui.postDelayed(ready,700);
    }
    /** The handle of the open split is a window of the stock app's: it is taken along step by step. */
    private final Runnable handleStep=new Runnable(){public void run(){standHandle();}};
    private void standHandle(){
        if(ui==null || context==null)return;
        ui.removeCallbacks(handleStep);
        long now=SystemClock.uptimeMillis();
        boolean strip=panelRail!=null && panelRail!=railWaiting || railHandedOver!=null && railHandedOver!=railWaiting;
        int place=belowClock && !cover.showingStock()?NaviLook.handle(strip):OpenGripShift.BESIDE_CARD,at=place+cover.off(now);
        try{
            View handle=window("SS_Button_Window",2026);ViewGroup.LayoutParams raw=handle==null?null:handle.getLayoutParams();
            boolean move=OpenGripShift.stand(raw instanceof WindowManager.LayoutParams?(WindowManager.LayoutParams)raw:null,place,at);
            if(move && handle.getParent()!=null)((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(handle,raw);
        }catch(ReflectiveOperationException | RuntimeException unavailable){return;}
        if(at!=place)ui.postDelayed(handleStep,16);
    }
    /** Left of the card the map takes the touches; the stock window is much wider than the card. */
    private final TouchPart.Changing panelTouch=new TouchPart.Changing(new TouchPart.Part(){public int[] now(){
        int[] box=cover.touch();if(box==null || panelRoot==null)return null;
        int[] window=new int[2];panelRoot.getLocationOnScreen(window);
        return new int[]{box[0]-window[0],box[1]-window[1],box[2]-window[0],box[3]-window[1]};
    }});
    /** UI thread, at every look and at once at a change. */
    private void tellNavigation(){
        if(context==null)return;
        syncLeft();
        long now=SystemClock.uptimeMillis();
        boolean open=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1;
        boolean strip=panelRail!=null && panelRail!=railWaiting || standaloneRail!=null && standaloneRail!=railWaiting || railHandedOver!=null && railHandedOver!=railWaiting;
        int[] box=cover.box();
        // The stock page fills the whole panel.
        if(open && cover.showingStock())box=new int[]{1280,0,strip?1920-NaviLook.STRIP:1920,PanelHeightLease.BAR_TOP};
        // The voice answer stands some seconds in the card's place, also with the split closed.
        boolean answer=voiceWindow!=null && voiceWindow.showing() && BluetoothConnectionNotice.stock();
        int[] free=mediaHome.look(strip,open?box:null,leftIn?RailSides.WIDTH:0);
        if(free!=null)try{context.sendBroadcast(new android.content.Intent(MediaHomeSide.SIDE).setPackage(MediaHomeSide.GATE).addFlags(android.content.Intent.FLAG_RECEIVER_REGISTERED_ONLY|android.content.Intent.FLAG_RECEIVER_FOREGROUND).putExtra("strip",free[0]).putExtra("left",free[1]).putExtra("margin",free[2]));}
        catch(RuntimeException unavailable){android.util.Log.w("CustomSplitMedia","media home not told: "+unavailable);}
        RightSide.Word word=rightSide.look(belowClock,strip,open||answer,open?box:null,moveAt,now);

        long[] left=railSide==RailSides.RIGHT && !leftTold.known()?null:leftTold.look(leftIn?RailSides.WIDTH:0,leftAt,now);
        if(word!=null)rightLast=word;
        if(word==null && left==null)return;
        if(word==null)word=RailSides.again(rightLast);
        android.content.Intent i=new android.content.Intent(RightSide.WORD).setPackage(NAVIGATION).addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND);
        i.putExtra("strip",word.strip).putExtra("card",word.card).putExtra("box",word.box).putExtra("at",word.at).putExtra("ms",RightMove.MS)
                .putExtra("run",rightRun).putExtra("time",SystemClock.elapsedRealtime()).putExtra("bottom",kr.blackr.split.core.MapStrip.BOTTOM);
        if(leftTold.known())i.putExtra("left",leftIn?RailSides.WIDTH:0).putExtra("leftAt",left!=null?left[1]:0L);
        try{context.sendBroadcast(i);}catch(RuntimeException unavailable){android.util.Log.w("CustomSplitMedia","navigation not told: "+unavailable);}
        if(left==null)return;
        android.content.Intent all=new android.content.Intent(RailSides.WORD).addFlags(android.content.Intent.FLAG_RECEIVER_FOREGROUND);
        all.putExtra("left",(int)left[0]).putExtra("at",left[1]).putExtra("ms",RightMove.MS).putExtra("run",rightRun).putExtra("time",SystemClock.elapsedRealtime()).putExtra("bottom",kr.blackr.split.core.MapStrip.BOTTOM);
        try{context.sendBroadcast(all);}catch(RuntimeException unavailable){android.util.Log.w("CustomSplitMedia","left end not told: "+unavailable);}
    }
    // --- a climate bar at the left end of the ccNC map (RailSides): the only one, or the driver's half of two
    private int railSide;
    private boolean railStaysNow=true;
    private kr.blackr.split.climate.ClimateRail leftRail;
    private boolean leftDrawn,leftIn;
    private long leftAt,leftSeen;
    private final RailSides.Told leftTold=new RailSides.Told();
    private RightSide.Word rightLast;
    private final ArrayList<View> leftLeaving=new ArrayList<View>();

    private boolean leftOnly(){return belowClock && railSide==RailSides.LEFT;}
    private String[] leftItems(){return railSide==RailSides.BOTH&&railLeft!=null?railLeft:RailSides.items(railSide,true,kr.blackr.split.climate.ClimateRail.overMap(railItems,railSide!=RailSides.BOTH));}
    private void dropLeft(){
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        for(View bar:new ArrayList<View>(leftLeaving))if(removeEdgeView(wm,bar))leftLeaving.remove(bar);
        if(leftRail!=null && removeEdgeView(wm,leftRail))leftRail=null;
        if(leftGrip!=null && removeEdgeView(wm,leftGrip))leftGrip=null;
        leftIn=false;leftDrawn=false;leftAt=0;RailSides.stands(0,0);
    }
    /**
     * UI thread, before each word to the navigation. Two bars: the left one is there, comes and goes with the right one. One bar
     * at the left: it follows what the handles at the right end say (they stay where they are, and open and close this bar).
     */
    private void syncLeft(){
        if(railSide==RailSides.RIGHT && leftRail==null)return;
        final WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        long now=SystemClock.uptimeMillis();
        boolean possible=belowClock && mapNow && railSide!=RailSides.RIGHT && railEnabled && active && !cameraAside.on();
        int split=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
        boolean stockPage=split==1 && parent!=null && cover.attached() && cover.showingStock();
        boolean needed=false,in=false;
        if(possible && railSide==RailSides.BOTH){
            needed=panelRail!=null || standaloneRail!=null || railHandedOver!=null;
            in=panelRail!=null && panelRail!=railWaiting || standaloneRail!=null && standaloneRail!=railWaiting || railHandedOver!=null && railHandedOver!=railWaiting;
        }else if(possible){

            needed=in=railStaysNow && railRequested && !stockPage;
        }
        if(leftRail!=null && (!needed || leftIn && !in)){
            final kr.blackr.split.climate.ClimateRail old=leftRail;leftRail=null;
            if(leftIn && possible && !atOnce() && old.isAttachedToWindow()){
                leftAt=moveAt>now?moveAt:now+RightMove.LEAD;leftLeaving.add(old);
                old.goOut(leftAt,new Runnable(){public void run(){if(removeEdgeView(wm,old))leftLeaving.remove(old);}});
            }else{removeEdgeView(wm,old);leftAt=0;}
            leftIn=false;leftDrawn=false;
        }
        if(needed && leftRail==null){
            final kr.blackr.split.climate.ClimateRail next=new kr.blackr.split.climate.ClimateRail(context,climateActions());
            next.setLeftEdge(true);next.setTouched(callPanel::used);next.setAppsAction(new Runnable(){public void run(){openRailApps(next);}});
            next.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
            next.setMediaPlayback(railMediaState.playback());
            dress(next,true);
            next.render(climateNow());
            next.comeIn(Long.MAX_VALUE/2);
            Runnable ready=new Runnable(){public void run(){if(leftRail!=next || leftDrawn)return;leftDrawn=true;tellNavigation();}};
            next.whenDrawn(ready);ui.postDelayed(ready,700);
            int[] place=railPlace(context.getResources().getDisplayMetrics().heightPixels);
            WindowManager.LayoutParams p=new WindowManager.LayoutParams(RailSides.WIDTH,place[1],2026,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
            p.gravity=Gravity.TOP|Gravity.LEFT;p.x=0;p.y=place[0];p.setTitle("CustomSplitClimateRailLeft");
            try{wm.addView(next,p);leftRail=next;leftDrawn=false;leftIn=false;}
            catch(RuntimeException unavailable){android.util.Log.w("CustomSplitMedia","left climate bar unavailable: "+unavailable);}
        }
        if(leftRail!=null && leftDrawn && in && !leftIn){leftIn=true;leftAt=atOnce()?0:moveAt>now?moveAt:now+RightMove.LEAD;leftRail.comeIn(leftAt);}
        RailSides.stands(leftIn?RailSides.WIDTH:0,leftAt);
        boolean moving=!RightMove.over(leftAt,now);
        syncLeftGrip(possible && railStaysNow && !stockPage && !moving,leftIn);
        if(moving)ui.postDelayed(gripLater,RightMove.LEAD+RightMove.MS);
    }

    private View leftGrip;
    private boolean leftGripOut;
    private static final int LEFT_GRIP=16;   // the navigation's own column begins 17 from the edge, and from the bar
    private void syncLeftGrip(boolean want,boolean out){
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(leftGrip!=null && (!want || leftGripOut!=out)){if(!removeEdgeView(wm,leftGrip))return;leftGrip=null;}
        if(!want || leftGrip!=null)return;
        View next=makeEdgeGrip(out,false,true,()->{
            climateRailRestore.cancel();climateRailToken=-1;callPanel.used();
            railRequested=!railRequested;
            ui.removeCallbacks(scan);ui.post(scan);
        });
        int[] place=NaviLook.grip(true,context.getResources().getDisplayMetrics().heightPixels,STOCK_HANDLE_TOP);
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(LEFT_GRIP,place[1],2026,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.LEFT;p.x=out?RailSides.WIDTH:0;p.y=place[0];p.setTitle("CustomSplitClimateLeftGrip");
        try{wm.addView(next,p);leftGrip=next;leftGripOut=out;}
        catch(RuntimeException unavailable){android.util.Log.w("CustomSplitMedia","left climate handle unavailable: "+unavailable);}
    }
    /** Whether the right end has the bar's own handle now, with the split closed. */
    private boolean stripGripHere(){return !naviLook || mapNow && !leftOnly();}
    // --- the camera
    private long cameraSeenAt;





    private static final String[] CAMERA_WORDS={"com.hkmc.intent.action.REVERSE_ON","com.hkmc.intent.action.CAMERA_APP_START"};
    private static final long CAMERA_SAID_MS=3000;
    private long cameraSaid;
    private android.content.BroadcastReceiver cameraWordReceiver;
    private boolean cameraComing(long now){return cameraSaid!=0 && now>=cameraSaid && now-cameraSaid<CAMERA_SAID_MS;}
    private boolean cameraShown(long now){return cameraVisibility.confirmedVisible(now) || cameraComing(now);}
    private boolean cameraHidden(long now){return cameraVisibility.confirmedHidden(now) && !cameraComing(now);}
    private void listenForCamera(){
        if(cameraWordReceiver!=null || context==null)return;
        cameraWordReceiver=new android.content.BroadcastReceiver(){@Override public void onReceive(Context c,android.content.Intent i){
            if(i==null || mod==null || !mod.enabled())return;
            cameraSaid=SystemClock.elapsedRealtime();
            try{makeWayForCamera();tellNavigation();}catch(RuntimeException | LinkageError ignored){}
            if(airBlockNotice!=null)airBlockNotice.validate();
            if(bluetoothNoticeHost!=null)bluetoothNoticeHost.validate();if(stockNoticeHost!=null)stockNoticeHost.validate();
            ui.removeCallbacks(scan);ui.post(scan);
        }};
        android.content.IntentFilter words=new android.content.IntentFilter();for(String a:CAMERA_WORDS)words.addAction(a);
        try{context.registerReceiver(cameraWordReceiver,words,null,ui);}catch(RuntimeException failure){cameraWordReceiver=null;}
    }
    private final SeeThrough cameraAside=new SeeThrough((v,p)->((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(v,p));
    /** UI thread, at the camera's word and at every look: the camera's window lies below the split and the climate bar. */
    private void makeWayForCamera(){
        boolean shown=cameraShown(SystemClock.elapsedRealtime());
        long now=SystemClock.elapsedRealtime();
        if(shown)cameraSeenAt=now;
        // Its word comes again and again; when the unit is busy one can be late, and the card must not flash up over the picture.
        else if(cameraAside.on() && cameraVisibility.unknown(now) && now-cameraSeenAt<3000)return;
        if(!shown){if(cameraAside.on()){cameraAside.back();android.util.Log.i("CustomSplitMedia","card and climate bar back after the camera");}return;}
        if(!cameraAside.on())android.util.Log.i("CustomSplitMedia","card and climate bar aside for the camera");
        removeAllLeaving();
        ArrayList<View> all=new ArrayList<View>(railGuards);
        if(parent!=null && cover.attached() && panelRoot!=null)all.add(panelRoot);
        for(View v:new View[]{panelRail,panelRailGrip,standaloneRail,edgeWindow,widgetGripWindow,railHandedOver,leftGrip})if(v!=null)all.add(v);
        cameraAside.hide(all);
    }
    /** UI thread. The bar comes with the map, not up to a quarter second after the answer. */
    private void foregroundSeen(android.content.ComponentName top,Boolean front,long at){
        boolean before=Boolean.TRUE.equals(navigationForeground);
        navigationForeground=railPresence.navigation(top!=null,mediaHome.front(top==null?null:top.getPackageName(),front,navigationForeground),at);
        if(top!=null)foregroundName=top.getPackageName();
        if(!before && Boolean.TRUE.equals(navigationForeground)){ui.removeCallbacks(scan);ui.post(scan);}
    }




    private void lookForNavigation(){
        final long now=SystemClock.elapsedRealtime();
        if(climateWorker==null || now-lookedAt<300)return;
        lookedAt=now;
        climateWorker.post(new Runnable(){public void run(){
            final long at=SystemClock.elapsedRealtime();final android.content.ComponentName top=readForegroundActivity();
            if(top==null || !NAVIGATION.equals(top.getPackageName()))return;
            ui.post(new Runnable(){public void run(){if(!Boolean.TRUE.equals(navigationForeground)){warmerShowing=false;foregroundSeen(top,Boolean.TRUE,at);}}});
        }});
    }
    /** Read on a worker, not on the system UI thread. */
    private android.content.ComponentName readForegroundActivity(){
        try{android.app.ActivityManager manager=(android.app.ActivityManager)context.getSystemService(Context.ACTIVITY_SERVICE);java.util.List<android.app.ActivityManager.RunningTaskInfo> tasks=manager==null?null:manager.getRunningTasks(1);if(tasks==null||tasks.isEmpty()||tasks.get(0).topActivity==null)return null;
            return tasks.get(0).topActivity;
        }catch(RuntimeException e){return null;}
    }
    private Boolean readNewBoot(){
        if(bootStateReady)return null;
        try{java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.FileReader("/proc/sys/kernel/random/boot_id"));String id;try{id=reader.readLine();}finally{reader.close();}
            if(id==null||!id.matches("[0-9a-fA-F-]{36}"))return null;android.content.SharedPreferences prefs=context.getSharedPreferences("custom-split-lifecycle",Context.MODE_PRIVATE);String previous=prefs.getString("boot_id","");
            boolean newBoot=!id.equals(previous)&&(!previous.isEmpty()||SystemClock.elapsedRealtime()<120000);if(!prefs.edit().putString("boot_id",id).commit())return null;return Boolean.valueOf(newBoot);
        }catch(Exception e){return null;}
    }
    private void attach(FrameLayout target) {
        FrameLayout surface = new FrameLayout(context);
        LinearLayout layout = new LinearLayout(context); layout.setOrientation(LinearLayout.VERTICAL);
        surface.addView(layout,new FrameLayout.LayoutParams(-1,-1));
        layout.setBackgroundColor(panelColor);
        title = new TextView(context);title.setTypeface(kr.blackr.split.core.Fonts.regular(null)); title.setTextColor(lightTheme ? 0xfff5f6f4 : -1); title.setTextSize(22); title.setGravity(Gravity.CENTER); title.setVisibility(View.GONE);

        status = new TextView(context);status.setTypeface(kr.blackr.split.core.Fonts.regular(null)); status.setTextColor(0xffffca80); status.setTextSize(16); status.setGravity(Gravity.CENTER);
        status.setVisibility(View.GONE); layout.addView(status, new LinearLayout.LayoutParams(-1, 40));
        FrameLayout body = new FrameLayout(context);
        indicator = new LinearLayout(context); indicator.setAlpha(0f); indicatorPage=-1; indicator.setOrientation(LinearLayout.VERTICAL); indicator.setGravity(Gravity.CENTER);
        PageSwipeFrame gesture = new PageSwipeFrame(context); FrameLayout host = new FrameLayout(context);
        gesture.addView(host, new FrameLayout.LayoutParams(-1, -1));body.addView(gesture,new FrameLayout.LayoutParams(-1,-1));
        FrameLayout.LayoutParams dots=new FrameLayout.LayoutParams(8,-2,Gravity.LEFT|Gravity.CENTER_VERTICAL);
        dots.leftMargin=4;body.addView(indicator,dots);
        layout.addView(body, new LinearLayout.LayoutParams(-1, 0, 1));
        surface.addView(title,new FrameLayout.LayoutParams(-1,48,Gravity.TOP));
        if(mediaPage){
            mediaCard=new kr.blackr.split.media.MediaCard(context,lightTheme,panelColor);
            mediaCard.setNarrow(belowClock);
            mediaCard.bindActions(new kr.blackr.split.media.MediaCard.Actions(){
                public void openPlayer(){mediaController.openPlayer();}
                public void skip(boolean forward){mediaController.skip(forward);}
            });
            mediaCard.setToggle(new Runnable(){public void run(){mediaController.toggle();}},false);
            refreshMediaActions();
        }
        pager = new AddonPager(context, host, new AddonPager.Listener() {
            public void onPage(int current,int count,String name) {
                mediaPageVisible=mediaPage && pager!=null && "builtin:media".equals(pager.selectedKey());
                boolean cardUp=(phoneOverlay!=null&&phoneOverlay.isShowing())||(climateOverlay!=null&&climateOverlay.isShowing())||(voicePopup!=null&&voicePopup.isShowing());
                title.setText(name); title.setVisibility(name.isEmpty() ? View.GONE : View.VISIBLE);
                indicator.removeAllViews();
                for (int i=1;i<=count;i++) { View dot=new View(context);
                    android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
                    circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);

                    boolean paleBg=android.graphics.Color.red(panelColor)*299+android.graphics.Color.green(panelColor)*587+android.graphics.Color.blue(panelColor)*114>145000;
                    // 1.3.0 on the car: the sky blue still read as green on the slate panel; a plain blue now.
                    circle.setColor(i==current?(UiColors.widgetPleos()?0xff35a8ed:paleBg?0xff1f6fd6:0xff4aa3ff):(paleBg?0xff93a4a6:0xff657680));
                    dot.setBackground(circle);
                    LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(6,6);size.setMargins(0,7,0,7);
                    indicator.addView(dot,size); }

                if(barePage()){indicator.animate().cancel();indicator.setAlpha(0f);}
                else if(indicatorPage>=0 && current!=indicatorPage)flashIndicator();
                indicatorPage=current;
            }
            public void onStatus(String value) { status.setText(value); status.setVisibility(value.isEmpty() ? View.GONE : View.VISIBLE); }
        });
        // Text colours follow how bright the palette background is, not only the mode.
        boolean phoneLight=(0.299*android.graphics.Color.red(panelColor)+0.587*android.graphics.Color.green(panelColor)+0.114*android.graphics.Color.blue(panelColor))>150;
        phonePanel=new kr.blackr.split.phone.PhoneReplyPanel(context,phoneLight);phoneCard=phonePanel.phone();renderPhone();

        try{phoneCard.setBackgroundColor(panelColor);}catch(RuntimeException ignored){}
        phoneOverlay=new kr.blackr.split.phone.PhonePanelOverlay(host,phonePanel,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        climatePopupCard=createClimateCard();
        climateOverlay=new kr.blackr.split.phone.PhonePanelOverlay(host,climatePopupCard,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        voiceCard=new kr.blackr.split.voice.VoiceAnswerCard(context,panelColor);voiceCard.render(voiceAnswer);
        voiceCard.setOnClickListener(new View.OnClickListener(){public void onClick(View v){closeVoicePopup(true);}});
        voicePopup=new kr.blackr.split.phone.PhonePanelOverlay(host,voiceCard,new kr.blackr.split.phone.PhonePanelOverlay.PageLifecycle(){public void setVisible(boolean visible){if(pager!=null)pager.setVisible(visible);}});
        if(mediaPage){mediaCard.setTag("media");pager.setExtraPage(mediaCard,"");}
        if(climatePage){
            climateCard=createClimateCard();
            climateCard.setTag("climate");
            pager.addExtraPage(climateCard,"");
        }
        pageHost=host;
        if(mapPage){mapPageCard=mapCard();mapPageCard.setTag("map");pager.addExtraPage(mapPageCard,"");}
        if(naviPage){naviPageCard=naviCard();naviPageCard.setTag("navi");pager.addExtraPage(naviPageCard,"");}
        pager.setLightTheme(lightTheme);
        pager.setPanelColor(panelColor);
        pager.setPanelWidth(narrowWidth());
        pager.setStyle(BluetoothConnectionNotice.WIDGET_CORNER==24?kr.blackr.split.sdk.WidgetProtocol.STYLE_PLEOS:kr.blackr.split.sdk.WidgetProtocol.STYLE_CCNC);
        gesture.setOnPage(new PageSwipeFrame.OnPage() { public boolean onMove(int delta) { if(pager==null || climateRequest!=0 || (climateOverlay!=null&&climateOverlay.isShowing()) || (voicePopup!=null&&voicePopup.isShowing()) || !pager.move(delta))return false;
            callPanel.used();picture.owner();
            String selected=pager.selectedKey();
            if(selected!=null)context.getSharedPreferences("custom_split_pages",0).edit().putString("last_page",selected).apply();
            return true; }});
        if (!cover.attach(target, surface, new StockPanelCover.Listener() { public void close() { cancelClimateRestore();if(projectionOverlay!=null&&projectionOverlay.owns(parent))projectionOverlay.close();else stockClose(); }})) { pager.close(); pager = null; return; }
        parent = target; updatePages();
        android.content.SharedPreferences pages=context.getSharedPreferences("custom_split_pages",0);
        String previousPage=pages.getString("last_page",null);pager.restoreSelection(previousPage);
        pager.setVisible(true);
    }

    private final kr.blackr.split.core.MapCardRule.Moved movedMap=new kr.blackr.split.core.MapCardRule.Moved();
    private boolean mapPage;
    private MapCard mapPageCard,mapAsideCard;
    private FrameLayout pageHost;
    private int mapAsideWant;
    /** The widget was closed when the map was moved: we opened it for the small map and fold it again after. */
    private boolean mapOpenedWidget,mapOpenTried;
    private long mapOpenedAt;
    // --- the page "내비 안내" (NaviCard, NaviCardRule)
    private boolean naviPage;
    private NaviCard naviPageCard;
    private NaviCard naviCard(){
        NaviCard card=new NaviCard(context,panelColor);
        card.opens(new Runnable(){public void run(){
            try{context.startActivity(new android.content.Intent().setClassName(NAVIGATION,"com.mnsoft.navi.NaviApp").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));}
            catch(RuntimeException unavailable){android.util.Log.w(NaviCard.TAG,"navigation not opened: "+unavailable);}
        }});
        return card;
    }
    private MapCard mapCard(){
        MapCard card=new MapCard(context,lightTheme,panelColor);
        card.opens(new Runnable(){public void run(){
            try{context.startActivity(new android.content.Intent().setClassName(NAVIGATION,"com.mnsoft.navi.NaviApp").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));}
            catch(RuntimeException unavailable){android.util.Log.w(MapCard.TAG,"navigation not opened: "+unavailable);}
        }});
        return card;
    }
    private void dropMapAside(){
        MapCard card=mapAsideCard;mapAsideCard=null;
        if(card==null)return;
        try{if(card.getParent() instanceof ViewGroup)((ViewGroup)card.getParent()).removeView(card);}
        catch(RuntimeException gone){android.util.Log.w(MapCard.TAG,"card of the moved map: "+gone);}
    }
    /** UI thread, at every look: the small map stands in the widget's place while the big one is moved away from the car. */
    private void mapAside(){
        if(context==null)return;
        long now=SystemClock.uptimeMillis();
        int split=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
        boolean call=phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE;
        boolean covered=(phoneOverlay!=null&&phoneOverlay.isShowing())||(climateOverlay!=null&&climateOverlay.isShowing())||(voicePopup!=null&&voicePopup.isShowing())
                ||(voiceWindow!=null&&voiceWindow.showing())||(projectionOverlay!=null&&parent!=null&&projectionOverlay.owns(parent));
        boolean busy=call || covered || cameraAside.on() || !voiceCovered.isEmpty() || warmerShowing || pictureRoom.empty() || climateRequest!=0;
        boolean ourCard=parent!=null && pager!=null && pageHost!=null && cover.attached() && !cover.showingStock();
        boolean onPage=ourCard && "builtin:map".equals(pager.selectedKey());
        boolean look=naviLook && mod!=null && mod.enabled() && active,front=belowClock && Boolean.TRUE.equals(navigationForeground);
        boolean moved=movedMap.now(SystemClock.elapsedRealtime());
        int want=split!=0 && split!=1?mapAsideWant:kr.blackr.split.core.MapCardRule.aside(look,front,moved,busy,split==1,ourCard,onPage);
        boolean over=want==kr.blackr.split.core.MapCardRule.OVER_PAGE;
        if(want!=mapAsideWant){mapAsideWant=want;android.util.Log.i(MapCard.TAG,"moved map: "+(want==kr.blackr.split.core.MapCardRule.WINDOW?"the widget is opened for it":over?"over the open page":want==kr.blackr.split.core.MapCardRule.PAGE?"the page is there":"none"));}
        // The engine writes the name into its small map only while the big one is moved.
        if(mapPageCard!=null){mapPageCard.moved(moved);mapPageCard.front(front);}
        if(naviPageCard!=null)naviPageCard.front(front);
        // Over the page, not in it: a widget of another program empties its own room at each new picture.
        ViewGroup room=pageHost!=null && pageHost.getParent() instanceof ViewGroup?(ViewGroup)pageHost.getParent():null;
        if(over && room==null)over=false;
        if(mapAsideCard!=null && (!over || mapAsideCard.getParent()!=room))dropMapAside();
        if(over && mapAsideCard==null){
            mapAsideCard=mapCard();mapAsideCard.moved(true);mapAsideCard.front(true);
            try{room.addView(mapAsideCard,new ViewGroup.LayoutParams(-1,-1));}catch(RuntimeException failure){mapAsideCard=null;}
        }

        // opened by its own handle, once for each time the map is moved, and folded again when the map is back at the car.

        if(kr.blackr.split.core.MapCardRule.opens(want,mapOpenTried,now-mapOpenedAt)){
            mapOpenTried=true;boolean[] dispatched={false};stockClose(dispatched);
            if(dispatched[0]){mapOpenedWidget=true;mapOpenedAt=now;android.util.Log.i(MapCard.TAG,"widget opened for the moved map");}
        }
        if(!moved || !look || !front){
            mapOpenTried=false;
            if(mapOpenedWidget && split==0)mapOpenedWidget=false;
            else if(kr.blackr.split.core.MapCardRule.folds(mapOpenedWidget,split==1,busy,front,now-mapOpenedAt)){
                boolean[] dispatched={false};stockClose(dispatched);
                if(dispatched[0]){mapOpenedWidget=false;mapOpenedAt=now;android.util.Log.i(MapCard.TAG,"widget folded again");}
            }else if(mapOpenedWidget && !front)mapOpenedWidget=false;
        }else if(mapOpenedWidget && split==0 && now-mapOpenedAt>kr.blackr.split.core.MapCardRule.TOGGLE_MS)mapOpenedWidget=false;   // folded by hand
    }
    private kr.blackr.split.climate.ClimateCard createClimateCard(){
        kr.blackr.split.climate.ClimateCard card=new kr.blackr.split.climate.ClimateCard(context,lightTheme,climateActions(),panelColor);
        card.setPleos(UiColors.widgetPleos());card.render(climateNow());return card;
    }
    /** Made with the workers, before anything asks. */
    private ClimatePresses climatePresses;
    /** For a card or bar made just now, until the next answer. During a call these values are held back on purpose: nothing then. */
    private int[] climateNow(){
        return climatePresses==null || callGuard==null || callGuard.stockRequired() || phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.IDLE?null
                :climatePresses.now();
    }
    private void wakeConfigWorker(){
        final Handler target=worker;
        if(target!=null)target.post(new Runnable(){public void run(){target.removeCallbacks(poll);target.post(poll);}});
    }
    private kr.blackr.split.climate.ClimateCard.Actions climateActions(){
        return new kr.blackr.split.climate.ClimateCard.Actions(){
            public void request(final int action){
                callPanel.used();
                if(climatePresses!=null)climatePresses.request(action);
            }
        };
    }
    private kr.blackr.split.climate.ClimateRail panelRail;
    private View panelRailGrip, panelRailGripAnchor;
    private boolean panelRailGripExpanded;
    private long panelRailGripRetryAfter;

    private void removePanelRailGrip(){
        if(panelRailGrip==null){panelRailGripAnchor=null;return;}
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(removeEdgeView(wm,panelRailGrip)){panelRailGrip=null;panelRailGripAnchor=null;}
    }

    /** Where the stock handle begins, open and closed (80x192 in the middle of the height). */
    private static final int STOCK_HANDLE_TOP=264;
    /** A separate top grip controls the rail without changing the split panel. */
    private final Runnable gripLater=new Runnable(){public void run(){ui.removeCallbacks(this);ui.removeCallbacks(scan);ui.post(scan);}};
    private void updatePanelRailGrip(View root,boolean available,boolean expanded){
        if(!available || root==null || root.getWindowToken()==null){removePanelRailGrip();return;}
        // While the bar comes or goes its line would stand in the middle of the card.
        if(belowClock && (railWaiting!=null || !RightMove.over(moveAt,SystemClock.uptimeMillis()))){removePanelRailGrip();ui.postDelayed(gripLater,RightMove.LEAD+RightMove.MS);return;}
        int[] place=NaviLook.grip(belowClock,root.getResources().getDisplayMetrics().heightPixels,STOCK_HANDLE_TOP);
        if(panelRailGrip!=null && panelRailGripAnchor==root && panelRailGripExpanded==expanded
                && panelRailGrip.isAttachedToWindow() && standsAt(panelRailGrip,place))return;
        removePanelRailGrip();
        // Do not create a second input window if the previous one failed to detach.
        if(panelRailGrip!=null || SystemClock.uptimeMillis()<panelRailGripRetryAfter)return;
        View next=makeEdgeGrip(expanded,false,false,()->{
            climateRailRestore.cancel();climateRailToken=-1;callPanel.used();
            if(naviLook)railRequested=!railRequested;else panelRailState.togglePanelRail();
            ui.removeCallbacks(scan);ui.post(scan);
        });
        try {
            addEdgeWindow(next,"CustomSplitClimatePanelGrip",32,place[1],
                    expanded && !leftOnly()?kr.blackr.split.climate.ClimateRail.WIDTH:0,place[0],root);
            panelRailGrip=next;panelRailGripAnchor=root;panelRailGripExpanded=expanded;
            panelRailGripRetryAfter=0;
        } catch(RuntimeException unavailable) {

            if(!removeEdgeView((WindowManager)context.getSystemService(Context.WINDOW_SERVICE),next)){
                panelRailGrip=next;panelRailGripAnchor=root;panelRailGripExpanded=expanded;
            }
            panelRailGripRetryAfter=SystemClock.uptimeMillis()+2000;
            android.util.Log.w("CustomSplitMedia","Panel climate grip unavailable",unavailable);
        }
    }
    private void removePanelRail(){
        if(panelRail==null)return;
        if(belowClock && panelRail!=railWaiting && panelRail.isAttachedToWindow() && cover.attached() && !cameraAside.on()){
            // Folded by hand over the ccNC map: it slides out, and the card, the handle and the clock take their places back with it.
            kr.blackr.split.climate.ClimateRail old=panelRail;panelRail=null;
            setOut();leave(old);cover.reserveRight(0,moveAt);standHandle();tellNavigation();
            return;
        }
        dropPanelRail();
    }
    private void dropPanelRail(){
        if(panelRail==null)return;
        try{((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).removeViewImmediate(panelRail);}
        catch(IllegalArgumentException alreadyRemoved){}
        if(rail==panelRail)rail=null;
        if(railWaiting==panelRail)railWaiting=null;
        panelRail=null;
        cover.reserveRight(0);
    }
    private void updatePanelRail(View root, View panel, boolean show){
        if(!show){removePanelRail();return;}
        int[] place=railPlace(panel.getResources().getDisplayMetrics().heightPixels);
        if(panelRail!=null && panelRail.getWindowToken()!=null && standsAt(panelRail,place)){if(panelRail!=railWaiting)cover.reserveRight(kr.blackr.split.climate.ClimateRail.WIDTH);return;}
        dropPanelRail();
        int width=kr.blackr.split.climate.ClimateRail.WIDTH;
        WindowManager.LayoutParams params=new WindowManager.LayoutParams(width,place[1],
                WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        params.gravity=Gravity.TOP|Gravity.RIGHT;params.y=place[0];
        params.token=root.getWindowToken();
        params.setTitle("CustomSplitClimateRail");
        kr.blackr.split.climate.ClimateRail next=new kr.blackr.split.climate.ClimateRail(context,climateActions());
        next.setTouched(callPanel::used);
        next.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
        next.setMediaPlayback(railMediaState.playback());
        next.setAppsAction(this::openRailApps);
        dress(next,false);
        next.render(climateNow());
        boolean slides=belowClock && railHandedOver==null && !cameraAside.on();
        if(slides)awaitRail(next);
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).addView(next,params);
        panelRail=next;
        rail=next;
        if(!slides){
            cover.reserveRight(width);
            if(railHandedOver!=null)ui.postDelayed(new Runnable(){public void run(){endHandOver();}},120);   // the new one is drawn by then
        }
        standHandle();tellNavigation();
    }
    private StockGripInputLease stockGripLease;
    private boolean edgeRestorePending;
    private long climateGripVisibleUntil;
    private boolean stockGripPositionValid(View anchor){
        int[] location=new int[2];anchor.getLocationOnScreen(location);
        android.util.DisplayMetrics display=new android.util.DisplayMetrics();
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(display);
        return StockGripGeometry.atRightEdge(display.widthPixels,display.heightPixels,location[0],location[1],anchor.getWidth(),anchor.getHeight());
    }
    private boolean stockGripPositionMatches(View anchor){
        if(widgetGripWindow==null || !(widgetGripWindow.getLayoutParams() instanceof WindowManager.LayoutParams))return false;
        int[] location=new int[2];anchor.getLocationOnScreen(location);
        return ((WindowManager.LayoutParams)widgetGripWindow.getLayoutParams()).y==location[1];
    }
    private boolean closeRailEdge() {
        if(stockGripLease!=null){if(!stockGripLease.release()){edgeRestorePending=true;return false;}stockGripLease=null;}
        gripVeil.set(null,false);
        if(edgeWindow==null && widgetGripWindow==null && standaloneRail==null && railGuards.isEmpty()){edgeAnchor=null;edgeExpanded=false;edgeRestorePending=false;return true;}
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(!removeEdgeView(wm,edgeWindow)){edgeRestorePending=true;return false;}edgeWindow=null;
        if(!removeEdgeView(wm,widgetGripWindow)){edgeRestorePending=true;return false;}widgetGripWindow=null;
        if(!removeRailGuards(wm)){edgeRestorePending=true;return false;}
        if(!removeEdgeView(wm,standaloneRail)){edgeRestorePending=true;return false;}
        if(rail==standaloneRail)rail=null;standaloneRail=null;
        edgeExpanded=false;edgeAnchor=null;edgeRestorePending=false;
        return true;
    }
    private boolean removeRailGuards(WindowManager wm){
        for(java.util.Iterator<View> i=railGuards.iterator();i.hasNext();){if(!removeEdgeView(wm,i.next()))return false;i.remove();}
        return true;
    }
    private void addRailGuards(final kr.blackr.split.climate.ClimateRail bar,int railWidth,int topHandle,int stockTop,int stockHeight,int bottom){
        for(int[] part:StockGripGeometry.guards(topHandle,stockTop,stockHeight,bottom)){
            final int top=part[0];
            View guard=new View(context);
            guard.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            guard.setOnTouchListener(new View.OnTouchListener(){
                private final BesideBar key=new BesideBar();
                public boolean onTouch(View v,MotionEvent event){
                    if(event.getActionMasked()==MotionEvent.ACTION_DOWN)key.start(bar,event);else key.follow(event);
                    return true;
                }
            });
            railGuards.add(guard);
            try{addEdgeWindow(guard,"CustomSplitClimateGuard",StockGripGeometry.GUARD,part[1],railWidth,top,null);}
            catch(RuntimeException unavailable){railGuards.remove(guard);throw unavailable;}
        }
    }
    private static boolean removeEdgeView(WindowManager wm,View view){
        if(view==null)return true;
        try{wm.removeViewImmediate(view);return true;}
        catch(RuntimeException failure){return !view.isAttachedToWindow();}
    }
    private void addEdgeWindow(View view,String title,int width,int height,int right,int top,View panel){
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(width,height,panel==null?2026:WindowManager.LayoutParams.TYPE_APPLICATION_SUB_PANEL,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
            |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,android.graphics.PixelFormat.TRANSLUCENT);
        if(panel!=null)p.token=panel.getWindowToken();
        p.gravity=Gravity.TOP|Gravity.RIGHT;p.x=right;p.y=top;p.setTitle(title);
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).addView(view,p);
    }
    /** How long a handle's line is seen after it came or was touched: as ccNC's own marks at the edges. */
    private static final long GRIP_SHOWN_MS=5000;
    /** Every handle's line that is on the screen: a touch on one shows them all, so one sees which place pulls what. */
    private final ArrayList<Runnable> gripLines=new ArrayList<Runnable>();
    /** left: a handle at the left end of the screen, where a pull to the right opens. */
    private FrameLayout makeEdgeGrip(final boolean expanded,boolean widget,final boolean left,final Runnable toggle){
        final FrameLayout grip=new FrameLayout(context);
        grip.setContentDescription(widget?"분할 위젯 열기":expanded?"공조바 닫기":"공조바 열기");
        View line=new View(context);
        android.graphics.drawable.GradientDrawable lineShape=new android.graphics.drawable.GradientDrawable();
        // The widget's: exactly the line the theme draws in the stock window (EdgeHandle), which it takes over from.
        lineShape.setColor(widget?0xffb5b8ba:0xffcdd3d6);
        lineShape.setCornerRadius(3);
        line.setBackground(lineShape);
        FrameLayout.LayoutParams lineParams=new FrameLayout.LayoutParams(6,widget?168:50,widget?Gravity.RIGHT|Gravity.CENTER_VERTICAL:Gravity.CENTER);
        if(widget)lineParams.rightMargin=7;
        grip.addView(line,lineParams);
        final Runnable fade=()->line.animate().alpha(0f).setDuration(160).start();
        final Runnable seen=()->{if(!grip.isAttachedToWindow())return;line.animate().cancel();line.setAlpha(1f);grip.removeCallbacks(fade);grip.postDelayed(fade,GRIP_SHOWN_MS);};
        grip.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener(){
            public void onViewAttachedToWindow(View v){
                long now=SystemClock.uptimeMillis();
                if(!widget && climateGripVisibleUntil==0)climateGripVisibleUntil=now+GRIP_SHOWN_MS;
                long delay=widget?GRIP_SHOWN_MS:climateGripVisibleUntil-now;
                if(delay<=0)line.setAlpha(0f);else v.postDelayed(fade,delay);
                gripLines.add(seen);
            }
            public void onViewDetachedFromWindow(View v){gripLines.remove(seen);v.removeCallbacks(fade);line.animate().cancel();}
        });
        grip.setOnClickListener(v->toggle.run());
        grip.setOnTouchListener(new View.OnTouchListener(){
            float startX,startY;
            // Beside the open bar only the line one can see is a handle. A press next to it, or once it has faded, is meant

            private final BesideBar key=new BesideBar();
            public boolean onTouch(View v,MotionEvent event){
                if(key.pressed() && event.getActionMasked()!=MotionEvent.ACTION_DOWN){
                    float dx=event.getRawX()-startX,dy=event.getRawY()-startY;
                    if(!(Math.abs(dx)>Math.abs(dy) && (expanded!=left?dx>24:dx< -24))){key.follow(event);return true;}
                    key.letGo(event);line.animate().cancel();line.setAlpha(1f);v.removeCallbacks(fade);
                }
                switch(event.getActionMasked()){
                    case MotionEvent.ACTION_DOWN:
                        startX=event.getRawX();startY=event.getRawY();
                        boolean onLine=line.getAlpha()>.5f && Math.abs(event.getY()-v.getHeight()/2f)<=line.getHeight()/2f+10;
                        if(!onLine && key.start(left?leftRail:rail,event))return true;
                        kr.blackr.split.climate.RailLog.line("touch "+Math.round(startX)+","+Math.round(startY)+" "+v.getContentDescription());
                        if(!widget)climateGripVisibleUntil=SystemClock.uptimeMillis()+GRIP_SHOWN_MS;
                        for(Runnable other:new ArrayList<Runnable>(gripLines))if(other!=seen)other.run();
                        line.animate().cancel();line.setAlpha(1f);v.removeCallbacks(fade);return true;
                    case MotionEvent.ACTION_UP:
                        float dx=event.getRawX()-startX,dy=event.getRawY()-startY;
                        if(!widget)climateGripVisibleUntil=SystemClock.uptimeMillis()+GRIP_SHOWN_MS;
                        if((Math.abs(dx)<10 && Math.abs(dy)<10) || (Math.abs(dx)>Math.abs(dy) && (expanded!=left?dx>24:dx< -24)))v.performClick();
                        if(v.isAttachedToWindow())v.postDelayed(fade,GRIP_SHOWN_MS);
                        return true;
                    case MotionEvent.ACTION_CANCEL:
                        if(!widget)climateGripVisibleUntil=SystemClock.uptimeMillis()+GRIP_SHOWN_MS;
                        v.postDelayed(fade,GRIP_SHOWN_MS);return true;
                    default:return true;
                }
            }
        });
        return grip;
    }
    private void showRailEdge(final View anchor,final boolean expanded,final boolean panelOpen){
        if(edgeRestorePending&&!closeRailEdge())return;
        // By a touch over the ccNC map: the bar slides, and the clock with it.
        boolean slides=belowClock && !panelOpen && !cameraAside.on(),stood=standaloneRail!=null;
        boolean keepWidgetGrip=!panelOpen && anchor==edgeAnchor && widgetGripWindow!=null && stockGripLease!=null && stockGripLease.acquired();
        if(keepWidgetGrip){
            try{
                WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
                if(edgeWindow!=null){wm.removeViewImmediate(edgeWindow);edgeWindow=null;}
                if(!removeRailGuards(wm))throw new IllegalStateException("guard");
                if(standaloneRail!=null){
                    if(slides && !expanded && standaloneRail!=railWaiting && !atOnce()){setOut();View old=standaloneRail;standaloneRail=null;leave((kr.blackr.split.climate.ClimateRail)old);}
                    else wm.removeViewImmediate(standaloneRail);
                    if(rail==standaloneRail)rail=null;
                    standaloneRail=null;
                }
            }catch(RuntimeException unavailable){closeRailEdge();android.util.Log.w("CustomSplitMedia","Edge windows unavailable",unavailable);return;}
        }else if(!closeRailEdge())return;
        edgeAnchor=anchor;edgeExpanded=expanded;
        int screenHeight=anchor.getResources().getDisplayMetrics().heightPixels;
        final boolean atRight=expanded && !leftOnly();   // the only bar stands at the left end: nothing of it at this end
        int railWidth=atRight?kr.blackr.split.climate.ClimateRail.WIDTH:0;
        int[] stockLocation=new int[2];anchor.getLocationOnScreen(stockLocation);
        android.util.DisplayMetrics display=new android.util.DisplayMetrics();
        ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(display);
        int[] place=railPlace(screenHeight),handle=NaviLook.grip(belowClock,screenHeight,stockLocation[1]);
        int stockRight=StockGripGeometry.right(display.widthPixels,stockLocation[0],anchor.getWidth(),railWidth);
        int gripWidth=StockGripGeometry.width(atRight);
        try{
            if(atRight && !panelOpen && naviLook && railHandedOver instanceof kr.blackr.split.climate.ClimateRail && railHandedOver.isAttachedToWindow()){
                // The card went, the bar beside it stays where it stands.
                rail=(kr.blackr.split.climate.ClimateRail)railHandedOver;railHandedOver=null;standaloneRail=rail;
                addRailGuards(rail,railWidth,handle[0]+handle[1],stockLocation[1],anchor.getHeight(),Math.min(screenHeight,belowClock?NaviLook.BAR:PanelHeightLease.BAR_TOP));
            }else if(atRight && !panelOpen){
                rail=new kr.blackr.split.climate.ClimateRail(context,climateActions());
                rail.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
                rail.setMediaPlayback(railMediaState.playback());
                rail.setAppsAction(this::openRailApps);
                dress(rail,false);
                rail.render(climateNow());
                standaloneRail=rail;
                boolean comes=slides && !stood && !atOnce();
                if(comes)awaitRail(rail);
                addEdgeWindow(rail,"CustomSplitClimateRail",railWidth,place[1],0,place[0],null);
                addRailGuards(rail,railWidth,handle[0]+handle[1],stockLocation[1],anchor.getHeight(),Math.min(screenHeight,belowClock?NaviLook.BAR:PanelHeightLease.BAR_TOP));
            }
            if(stripGripHere()){
                edgeWindow=makeEdgeGrip(expanded,false,false,()->{climateRailRestore.cancel();climateRailToken=-1;railRequested=!expanded;showRailEdge(anchor,railRequested,panelOpen);});
                if(rail!=null && railWaiting==rail)edgeWindow.setVisibility(View.INVISIBLE);
                addEdgeWindow(edgeWindow,"CustomSplitClimateTopGrip",32,handle[1],railWidth,handle[0],panelOpen?anchor:null);
            }
            if(!panelOpen){
                if(keepWidgetGrip){
                    WindowManager.LayoutParams params=(WindowManager.LayoutParams)widgetGripWindow.getLayoutParams();
                    params.x=stockRight;params.y=stockLocation[1];params.width=gripWidth;params.height=192;
                    ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(widgetGripWindow,params);
                }else{
                    widgetGripWindow=makeEdgeGrip(false,true,false,()->{cancelClimateRestore();stockClose();});
                    addEdgeWindow(widgetGripWindow,"CustomSplitWidgetCenterGrip",gripWidth,192,stockRight,stockLocation[1],null);
                    if(!(anchor instanceof FrameLayout)||anchor.getWidth()!=80||anchor.getHeight()!=192)throw new IllegalStateException("unexpected stock grip");
                    FrameLayout stock=(FrameLayout)anchor;
                    if(stock.getChildCount()<2||!(stock.getChildAt(0) instanceof android.widget.ImageButton)||!(stock.getChildAt(1) instanceof android.widget.ImageButton))throw new IllegalStateException("unexpected stock grip buttons");
                    stockGripLease=new StockGripInputLease(new StockGripInputLease.Target(){
                        private WindowManager.LayoutParams params(){return (WindowManager.LayoutParams)anchor.getLayoutParams();}
                        public boolean valid(){if(!(anchor.getLayoutParams() instanceof WindowManager.LayoutParams))return false;WindowManager.LayoutParams p=params();return p.type==2026&&p.getTitle()!=null&&"SS_Button_Window".contentEquals(p.getTitle());}
                        public boolean attached(){return anchor.isAttachedToWindow();}
                        public float alpha(){return anchor.getAlpha();}
                        public void alpha(float value){anchor.setAlpha(value);gripVeil.set(anchor,value==0f);}
                    });
                    if(!stockGripLease.acquire()){
                        if(stockGripLease.pending()){edgeRestorePending=true;return;}
                        stockGripLease=null;throw new IllegalStateException("stock grip takeover failed");
                    }
                }
            }
            tellNavigation();
        }catch(RuntimeException unavailable){closeRailEdge();android.util.Log.w("CustomSplitMedia","Edge windows unavailable",unavailable);}
    }
    /** What the climate app is told about its next request: true when the card would come up on the screen in front now. */
    private boolean climateOpens;
    private long climateOpenAt;
    /** The last request that could not be shown; the climate app then shows the stock popup without waiting. */
    private long climateRefused;
    private boolean climateCanOpen(){
        try{
            int state=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            if(state==0)return Boolean.TRUE.equals(carplayForeground)?!cameraShown(SystemClock.elapsedRealtime()):splitHandle()!=null;
            if(state!=1)return false;
            View root=window("com.mobis.splitscreen.right",2045);
            return root!=null && root.isShown() && !(cover.attached() && cover.showingStock());
        }catch(ReflectiveOperationException unavailable){return false;}catch(RuntimeException unavailable){return false;}
    }
    private void refuseClimate(String why){
        android.util.Log.i("SplitClimatePopup","request refused: "+why);
        climateRefused=climateRequest;
        closeClimatePopup(false);
        wakeConfigWorker();
    }
    private void closeClimatePopup(boolean restorePanel){
        climateRequest=0;
        if(restorePanel)climateRailRestore.closeRequested(climateRailToken,SystemClock.uptimeMillis());
        else {climateRailRestore.cancel();climateRailToken=-1;}
        final kr.blackr.split.climate.ClimateCard closingCard=climatePopupCard;
        final boolean showing=closingCard!=null&&climateOverlay!=null&&climateOverlay.isShowing();
        climateClosingOwnedCover=restorePanel&&showing
                &&(climatePanelOwnership.ownsPanel()||climatePanelOwnership.openingPending());
        if(climateClosingOwnedCover){closingCard.animate().cancel();closingCard.setTranslationX(0);}
        final boolean animated=restorePanel&&showing&&!climateClosingOwnedCover;
        final long closeToken=climatePanelOwnership.requestClose(SystemClock.uptimeMillis(),restorePanel,animated);
        android.util.Log.i("SplitClimatePopup","close requested owned="+climatePanelOwnership.ownsPanel()+" restore="+restorePanel+" animated="+animated);
        Runnable finish=new ClimatePopupFinish(this,closingCard,closeToken);
        if(animated){
            // Animator callbacks can be cancelled by detach or a competing transition.
            // The token also prevents an older timeout from closing a newer popup.
            ui.postDelayed(finish,300);
            try{closingCard.animate().translationX(closingCard.getWidth()).setDuration(250).withEndAction(finish).start();}
            catch(RuntimeException | LinkageError unavailable){finish.run();}
        }else finish.run();
    }
    /** Slide the answer away; close the panel again only when the pop-up opened it. */
    private void closeVoicePopup(final boolean restorePanel){
        final kr.blackr.split.voice.VoiceAnswerCard card=voiceCard;final kr.blackr.split.phone.PhonePanelOverlay popup=voicePopup;
        if(card==null||popup==null||!popup.isShowing()){voiceShownAt=0;voiceOwnsPanel=false;voiceClosing=false;return;}
        voiceClosing=true;voiceAnswerAt=0;
        final boolean closePanel=restorePanel&&voiceOwnsPanel;
        android.util.Log.i("CustomSplitVoice","answer popup closing closePanel="+closePanel);
        final Runnable finish=new Runnable(){boolean done;public void run(){
            if(done)return;done=true;
            if(voicePopup==popup){popup.hide();card.setTranslationX(0);}
            voiceShownAt=0;voiceOwnsPanel=false;voiceClosing=false;
            if(closePanel&&Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1)stockClose();
        }};
        ui.postDelayed(finish,300);
        try{card.animate().translationX(card.getWidth()).setDuration(250).withEndAction(finish).start();}
        catch(RuntimeException | LinkageError unavailable){finish.run();}
    }
    void finishClimatePopup(kr.blackr.split.climate.ClimateCard closingCard,long closeToken){
        if(climateRequest!=0 || !climatePanelOwnership.finishClose(closeToken,SystemClock.uptimeMillis()))return;
        android.util.Log.i("SplitClimatePopup","close completion owned="+climatePanelOwnership.ownsPanel());
        climateShownRequest=0;
        wakeConfigWorker();
        if(closingCard==climatePopupCard){
            if(climateOverlay!=null&&!climateClosingOwnedCover)climateOverlay.hide();
            if(closingCard!=null)closingCard.setTranslationX(0);
        }
    }

    private boolean barStays(){return mediaBottom||belowClock;}
    private void updateReservation(View root){
        if(!themeEnabled||!barStays()||cover.showingStock()){releaseReservation();return;}
        // Beside another screen than the map there is no bar to make room for, and what the stock call screen writes in
        // its right third ("휴대폰 1") came out under the shortened card: the card of a call goes down to the bottom.
        if(callScreenFront || callScreenAt!=0 && SystemClock.elapsedRealtime()-callScreenAt<CALL_SCREEN_LEAVES_MS || phoneOverlay!=null && phoneOverlay.isShowing()){
            if(Boolean.FALSE.equals(navigationForeground)){releaseReservation();return;}
            if(navigationForeground==null)return;
        }
        if(!geometryPreparing){geometryPreparing=true;postHeartbeat();}
        if(reservedRoot!=null && reservedRoot!=root){releaseReservation();if(reservedRoot!=null)return;}
        if(reservedRoot==null){geometrySafe=false;if(heightLease.acquire(root,PanelHeightLease.BAR_TOP))reservedRoot=root;return;}
        int[] location=new int[2];root.getLocationOnScreen(location);
        boolean safe=root.isShown() && location[0]==1276 && location[1]==0 && root.getWidth()==644 && root.getHeight()==PanelHeightLease.BAR_TOP;
        if(safe!=geometrySafe){geometrySafe=safe;postHeartbeat();}
        if(!geometrySafe){ViewGroup.LayoutParams raw=root.getLayoutParams();
            if(!(raw instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)raw).height!=PanelHeightLease.BAR_TOP)releaseReservation();}
    }
    private void postHeartbeat(){
        if(worker==null)return;
        worker.post(new Runnable(){public void run(){try{Bundle beat=new Bundle();beat.putBoolean("active",geometrySafe);beat.putBoolean("preparing",geometryPreparing);beat.putInt("rail_width",visibleRailWidth);beat.putBoolean("rail_shown",railIsShown);ConfigGate.call(context,"theme_bar_heartbeat",beat);}catch(RuntimeException ignored){}}});
    }
    private void releaseReservation(){
        boolean hadState=geometrySafe||geometryPreparing; geometrySafe=false;geometryPreparing=false;
        if(hadState)postHeartbeat();
        if(reservedRoot!=null && heightLease.release())reservedRoot=null;
        else if(reservedRoot!=null && (!(reservedRoot.getLayoutParams() instanceof WindowManager.LayoutParams) || ((WindowManager.LayoutParams)reservedRoot.getLayoutParams()).height!=PanelHeightLease.BAR_TOP))reservedRoot=null;
    }
    private ArrayList<String> shownKeys = new ArrayList<String>();
    private void updatePages() {
        if (pager == null || shownKeys.equals(keys)) return;
        List<AddonDiscovery.Addon> found = AddonDiscovery.find(context), selected = new ArrayList<AddonDiscovery.Addon>();
        for (String key : keys) {
            for (AddonDiscovery.Addon addon : found) if (key.equals(addon.key())) selected.add(addon);
        }
        pager.setPagesWithOrder(selected,keys);shownKeys = new ArrayList<String>(keys);
    }
    private ProjectionOverlay.Port projectionPort(){
        return new ProjectionOverlay.Port(){
            public View makeGrip(Runnable open){return makeEdgeGrip(false,true,false,open);}
            public View makeRail(){
                if(!railEnabled)return null;
                kr.blackr.split.climate.ClimateRail next=new kr.blackr.split.climate.ClimateRail(context,climateActions());
                next.setMediaToggle(()->{if(mediaController!=null)mediaController.toggle();});
                next.setMediaPlayback(railMediaState.playback());
                next.setAppsAction(StockPanelEntry.this::openRailApps);
                next.setCcnc(railCcnc);next.setOrder(seatCycle);next.setSeatOrder(seatOrder);next.setWheelVisible(railItems!=null || showWheel);next.setWhole(railWhole(false));next.setItems(railItemsHere());
                next.render(climateNow());
                if(rail==null)rail=next;
                return next;
            }
            public void onOpened(FrameLayout panel){
                detach();
                attachingOverlay=true;
                try{attach(panel);}finally{attachingOverlay=false;}
            }
            public void onClosed(){
                if(projectionOverlay!=null && projectionOverlay.owns(parent))detach();
                if(rail!=null && !rail.isAttachedToWindow())rail=null;
            }
        };
    }
    /** The stock window our card was put into, until everything of ours has left it. */
    private View panelRoot;
    /**
     * Day and night: only the card is made anew, in one go, so that the stock page is not seen in between. The climate bar has
     * one look for both, and the place for the theme's bottom bar stays taken: given back, that bar left the map for seconds.
     */
    private void repaint(){
        if(parent!=null)detach(true);
        ui.removeCallbacks(scan);scan.run();
        if(parent==null && panelRoot!=null)detach();
    }
    private void detach() { detach(false); }
    /** keepBeside: the same window gets a new card at once; what stands beside the card stays. */
    private void detach(boolean keepBeside) {
        climateClosingOwnedCover=false;
        if(!railAppsDialog)dismissApps();
        if(!keepBeside){removePanelRailGrip();dropPanelRail();panelRoot=null;}
        if(climateRequest==0 && climatePanelOwnership.ownsPanel())climatePanelOwnership.popupClosed(SystemClock.uptimeMillis());
        if(climateShownRequest!=0){climateShownRequest=0;wakeConfigWorker();}
        // The call banner is a window of its own. With the split closed every look of scan() comes through here: it said "no card"
        // a moment after "card up", four times a second, so no press ever counted and the stock window came out as well.
        if(!callBannerActive && !keepBeside)phoneCardUp(false);
        if(!keepBeside)releaseReservation();
        if(phoneOverlay!=null){phoneOverlay.close();phoneOverlay=null;}
        if(climateOverlay!=null){climateOverlay.close();climateOverlay=null;}
        climatePopupCard=null;

        if(voicePopup!=null){voicePopup.close();voicePopup=null;}

        // the card came up and was gone at once because the panel is re-attached during voice recognition).
        if(voiceShownAt!=0){voiceShownAt=0;voiceOwnsPanel=false;}
        voiceCard=null;voiceClosing=false;
        if(phonePanel!=null){phonePanel.close();phonePanel=null;}
        mediaCard=null;phoneCard=null;climateCard=null;mediaPageVisible=false;
        dropMapAside();
        mapPageCard=null;naviPageCard=null;pageHost=null;
        if (pager != null) { pager.close(); pager = null; }
        cover.release();
        if(!keepBeside)try{veilStock();}catch(ReflectiveOperationException | RuntimeException | LinkageError unavailable){veil.set(null,false);}
        parent = null; indicator = null; title = null; status = null;shownKeys.clear();
    }
    private boolean stockClose() {
        return stockClose(null);
    }
    /** The stock button that opens and closes the split; null on screens without one (home, stock settings, …). */
    private View splitHandle() throws ReflectiveOperationException {
        View root = window("SS_Button_Window", 2026);
        if (!(root instanceof ViewGroup)) return null;
        ViewGroup group = (ViewGroup) root;
        for (int i=0;i<Math.min(2,group.getChildCount());i++) {
            View target=group.getChildAt(i);
            if (target instanceof android.widget.ImageButton && target.isShown()) return target;
        }
        return null;
    }
    private boolean stockClose(boolean[] dispatched) {
        try {
            View target=splitHandle();
            if (target != null) {
                long now=SystemClock.uptimeMillis();float x=target.getWidth()/2f,y=target.getHeight()/2f;
                MotionEvent down=MotionEvent.obtain(now,now,MotionEvent.ACTION_DOWN,x,y,0), up=MotionEvent.obtain(now,now+30,MotionEvent.ACTION_UP,x,y,0);
                try { boolean opening=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==0;boolean handled=target.dispatchTouchEvent(down);boolean result=target.dispatchTouchEvent(up)&&handled;if(dispatched!=null)dispatched[0]=true;if(opening && (result || dispatched!=null))scanOpeningSoon();return result; } finally { down.recycle();up.recycle(); }
            }
        } catch (ReflectiveOperationException ignored) { } catch (RuntimeException ignored) { }
        return false;
    }
    /** Banner layout when the outside-air notice may show as its own window (split open or closed); null keeps stock. */
    private BluetoothConnectionNotice.Layout airBlockLayout(){
        if(stockLook)return null;
        try{
            long now=SystemClock.elapsedRealtime();
            if(!airSafetyKnown||airSafetyReverse||!reverseEvidence.confirmedForward(now)||airSafetyFullscreen||now<airSafetyAt||now-airSafetyAt>1000
                    ||!canShowApps())return null;
            BluetoothNoticeHost.State state=stockNoticeEvidence();
            return state!=null && state.permitted && state.layout!=null && state.layout.valid()?state.layout:null;
        }catch(RuntimeException | LinkageError ignored){return null;}
    }
    private ViewGroup airBlockAnchor(){
        try{
            long now=SystemClock.elapsedRealtime();
            if(!airSafetyKnown||airSafetyReverse||!reverseEvidence.confirmedForward(now)||airSafetyFullscreen||now<airSafetyAt||now-airSafetyAt>1000
                    ||!canShowApps() || now-lastConfig>1500
                    || Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)!=1)return null;
            View root=window("com.mobis.splitscreen.right",2045);
            if(!(root instanceof ViewGroup)||!root.isShown()||!root.isAttachedToWindow()
                    ||root.getWidth()<180||root.getWidth()>720)return null;
            int[] position=new int[2];root.getLocationOnScreen(position);
            if(position[0]<1000||position[0]+root.getWidth()>1920)return null;
            return (ViewGroup)root;
        }catch(Exception ignored){return null;}catch(LinkageError ignored){return null;}
    }
    private boolean voiceSkin;
    private android.content.BroadcastReceiver stockVoiceReceiver;
    /** UI thread, at VR_START: the open split over the map folds now, unless a call or a heat / vent card is using it. */
    private boolean voiceMayFold(){return Boolean.TRUE.equals(navigationForeground) && voiceFindsOpen();}
    /**
     * UI thread, at VR_START away from the map: our card stays beside the screen in front. Only when the split hears of the
     * voice app's own screens; without that word they would lie under the card.
     */
    private boolean voiceMayHold(){
        return Boolean.FALSE.equals(navigationForeground) && stockVoiceReceiver!=null && voiceFindsOpen()
                && cover.attached() && !cover.showingStock() && !(projectionOverlay!=null && projectionOverlay.isOpen());
    }
    private boolean voiceFindsOpen(){
        return mod!=null && mod.enabled() && active && voiceSkin
                && !warmerShowing && climateRequest==0 && !climatePanelOwnership.ownsPanel() && !climatePanelOwnership.openingPending()
                && callGuard!=null && !callGuard.stockRequired()
                && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.INCOMING && phoneState.kind!=kr.blackr.split.core.PhoneState.Kind.ACTIVE
                && Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1)==1;
    }
    private final java.util.Map<View,float[]> voiceCovered=new java.util.HashMap<View,float[]>();
    private void stockVoiceCover(boolean hide){
        if(hide==!voiceCovered.isEmpty() || cameraAside.on())return;
        WindowManager wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        if(!hide){
            for(java.util.Map.Entry<View,float[]> e:voiceCovered.entrySet()){
                View v=e.getKey();
                try{if(v.getParent()==null||!(v.getLayoutParams() instanceof WindowManager.LayoutParams))continue;
                    WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();
                    p.alpha=e.getValue()[0];if(e.getValue()[1]==0)p.flags&=~WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;
                    wm.updateViewLayout(v,p);}catch(RuntimeException ignored){}
            }
            voiceCovered.clear();android.util.Log.i("CustomSplitVoice","split back over the map");return;
        }
        java.util.ArrayList<View> views=new java.util.ArrayList<View>();
        try{View panel=window("com.mobis.splitscreen.right",2045);if(panel!=null)views.add(panel);}catch(ReflectiveOperationException | RuntimeException ignored){}
        try{View button=window("SS_Button_Window",2026);if(button!=null)views.add(button);}catch(ReflectiveOperationException | RuntimeException ignored){}
        if(widgetGripWindow!=null)views.add(widgetGripWindow);if(edgeWindow!=null)views.add(edgeWindow);if(standaloneRail!=null)views.add(standaloneRail);views.addAll(railGuards);
        for(View v:views){
            try{if(v.getParent()==null||!(v.getLayoutParams() instanceof WindowManager.LayoutParams))continue;
                WindowManager.LayoutParams p=(WindowManager.LayoutParams)v.getLayoutParams();
                voiceCovered.put(v,new float[]{p.alpha,(p.flags&WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE)!=0?1:0});
                p.alpha=0f;p.flags|=WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE;wm.updateViewLayout(v,p);}catch(RuntimeException ignored){}
        }
        if(voiceCovered.isEmpty())voiceCovered.put(new View(context),new float[]{1,0});
        android.util.Log.i("CustomSplitVoice","split see-through for the stock voice screen ("+views.size()+" windows)");
    }
    private final kr.blackr.split.core.PictureAside picture=new kr.blackr.split.core.PictureAside();
    private final PictureRoom pictureRoom=new PictureRoom((v,p)->((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).updateViewLayout(v,p),()->ui.post(()->{picture.owner();lookAside();}));
    private android.content.BroadcastReceiver pictureReceiver;
    private int splitBefore=-1;
    private final PictureSlide pictureSlide=new PictureSlide(new Runnable(){@Override public void run(){lookAside();}});
    /** The navigation moves its picture in or out: the card is covered, or uncovered, from the right in the same time. */
    private void slidePicture(android.content.Intent i){
        boolean shown=i.getBooleanExtra("shown",false);int ms=i.getIntExtra("ms",0);int[] box=i.getIntArrayExtra("box");
        if(ms<=0){if(!shown)pictureSlide.stop();return;}   // it says "still there" again and again
        try{pictureSlide.go(shown,window("com.mobis.splitscreen.right",2045),box,i.getLongExtra("at",0),ms,!pictureRoom.empty());}
        catch(ReflectiveOperationException | RuntimeException | LinkageError unavailable){pictureSlide.stop();}
    }
    /** What stands in the card, or belongs to it, and goes before the navigation's picture. Notices and the volume are windows of their own, over both. */
    private boolean cardNeeded(long now){
        return callGuard==null || callGuard.stockRequired()
                || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE
                || climateRequest!=0 || climateClosingOwnedCover || voiceAnswerAt!=0 || voiceShownAt!=0 || voiceClosing || warmerShowing
                || cameraShown(now) || projectionOverlay!=null && projectionOverlay.isOpen();
    }
    /** UI thread, at every look and at once at a word of the navigation: over its picture the open card leaves the screen, and nothing is folded. */
    private void lookAside(){
        long now=SystemClock.elapsedRealtime();boolean aside=false,before=pictureRoom.empty();
        try{
            int split=Settings.System.getInt(context.getContentResolver(),"split_screen_status",-1);
            boolean free=split==1 && mod!=null && mod.enabled() && belowClock && Boolean.TRUE.equals(navigationForeground) && !cardNeeded(now);
            if(split==1 && splitBefore==0 && free)picture.owner();   // opened over a picture: to see the card
            splitBefore=split;
            aside=picture.aside(free,now);
            if(cameraAside.on())return;   // it has taken the card away as well, and puts it back as it was
            if(!voiceCovered.isEmpty())return;   // the voice app's own screen has taken all our windows away, and puts them back as they were
            if(aside){
                View root=window("com.mobis.splitscreen.right",2045);
                if(pictureSlide.coming(root))return;   // the card is there until it is covered
                aside=root!=null && root.isShown() && pictureRoom.clear(root,window("SS_Button_Window",2026));
            }
        }catch(ReflectiveOperationException | RuntimeException | LinkageError unavailable){aside=false;}
        if(!aside && !pictureSlide.going())pictureSlide.stop();
        if(!aside && voiceCovered.isEmpty() && !cameraAside.on())pictureRoom.back();
        if(before!=pictureRoom.empty())android.util.Log.i("CustomSplitMedia",before?"card back":"card aside for the navigation's picture");
    }
    private static Object windowGlobal;
    private static volatile Field windowViews;
    private static View window(String title,int type) throws ReflectiveOperationException {
        if(windowViews==null){
            Class<?> cls=Class.forName("android.view.WindowManagerGlobal");windowGlobal=cls.getMethod("getInstance").invoke(null);
            Field field=cls.getDeclaredField("mViews");field.setAccessible(true);windowViews=field;
        }
        Object views=windowViews.get(windowGlobal);
        int count=views instanceof List ? ((List<?>)views).size() : Array.getLength(views);
        for(int i=0;i<count;i++) {
            Object item=views instanceof List ? ((List<?>)views).get(i) : Array.get(views,i);
            if (!(item instanceof View)) continue;
            View v=(View)item;ViewGroup.LayoutParams p=v.getLayoutParams();
            if (p instanceof WindowManager.LayoutParams) {
                WindowManager.LayoutParams w=(WindowManager.LayoutParams)p;
                if (title.contentEquals(w.getTitle()) || (type==2045 && w.type==type && v.getWidth()>0)) return v;
            }
        }
        return null;
    }

    private boolean quickOn;private QuickControl quick;private long quickCameraKnown;
    private void quickControl(){
        try{
            if(!quickOn || mod==null || !mod.enabled() || !active){if(quick!=null){quick.off();quick=null;}return;}
            if(quick==null)quick=new QuickControl(context,ui,new QuickControl.Port(){
                public String blocked(){
                    String no=pulledAway();
                    return no!=null?no:Boolean.TRUE.equals(carplayForeground)?"projection":null;
                }
                public boolean call(){return quickCall();}
                public boolean light(){return lightTheme;}
                public boolean lightTop(){return lightTheme && (!topDark || naviLook && mapNow && belowClock);}
                public View handle(){try{return splitHandle();}catch(ReflectiveOperationException | RuntimeException none){return null;}}
                public boolean splitOpen(){return Settings.System.getInt(context.getContentResolver(),"split_screen_status",0)==1;}
                public void pressHandle(){cancelClimateRestore();stockClose();}
            });
            quick.look();
        }catch(RuntimeException | LinkageError failure){android.util.Log.w("CcncQuick","not looked after: "+failure);}
    }
    /** What neither the quick control nor the app drawer may lie over now, or null. */
    private String pulledAway(){
        long now=SystemClock.elapsedRealtime();
        if(cameraShown(now) || reverseEvidence.confirmedReverse(now))return "camera";
        // The sheet lies over the camera's window: only with the word of the camera app that it is not there.
        // That word comes every second and is late while the head unit is busy: right after day turned to night

        // A camera that does come says so itself (cameraShown, and QuickControl hears the stock's own word).
        if(cameraHidden(now))quickCameraKnown=now;
        else if(quickCameraKnown==0 || now-quickCameraKnown>8000)return "camera unknown";
        if(quickCall())return "call";
        if(warmerShowing)return "heat / vent popup";
        if(VoiceSplitGate.holding() || stockVoiceSince!=0)return "voice";
        return settingsSilent()?"settings silent":null;
    }

    private boolean drawerPleos=true;private int drawerTint;private AppDrawer appDrawer;
    private void appDrawer(){
        try{
            if(mod==null || !mod.enabled() || !active){if(appDrawer!=null){appDrawer.off();appDrawer=null;}return;}
            if(appDrawer==null)appDrawer=new AppDrawer(context,ui,new AppDrawer.Port(){
                public String blocked(){return climateRequest!=0?"climate popup":pulledAway();}
            });
            appDrawer.look(drawerPleos,lightTheme,drawerTint);
        }catch(RuntimeException | LinkageError failure){android.util.Log.w("CcncDrawer","not looked after: "+failure);}
    }
    private boolean quickCall(){
        return callGuard==null || callGuard.stockRequired() || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.INCOMING || phoneState.kind==kr.blackr.split.core.PhoneState.Kind.ACTIVE;
    }
}
