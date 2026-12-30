/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ import com.android.tools.smali.dexlib2.DexFileFactory;
import com.android.tools.smali.dexlib2.Opcode;
import com.android.tools.smali.dexlib2.Opcodes;
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c;
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22c;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction31i;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction35c;
import com.android.tools.smali.dexlib2.iface.reference.FieldReference;
import com.android.tools.smali.dexlib2.dexbacked.DexBackedDexFile;
import com.android.tools.smali.dexlib2.iface.ClassDef;
import com.android.tools.smali.dexlib2.iface.Method;
import com.android.tools.smali.dexlib2.iface.instruction.Instruction;
import com.android.tools.smali.dexlib2.iface.instruction.NarrowLiteralInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.OffsetInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction;
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21ih;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.immutable.ImmutableClassDef;
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod;
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference;
import com.android.tools.smali.dexlib2.writer.io.FileDataStore;
import com.android.tools.smali.dexlib2.writer.io.MemoryDataStore;
import com.android.tools.smali.dexlib2.writer.pool.DexPool;
import java.io.File;
import java.util.*;

/**
 * ccNC / Pleos style switch on the installed 1.0.5 DEX.
 * 1. Corner literals become UiStyle.radius()/smallRadius() calls (10 px ccNC, 24/14 px Pleos).
 * 2. Every Configuration.uiMode read is passed through UiStyle.uiMode(int) (shared black/white/auto mode).
 * 3. AppSlotSheet and its inner classes are replaced; UiStyle is added.
 * Every other class must stay identical after canonical re-encoding.
 */
public final class StylePatch {
    static final String STYLE = "Ldev/neev/ccnc_media/UiStyle;";
    static final String SHEET = "Ldev/neev/ccnc_media/AppSlotSheet";
    // 4. The bottom bar's render-mode check goes through NavResume (stale mode after voice recognition).
    static final String RESUME = "Ldev/neev/ccnc_media/NavResume;";
    static final String POLL = "Ldev/neev/ccnc_media/NavigationHooks$11;";
    static final String RENDER = "Ldev/neev/ccnc_media/NavigationRenderMode;";
    static int retargetHits;
    // The bar hold used for the seat popup also covers voice recognition.
    static final String WARMER = "Ldev/neev/ccnc_media/WarmerBar;";
    static final Set<String> HOLD_SITES=new HashSet<>(Arrays.asList("Ldev/neev/ccnc_media/NavigationLifecycle$1;","Ldev/neev/ccnc_media/BottomMediaView$17;"));
    static int holdHits;
    static boolean warmerCheck(Instruction i){
        if(i.getOpcode()!=Opcode.INVOKE_STATIC)return false;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
        return r.getDefiningClass().equals(WARMER)&&r.getName().equals("warmer");
    }
    static boolean renderCheck(Instruction i){
        if(i.getOpcode()!=Opcode.INVOKE_STATIC)return false;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
        return r.getDefiningClass().equals(RENDER)&&r.getName().equals("observedNormalMapCandidate");
    }
    static final class Site {
        final String type, method, call; final float from; final String next; final int expected; int hits;
        Site(String type,String method,float from,String next,String call,int expected){this.type=type;this.method=method;this.from=from;this.next=next;this.call=call;this.expected=expected;}
    }
    static final Site[] SITES = {
        new Site("Ldev/neev/ccnc_media/VolumePanelHook$Panel;","onDraw",20f,"mul-float","volumeRadius",1),
        new Site("Ldev/neev/ccnc_media/GuideOverlay;","update",8f,"setCornerRadius","smallRadius",1),
        new Site("Ldev/neev/ccnc_media/RouteBarView;","<init>",10f,"setCornerRadius","radius",1),
        new Site("Ldev/neev/ccnc_media/RouteBarView$PointKey;","onDraw",10f,"drawRoundRect","radius",1),
    };
    static final Map<String,Integer> UI_MODE=new HashMap<>();
    static{
        UI_MODE.put("Ldev/neev/edge/EdgeHandle;",1);

        UI_MODE.put("Ldev/neev/ccnc_media/VolumePanelHook$Panel;",2);
        UI_MODE.put("Ldev/neev/ccnc_media/BottomMediaView;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/GuideOverlay;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/AppSlot;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/StockMapButtons$Key;",1);
        UI_MODE.put("Ldev/neev/ccnc_media/ArrivalInfoOverlay$Display;",1);
    }
    static final Map<String,Integer> uiModeHits=new HashMap<>();
    // ccNC / 5W colors that become the Pleos palette (UiStyle.color) in these classes.
    static final Set<Integer> COLORS=new HashSet<>(Arrays.asList(0xff24282d,0xff292a2b,0xff45545f,0xffe1deda,0xfff1f5f8,0xff212b2e,
        0xff8edcf4,0xff155575,0xff17617a,0xff63d6f6,0xff82929a,0xff72869a,0xff303941,0xffe7e9ea,0xff303a42,0xffe4e8ea,0xff79878d,0xff91a0a8));
    static final Map<String,Integer> COLOR_SITES=new HashMap<>();
    static{

        COLOR_SITES.put("Ldev/neev/ccnc_media/StockMapButtons$Key;",2);
        COLOR_SITES.put("Ldev/neev/ccnc_media/GuideOverlay;",4);
    }
    static final Map<String,Integer> colorHits=new HashMap<>();
    static boolean colorConst(String type,Instruction i){
        return COLOR_SITES.containsKey(type)&&i.getOpcode()==Opcode.CONST&&COLORS.contains(((Instruction31i)i).getNarrowLiteral());
    }
    static boolean uiModeRead(Instruction i){
        if(i.getOpcode()!=Opcode.IGET)return false;
        FieldReference f=(FieldReference)((ReferenceInstruction)i).getReference();
        return f.getDefiningClass().equals("Landroid/content/res/Configuration;")&&f.getName().equals("uiMode");
    }
    static boolean sheet(String type){return type.equals(SHEET+";")||type.startsWith(SHEET+"$");}

    static final String NOTICE="Ldev/neev/ccnc_media/GlobalMediaNotice";

    static final String POLICY="Ldev/neev/ccnc_media/GlobalNoticePolicy;";
    /** Whose cover a USB cover is; new. */
    static final String COVER="Ldev/neev/ccnc_media/UsbCover;";
    static boolean notice(String type){return type.equals(NOTICE+";")||type.startsWith(NOTICE+"$")||type.equals(POLICY)||type.equals(COVER);}
    static boolean nextMatches(Instruction next,String expected){
        if(next==null)return false;
        if(expected.equals("mul-float"))return next.getOpcode()==Opcode.MUL_FLOAT;
        if(!(next instanceof ReferenceInstruction))return false;
        Object ref=((ReferenceInstruction)next).getReference();
        return ref instanceof MethodReference && expected.equals(((MethodReference)ref).getName());
    }




    static final String TRANSIENT="Ldev/neev/ccnc_media/TransientNotice;";
    static int noticeWidthHits,noticeLeftHits;
    static boolean noticeWidth(Instruction i){return i.getOpcode()==Opcode.CONST_16&&((com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21s)i).getNarrowLiteral()==515;}
    static boolean noticeLeft(Instruction i){return i.getOpcode()==Opcode.ADD_INT_LIT16&&((com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22s)i).getNarrowLiteral()==-519;}
    /**
     * 18. USB covers. The notice inside navigation sets its picture through GlobalMediaNotice.navigationPicture(), which leaves
     * the square out when a USB song has none. The bottom bar's three checks for "Melon (132)" ask with coverMode(mode), so a
     * cover sent for USB (49) is taken as well; that the cover's own mode is the current one is still checked by the bar itself.
     */
    static final Set<String> COVER_SITES=new TreeSet<>(Arrays.asList("Ldev/neev/ccnc_media/BottomMediaView$4;onReceive","Ldev/neev/ccnc_media/BottomMediaView;applyGenieArtwork","Ldev/neev/ccnc_media/BottomMediaView$19$1;run"));
    static final Set<String> coverHits=new TreeSet<>();
    static int pictureHits;
    static boolean coverSite(ClassDef cls,Method m){return COVER_SITES.contains(cls.getType()+m.getName());}
    static boolean coverType(String type){for(String s:COVER_SITES)if(s.startsWith(type))return true;return false;}
    static boolean melon(ClassDef cls,Method m,Instruction i){return coverSite(cls,m)&&i.getOpcode()==Opcode.CONST_16&&value(i)==132;}
    static boolean picture(ClassDef cls,Method m,Instruction i){return cls.getType().equals(TRANSIENT)&&m.getName().equals("artworkChanged")&&i.getOpcode()==Opcode.INVOKE_VIRTUAL&&calls(i,"Landroid/widget/ImageView;","setImageDrawable");}
    static final ImmutableMethodReference COVER_MODE=new ImmutableMethodReference(NOTICE+";","coverMode",Collections.singletonList("I"),"I"),
        PICTURE=new ImmutableMethodReference(NOTICE+";","navigationPicture",Arrays.asList("Landroid/widget/ImageView;","Landroid/graphics/drawable/Drawable;"),"V");
    /** 8. One number changed in place, same instruction and register. Each value occurs once in its method; anything else stops the build. */
    static final class Literal {
        final String type,method;final Opcode opcode;final int from,to;int hits;
        Literal(String type,String method,Opcode opcode,int from,int to){this.type=type;this.method=method;this.opcode=opcode;this.from=from;this.to=to;}
        boolean at(String type,String method,Instruction i){return this.type.equals(type)&&this.method.equals(method)&&i.getOpcode()==opcode&&value(i)==from;}
    }
    static int value(Instruction i){return ((NarrowLiteralInstruction)i).getNarrowLiteral();}
    static final int PRESSED=Float.floatToIntBits(.94f),FULL=Float.floatToIntBits(1f);
    static final Literal[] LITERALS = {
        // A press no longer shrinks the bar's guide button and the guide card icon (buttons keep their size).
        new Literal("Ldev/neev/ccnc_media/BottomMediaView$9;","onTouch",Opcode.CONST,PRESSED,FULL),
        new Literal("Ldev/neev/ccnc_media/GuideOverlay$1;","onTouch",Opcode.CONST,PRESSED,FULL),
        // Less often on the navigation's main thread: guide card icon 80 -> 200 ms, map point keys 180 -> 250 ms (their listener still acts at once).
        new Literal("Ldev/neev/ccnc_media/GuideOverlay$3;","run",Opcode.CONST_WIDE_16,80,200),
        new Literal("Ldev/neev/ccnc_media/RouteBarView$1;","run",Opcode.CONST_WIDE_16,180,250),
        // The bar over the split map: how old the split's word about its place may be, and how long the answer may take. At a change
        // of day and night, with everything busy, both were too short and the stock bar came through (PrototypeViewport.modePoll).
        new Literal("Ldev/neev/ccnc_media/PrototypeViewport$3;","run",Opcode.CONST_WIDE_16,2500,6000),
        new Literal("Ldev/neev/ccnc_media/PrototypeViewport$3$1;","run",Opcode.CONST_WIDE_16,1500,4000),
    };
    static Literal literal(ClassDef cls,Method m,Instruction i){for(Literal l:LITERALS)if(l.at(cls.getType(),m.getName(),i))return l;return null;}
    static boolean literalType(String type){for(Literal l:LITERALS)if(l.type.equals(type))return true;return false;}
    /**
     * 9. The rear-camera app reports its camera window every 500 ms. When it lost track of the window it kept saying
     * "unknown", which holds back every banner, until the window was added again. The beat now looks for the window
     * again while it is unknown. That look-up ends in the same report, so there is still one report per beat, and a
     * window that is really missing or doubtful stays "unknown".
     */
    static final String CAMERA="Ldev/neev/ccnc_media/CameraVisibilityObserver;",BEAT="Ldev/neev/ccnc_media/CameraVisibilityObserver$1;";
    static int beatHits;
    static boolean beatSite(ClassDef cls,Method m){return cls.getType().equals(BEAT)&&m.getName().equals("run");}
    static boolean calls(Instruction i,String type,String name){
        if(!(i instanceof ReferenceInstruction)||!(((ReferenceInstruction)i).getReference() instanceof MethodReference))return false;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
        return r.getDefiningClass().equals(type)&&r.getName().equals(name);
    }
    /** The base class must still be what this patch was written against: report(), look-up and the watched window. */
    static void checkCamera(DexBackedDexFile base){
        for(ClassDef c:base.getClasses())if(c.getType().equals(CAMERA)){
            String[][] want={{"access$000","publish"},{"lambda$enable$3","observeExisting"}};
            for(String[] w:want){
                int found=0;
                for(Method m:c.getMethods())if(m.getName().equals(w[0])&&m.getParameters().isEmpty()&&m.getReturnType().equals("V")){
                    Iterator<? extends Instruction> i=m.getImplementation().getInstructions().iterator();
                    if(calls(i.next(),CAMERA,w[1])&&i.next().getOpcode()==Opcode.RETURN_VOID&&!i.hasNext())found++;
                }
                if(found!=1)throw new IllegalStateException("camera observer changed: "+w[0]);
            }
            for(Method m:c.getMethods())if(m.getName().equals("access$400")&&m.getParameters().isEmpty()&&m.getReturnType().equals("Ljava/lang/ref/WeakReference;"))return;
        }
        throw new IllegalStateException("camera observer changed: watched window");
    }
    /**
     * 10. Stock classes that are hooked or read by a short name are looked up through StockShape: they must have the
     * shape of firmware 260902 or 261103, and their members are asked for by the name they have there. Otherwise the
     * look-up fails like a missing class, which every one of these methods already handles (the stock method runs as it is).
     */
    static final String SHAPE="Ldev/neev/ccnc_media/StockShape;";
    /** Look-up on Class -> the one of StockShape with the same arguments. */
    static final String[][] ASK={{"forName","forName"},{"getDeclaredField","field"},{"getDeclaredMethod","method"},{"getMethod","open"}};
    static final Map<String,String> LOOKUPS=new TreeMap<>();
    static{
        LOOKUPS.put("Ldev/neev/ccnc_media/UniversalEntry;suppress","{forName=1, method=1}");
        LOOKUPS.put("Ldev/neev/ccnc_media/UniversalEntry;suppressConnectivity","{field=1, forName=2, method=2}");
        LOOKUPS.put("Ldev/neev/ccnc_media/RadioArtBridge;loadSquareLogo","{forName=1, open=2}");
        LOOKUPS.put("Ldev/neev/ccnc_media/StockBtOsdReader;isCurrentBluetoothController","{field=3, forName=3}");
        LOOKUPS.put("Ldev/neev/ccnc_media/StockBtOsdReader$Reader;resolve","{field=4, forName=3}");
        LOOKUPS.put("Ldev/neev/ccnc_media/StockPanelArtworkReader;read","{forName=2}");
        LOOKUPS.put("Ldev/neev/ccnc_media/StockPanelArtworkReader;field","{field=1}");
        LOOKUPS.put("Ldev/neev/ccnc_media/NavigationRenderMode;resolve","{forName=1, method=1}");
        LOOKUPS.put("Ldev/neev/edge/EdgeHandlePager;install","{field=1, forName=2, method=1}");
    }
    static final Map<String,Map<String,Integer>> lookupHits=new TreeMap<>();
    static boolean lookupSite(ClassDef cls,Method m){return LOOKUPS.containsKey(cls.getType()+m.getName());}
    static boolean lookupType(String type){for(String s:LOOKUPS.keySet())if(s.startsWith(type))return true;return false;}
    /** The StockShape method that takes over this look-up on Class, or null. */
    static ImmutableMethodReference ask(Instruction i){
        if(i.getOpcode()!=Opcode.INVOKE_STATIC&&i.getOpcode()!=Opcode.INVOKE_VIRTUAL)return null;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
        if(r.getDefiningClass().equals("Ljava/lang/Class;"))for(String[] a:ASK)if(a[0].equals(r.getName())){
            List<String> types=new ArrayList<>();
            if(i.getOpcode()==Opcode.INVOKE_VIRTUAL)types.add("Ljava/lang/Class;");
            for(CharSequence t:r.getParameterTypes())types.add(t.toString());
            if(types.size()==((Instruction35c)i).getRegisterCount())return new ImmutableMethodReference(SHAPE,a[1],types,r.getReturnType());
        }
        return null;
    }
    /**
     * 11. Navigation log lines are told apart by their line number in the stock source. 261103 has other numbers for
     * two of them; in the same stock function neither firmware has the numbers of the other one.
     */
    static final String[][] LOG_LINES={{": 14088\\]",": (?:14088|14086)\\]"},{": 55973\\]",": (?:55973|55981)\\]"}};
    static final Map<String,Integer> LOG_SITES=new TreeMap<>();
    static{LOG_SITES.put("Ldev/neev/ccnc_media/NavScrollState;",4);LOG_SITES.put("Ldev/neev/ccnc_media/NavLogProbe;",1);}
    static final Map<String,Integer> logHits=new TreeMap<>();
    /** The pattern with both numbers, or null when this is not one of them. */
    static String logLine(ClassDef cls,Instruction i){
        if(!LOG_SITES.containsKey(cls.getType())||i.getOpcode()!=Opcode.CONST_STRING)return null;
        String s=((com.android.tools.smali.dexlib2.iface.reference.StringReference)((ReferenceInstruction)i).getReference()).getString();
        for(String[] l:LOG_LINES)if(s.contains(l[0]))return s.replace(l[0],l[1]);
        return null;
    }
    /** 12. The arrival readout also knows the navigation library of 261103: hash and two addresses come from StockNavi. */
    static final String STOCK_NAVI="Ldev/neev/ccnc_media/StockNavi;",ARRIVAL="Ldev/neev/ccnc_media/ArrivalInfoReader;";
    static int arrivalHits;
    static ImmutableMethodReference arrival(ClassDef cls,Method m,Instruction i){
        if(!cls.getType().equals(ARRIVAL))return null;
        if(m.getName().equals("supported")&&i.getOpcode()==Opcode.INVOKE_VIRTUAL&&calls(i,"Ljava/lang/String;","equals"))
            return new ImmutableMethodReference(STOCK_NAVI,"known",Arrays.asList("Ljava/lang/String;","Ljava/lang/String;"),"Z");
        if(m.getName().equals("read")&&i.getOpcode()==Opcode.CONST_WIDE_32&&(value(i)==73296080||value(i)==73639332))
            return new ImmutableMethodReference(STOCK_NAVI,value(i)==73296080?"services":"remainTimes",Collections.emptyList(),"J");
        return null;
    }
    /** The Bluetooth command bridge calls the stock listener through its AIDL method; replaced from source. */
    static final String BT="Ldev/neev/ccnc_media/StockBtControlBridge";
    static boolean bridge(String type){return type.equals(BT+";")||type.startsWith(BT+"$");}
    /**
     * 13. The swipe on the middle of the bottom bar opens Apps until something is chosen. The navigation handed its own
     * "warm" to the settings app as if it had been chosen, so the default there never counted. Now nothing is handed over
     * when nothing was chosen (syncSettings), and a swipe before the first answer opens Apps too (runSwipe). There the
     * same register is also compared with "warm", so it gets that word again right after the next constant.
     * 1.0.44: the swipe is always the app drawer. runSwipe asks for a key nobody writes, so whatever was chosen once counts as Apps.
     */
    static final String NO_MODE="always-apps";
    static final String SLOT="Ldev/neev/ccnc_media/AppSlot;";
    static int swipeSeedHits,swipeRunHits,swipeModeHits;
    static boolean text(Instruction i,String value){
        return i.getOpcode()==Opcode.CONST_STRING&&value.equals(((com.android.tools.smali.dexlib2.iface.reference.StringReference)((ReferenceInstruction)i).getReference()).getString());
    }
    static boolean swipeSite(ClassDef cls,Method m){return cls.getType().equals(SLOT)&&(m.getName().equals("runSwipe")||m.getName().equals("syncSettings"));}
    static int register(Instruction i){return ((com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)i).getRegisterA();}
    static com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c words(int register,String value){
        return new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c(Opcode.CONST_STRING,register,new com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference(value));
    }
    /**
     * 15. The Bluetooth disconnect notice was thrown away in the settings app of the stock Bluetooth, so the split's
     * "Bluetooth connect/disconnect" choice (stock notice or banner) never got to see one. The filter is no longer put
     * in place: the choice alone decides, and the split keeps the short disconnects back while phones change over.
     */
    static final String DISCONNECT="Ldev/neev/ccnc_media/BluetoothDisconnectNoticeFilter;";
    static int disconnectHits;
    static boolean disconnectSite(ClassDef cls,Method m){return cls.getType().equals(DISCONNECT)&&m.getName().equals("install");}
    /** 16. The theme's own event file got the title and artist of every Bluetooth song. Now a dash stands there; the play state stays. */
    static final String RUNTIME="Ldev/neev/ccnc_media/PanelMediaRuntime;";
    static int songHits;
    static boolean song(ClassDef cls,Method m,Instruction i){
        if(!cls.getType().equals(RUNTIME)||!m.getName().equals("onVerifiedCandidate")||i.getOpcode()!=Opcode.IGET_OBJECT)return false;
        com.android.tools.smali.dexlib2.iface.reference.FieldReference f=(com.android.tools.smali.dexlib2.iface.reference.FieldReference)((ReferenceInstruction)i).getReference();
        return f.getDefiningClass().equals("Ldev/neev/ccnc_media/MediaSnapshot;")&&(f.getName().equals("title")||f.getName().equals("artist"));
    }
    /**
     * 15. The arrival on the bottom bar: at a full hour the navigation leaves the minutes out ("오후 3 시"), which read as
     * no time, and one late answer turned the arrival into a dash. RouteFeed and RouteClock come from source; RouteArrival is new.
     */
    static final String FEED="Ldev/neev/ccnc_media/RouteFeed",CLOCK="Ldev/neev/ccnc_media/RouteClock;",KEEPER="Ldev/neev/ccnc_media/RouteArrival;";
    static boolean route(String type){return type.equals(FEED+";")||type.startsWith(FEED+"$")||type.equals(CLOCK);}
    /**
     * 17. The bar needs navigation's own word that the map is not being moved. A stock popup only pauses navigation, which
     * then does not say it again, so the watch that starts anew goes on from what NavResume heard last. From source.
     */
    static final String MONITOR="Ldev/neev/ccnc_media/NavScrollMonitor";
    static boolean monitor(String type){return type.equals(MONITOR+";")||type.startsWith(MONITOR+"$");}
    static boolean replaced(String type){return sheet(type)||notice(type)||bridge(type)||route(type)||monitor(type);}
    static Method patch(ClassDef cls,Method m){
        List<Site> sites=new ArrayList<>();
        for(Site s:SITES)if(s.type.equals(cls.getType())&&s.method.equals(m.getName()))sites.add(s);
        if(m.getImplementation()==null)return m;
        if(disconnectSite(cls,m)){
            if(!m.getReturnType().equals("V"))throw new IllegalStateException("disconnect filter changed: "+m);
            disconnectHits++;
            return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),
                    new com.android.tools.smali.dexlib2.immutable.ImmutableMethodImplementation(m.getImplementation().getRegisterCount(),
                            Collections.singletonList(new com.android.tools.smali.dexlib2.immutable.instruction.ImmutableInstruction10x(Opcode.RETURN_VOID)),null,null));
        }
        boolean reads=false;for(Instruction i:m.getImplementation().getInstructions())if(uiModeRead(i))reads=true;
        if(cls.getType().equals(POLL))for(Instruction i:m.getImplementation().getInstructions())if(renderCheck(i))reads=true;
        if(HOLD_SITES.contains(cls.getType()))for(Instruction i:m.getImplementation().getInstructions())if(warmerCheck(i))reads=true;
        for(Instruction i:m.getImplementation().getInstructions())if(colorConst(cls.getType(),i))reads=true;
        if(cls.getType().equals(TRANSIENT))for(Instruction i:m.getImplementation().getInstructions())if(noticeWidth(i)||noticeLeft(i)||picture(cls,m,i))reads=true;
        boolean mediaHold=holdSite(cls,m);
        for(Instruction i:m.getImplementation().getInstructions())if(literal(cls,m,i)!=null)reads=true;
        for(Instruction i:m.getImplementation().getInstructions())if(song(cls,m,i))reads=true;
        boolean stock=false;for(Instruction i:m.getImplementation().getInstructions())if(logLine(cls,i)!=null||arrival(cls,m,i)!=null)stock=true;
        if(sites.isEmpty()&&!reads&&!mediaHold&&!settingsSite(cls,m)&&!progressSite(cls,m)&&!beatSite(cls,m)&&!lookupSite(cls,m)&&!stock&&!swipeSite(cls,m)&&!coverSite(cls,m)&&!lookSite(cls,m)&&!bandShow(cls,m)&&!bandDraw(cls,m))return m;
        MutableMethodImplementation impl=new MutableMethodImplementation(m.getImplementation());
        ImmutableMethodReference mode=new ImmutableMethodReference(STYLE,"uiMode",Collections.singletonList("I"),"I");
        for(int i=0;i<impl.getInstructions().size();i++){
            Instruction insn=impl.getInstructions().get(i);
            if(!uiModeRead(insn))continue;
            int reg=((Instruction22c)insn).getRegisterA();
            impl.addInstruction(i+1,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,reg,1,mode));
            impl.addInstruction(i+2,new BuilderInstruction11x(Opcode.MOVE_RESULT,reg));
            uiModeHits.merge(cls.getType(),1,Integer::sum);i+=2;
        }
        for(int i=0;i<impl.getInstructions().size();i++)if(song(cls,m,impl.getInstructions().get(i))){
            impl.replaceInstruction(i,words(((Instruction22c)impl.getInstructions().get(i)).getRegisterA(),"-"));songHits++;
        }
        if(cls.getType().equals(POLL)){
            ImmutableMethodReference resume=new ImmutableMethodReference(RESUME,"normalMap",Collections.singletonList("Ljava/lang/Integer;"),"Z");
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                if(!renderCheck(insn))continue;
                Instruction35c c=(Instruction35c)insn;
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,1,c.getRegisterC(),0,0,0,0,resume));
                retargetHits++;
            }
        }
        if(lookupSite(cls,m)){
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                ImmutableMethodReference shape=ask(insn);
                if(shape==null)continue;
                Instruction35c c=(Instruction35c)insn;
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,c.getRegisterCount(),c.getRegisterC(),c.getRegisterD(),c.getRegisterE(),0,0,shape));
                lookupHits.computeIfAbsent(cls.getType()+m.getName(),k->new TreeMap<>()).merge(shape.getName(),1,Integer::sum);
            }
        }
        if(stock){
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                String line=logLine(cls,insn);
                ImmutableMethodReference navi=arrival(cls,m,insn);
                if(line!=null){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c(Opcode.CONST_STRING,((com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)insn).getRegisterA(),new com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference(line)));
                    logHits.merge(cls.getType(),1,Integer::sum);
                }else if(navi!=null&&insn.getOpcode()==Opcode.INVOKE_VIRTUAL){
                    Instruction35c c=(Instruction35c)insn;
                    impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,2,c.getRegisterC(),c.getRegisterD(),0,0,0,navi));
                    arrivalHits++;
                }else if(navi!=null){
                    impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,navi));
                    impl.addInstruction(i+1,new BuilderInstruction11x(Opcode.MOVE_RESULT_WIDE,((com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)insn).getRegisterA()));
                    arrivalHits++;
                }
            }
        }
        if(HOLD_SITES.contains(cls.getType())){
            ImmutableMethodReference hold=new ImmutableMethodReference(RESUME,"hold",Collections.singletonList("Landroid/content/ComponentName;"),"Z");
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                if(!warmerCheck(insn))continue;
                Instruction35c c=(Instruction35c)insn;
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,1,c.getRegisterC(),0,0,0,0,hold));
                holdHits++;
            }
        }
        if(cls.getType().equals(TRANSIENT)){
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction insn=impl.getInstructions().get(i);
                if(noticeWidth(insn)){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21s(Opcode.CONST_16,((com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction21s)insn).getRegisterA(),470));
                    noticeWidthHits++;
                }else if(noticeLeft(insn)){
                    com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22s a=(com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction22s)insn;
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22s(Opcode.ADD_INT_LIT16,a.getRegisterA(),a.getRegisterB(),-470));
                    noticeLeftHits++;
                }else if(picture(cls,m,insn)){
                    Instruction35c c=(Instruction35c)insn;
                    impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,2,c.getRegisterC(),c.getRegisterD(),0,0,0,PICTURE));
                    pictureHits++;
                }
            }
        }
        if(coverSite(cls,m))for(int i=1;i<impl.getInstructions().size()-1;i++){
            if(!melon(cls,m,impl.getInstructions().get(i)))continue;
            Instruction mode0=impl.getInstructions().get(i-1),test=impl.getInstructions().get(i+1);
            int reg=register(mode0);
            if(mode0.getOpcode()!=Opcode.MOVE_RESULT&&mode0.getOpcode()!=Opcode.IGET||test.getOpcode()!=Opcode.IF_NE&&test.getOpcode()!=Opcode.IF_EQ||register(test)!=reg
                    ||((com.android.tools.smali.dexlib2.iface.instruction.TwoRegisterInstruction)test).getRegisterB()!=register(impl.getInstructions().get(i))||!coverHits.add(cls.getType()+m.getName()))throw new IllegalStateException("cover check changed in "+m);
            impl.addInstruction(i,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,reg,1,COVER_MODE));
            impl.addInstruction(i+1,new BuilderInstruction11x(Opcode.MOVE_RESULT,reg));i+=2;
        }
        ImmutableMethodReference color=new ImmutableMethodReference(STYLE,"color",Collections.singletonList("I"),"I");
        for(int i=0;i<impl.getInstructions().size();i++){
            Instruction insn=impl.getInstructions().get(i);
            if(!colorConst(cls.getType(),insn))continue;
            int reg=((Instruction31i)insn).getRegisterA();
            impl.addInstruction(i+1,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,reg,1,color));
            impl.addInstruction(i+2,new BuilderInstruction11x(Opcode.MOVE_RESULT,reg));
            colorHits.merge(cls.getType(),1,Integer::sum);i+=2;
        }
        for(int i=0;i<impl.getInstructions().size();i++){
            Instruction insn=impl.getInstructions().get(i);
            if(insn.getOpcode()!=Opcode.CONST_HIGH16)continue;
            Instruction21ih c=(Instruction21ih)insn;
            for(Site s:sites){
                if(c.getNarrowLiteral()!=Float.floatToIntBits(s.from))continue;
                Instruction next=i+1<impl.getInstructions().size()?impl.getInstructions().get(i+1):null;
                if(!nextMatches(next,s.next))throw new IllegalStateException("Unexpected use after "+s.from+" in "+s.type+s.method);
                ImmutableMethodReference call=new ImmutableMethodReference(STYLE,s.call,Collections.emptyList(),"F");
                impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,call));
                impl.addInstruction(i+1,new BuilderInstruction11x(Opcode.MOVE_RESULT,c.getRegisterA()));
                s.hits++;i++;break;
            }
        }
        if(literalType(cls.getType())){
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction x=impl.getInstructions().get(i);
                Literal l=literal(cls,m,x);
                if(l==null)continue;
                int reg=((com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)x).getRegisterA();
                impl.replaceInstruction(i,l.opcode==Opcode.CONST?new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31i(l.opcode,reg,l.to)
                        :new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21s(l.opcode,reg,l.to));
                l.hits++;
            }
        }
        if(swipeSite(cls,m)){
            int register=-1;
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction x=impl.getInstructions().get(i);
                if(m.getName().equals("runSwipe")&&text(x,"mode")){impl.replaceInstruction(i,words(register(x),NO_MODE));swipeModeHits++;}
                if(text(x,"warm")){
                    if(register>=0)throw new IllegalStateException("swipe default changed in "+m);
                    register=register(x);
                    if(m.getName().equals("runSwipe"))impl.replaceInstruction(i,words(register,"apps"));
                    else{impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n(Opcode.CONST_4,register,0));swipeSeedHits++;}
                }else if(register>=0&&m.getName().equals("runSwipe")&&swipeRunHits==0&&text(x,"none")){
                    // Both ways into the comparisons pass this constant.
                    if(register(x)==register)throw new IllegalStateException("swipe registers changed");
                    impl.addInstruction(i+1,words(register,"warm"));swipeRunHits++;break;
                }
            }
        }
        if(beatSite(cls,m)){
            if(!calls(impl.getInstructions().get(0),CAMERA,"access$000")||!calls(impl.getInstructions().get(1),CAMERA,"access$100")||m.getImplementation().getRegisterCount()<2)
                throw new IllegalStateException("camera beat changed");
            com.android.tools.smali.dexlib2.builder.Label report=impl.newLabelForIndex(0),next=impl.newLabelForIndex(1);
            impl.addInstruction(0,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,new ImmutableMethodReference(CAMERA,"access$400",Collections.emptyList(),"Ljava/lang/ref/WeakReference;")));
            impl.addInstruction(1,new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,0));
            impl.addInstruction(2,new BuilderInstruction35c(Opcode.INVOKE_VIRTUAL,1,0,0,0,0,0,new ImmutableMethodReference("Ljava/lang/ref/WeakReference;","get",Collections.emptyList(),"Ljava/lang/Object;")));
            impl.addInstruction(3,new BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT,0));
            impl.addInstruction(4,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t(Opcode.IF_NEZ,0,report));
            impl.addInstruction(5,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,new ImmutableMethodReference(CAMERA,"lambda$enable$3",Collections.emptyList(),"V")));
            impl.addInstruction(6,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10t(Opcode.GOTO,next));
            beatHits++;
        }
        if(progressSite(cls,m)){
            // 7. Playback line on the bar's media area: 3 px -> 6 px (4 px, the stock ccNC thickness, read as too thin on the car).
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction x=impl.getInstructions().get(i);
                if(x.getOpcode()==Opcode.CONST_HIGH16&&((Instruction21ih)x).getNarrowLiteral()==0x40400000){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21ih(Opcode.CONST_HIGH16,((Instruction21ih)x).getRegisterA(),0x40C00000));
                    progressHits++;
                }
            }
        }
        if(settingsSite(cls,m)){
            // 6. The round button's "Setting" opens the merged theme settings app (was the hidden dev.neev.ccnc.settings).
            for(int i=0;i<impl.getInstructions().size();i++){
                Instruction x=impl.getInstructions().get(i);
                if(x.getOpcode()==Opcode.CONST_STRING&&"dev.neev.ccnc.settings".equals(((com.android.tools.smali.dexlib2.iface.reference.StringReference)((ReferenceInstruction)x).getReference()).getString())){
                    impl.replaceInstruction(i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c(Opcode.CONST_STRING,((com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction)x).getRegisterA(),new com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference("kr.blackr.customsplit")));
                    settingsHits++;
                }
            }
        }
        if(lookSite(cls,m))look(impl,m);
        if(bandShow(cls,m))for(int i=0;i<impl.getInstructions().size();i++){
            ImmutableMethodReference to=band(cls,m,impl.getInstructions().get(i));if(to==null)continue;
            Instruction35c x=(Instruction35c)impl.getInstructions().get(i);if(!bandHits.add(to.getName()))throw new IllegalStateException("volume window changed: "+m);
            impl.replaceInstruction(i,new BuilderInstruction35c(Opcode.INVOKE_STATIC,x.getRegisterCount(),x.getRegisterC(),x.getRegisterD(),x.getRegisterE(),x.getRegisterF(),x.getRegisterG(),to));
        }
        if(bandDraw(cls,m)){
            com.android.tools.smali.dexlib2.builder.Label rest=impl.newLabelForIndex(0);
            impl.addInstruction(0,new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE,impl.getRegisterCount()-2,2,BAND_DRAW));
            impl.addInstruction(1,new BuilderInstruction11x(Opcode.MOVE_RESULT,0));
            impl.addInstruction(2,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t(Opcode.IF_EQZ,0,rest));
            impl.addInstruction(3,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x(Opcode.RETURN_VOID));
            bandDrawHits++;
        }
        if(mediaHold){
            // 5. Long press on the media area: MediaHold.touch(this,event) first; true = used up, return true.
            int self=impl.getRegisterCount()-2;
            com.android.tools.smali.dexlib2.builder.Label rest=impl.newLabelForIndex(0);
            impl.addInstruction(0,new BuilderInstruction35c(Opcode.INVOKE_STATIC,2,self,self+1,0,0,0,new ImmutableMethodReference(HOLD,"touch",Arrays.asList("Landroid/view/View;","Landroid/view/MotionEvent;"),"Z")));
            impl.addInstruction(1,new BuilderInstruction11x(Opcode.MOVE_RESULT,0));
            impl.addInstruction(2,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t(Opcode.IF_EQZ,0,rest));
            impl.addInstruction(3,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11n(Opcode.CONST_4,0,1));
            impl.addInstruction(4,new BuilderInstruction11x(Opcode.RETURN,0));
            holdPatchHits++;
        }
        return new ImmutableMethod(m.getDefiningClass(),m.getName(),m.getParameters(),m.getReturnType(),
                m.getAccessFlags(),m.getAnnotations(),m.getHiddenApiRestrictions(),impl);
    }
    /**
     * 19. The stock navigation in its ccNC look has a bar of its own and other keys at the stock places (NaviLook). While it
     * is on, the bar is not put up (with it go the expand button on the turn box, the media notice inside navigation, the
     * map point keys and their cover), neither are the arrival line and the map keys, and the split screen's question
     * whether a bar is there gets NaviLook's answer. Each method first asks NaviLook.on(); everything after that is as before.
     */
    static final String LOOK="Ldev/neev/ccnc_media/NaviLook;",SURFACE="Ldev/neev/ccnc_media/BottomBarSurface;";
    static final Map<String,Integer> LOOK_SITES=new TreeMap<>();
    static{LOOK_SITES.put("tryAttach",4);LOOK_SITES.put("updateArrivalVisibility",4);LOOK_SITES.put("isCustomSplitBarVisible",10);}
    static final Set<String> lookHits=new TreeSet<>();
    static boolean lookSite(ClassDef cls,Method m){return cls.getType().equals(SURFACE)&&LOOK_SITES.containsKey(m.getName())&&m.getParameterTypes().isEmpty();}
    static final ImmutableMethodReference LOOK_ON=new ImmutableMethodReference(LOOK,"on",Collections.emptyList(),"Z"),
        LOOK_BAR=new ImmutableMethodReference(LOOK,"bar",Arrays.asList("Landroid/app/Activity;","Z","Z","Z"),"Z");
    static final String[] LOOK_FIELDS={"activity","wanted","navigationScreenAllowed","customSplitPreserved"};
    static void look(MutableMethodImplementation impl,Method m){
        int self=impl.getRegisterCount()-1;boolean asked=m.getName().equals("isCustomSplitBarVisible");
        if(self<4||self>15||!m.getReturnType().equals(asked?"Z":"V")||!lookHits.add(m.getName()))throw new IllegalStateException("bar surface changed: "+m);
        com.android.tools.smali.dexlib2.builder.Label rest=impl.newLabelForIndex(0);
        impl.addInstruction(0,new BuilderInstruction35c(Opcode.INVOKE_STATIC,0,0,0,0,0,0,LOOK_ON));
        impl.addInstruction(1,new BuilderInstruction11x(Opcode.MOVE_RESULT,0));
        impl.addInstruction(2,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t(Opcode.IF_EQZ,0,rest));
        if(!asked){impl.addInstruction(3,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x(Opcode.RETURN_VOID));return;}
        for(int i=0;i<4;i++)impl.addInstruction(3+i,new com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22c(i==0?Opcode.IGET_OBJECT:Opcode.IGET_BOOLEAN,i,self,
                new com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference(SURFACE,LOOK_FIELDS[i],i==0?"Landroid/app/Activity;":"Z")));
        impl.addInstruction(7,new BuilderInstruction35c(Opcode.INVOKE_STATIC,4,0,1,2,3,0,LOOK_BAR));
        impl.addInstruction(8,new BuilderInstruction11x(Opcode.MOVE_RESULT,0));
        impl.addInstruction(9,new BuilderInstruction11x(Opcode.RETURN,0));
    }
    /**
     * 20. The volume window in the notices' ccNC style (VolumeBand). Panel.onDraw first asks VolumeBand.draw(); the window's
     * addView / updateViewLayout and its time go through VolumeBand, which passes them on unchanged in every other style.
     */
    static final String BAND="Ldev/neev/ccnc_media/VolumeBand;",VOLUME="Ldev/neev/ccnc_media/VolumePanelHook$";
    static final ImmutableMethodReference BAND_DRAW=new ImmutableMethodReference(BAND,"draw",Arrays.asList(VOLUME+"Panel;","Landroid/graphics/Canvas;"),"Z");
    static final Map<String,ImmutableMethodReference> BAND_CALLS=new TreeMap<>();
    static{
        List<String> window=Arrays.asList("Landroid/view/WindowManager;","Landroid/view/View;","Landroid/view/ViewGroup$LayoutParams;");
        BAND_CALLS.put("Landroid/view/WindowManager;->addView",new ImmutableMethodReference(BAND,"add",window,"V"));
        BAND_CALLS.put("Landroid/view/WindowManager;->updateViewLayout",new ImmutableMethodReference(BAND,"update",window,"V"));
        BAND_CALLS.put("Landroid/os/Handler;->postDelayed",new ImmutableMethodReference(BAND,"later",Arrays.asList("Landroid/os/Handler;","Ljava/lang/Runnable;","J"),"Z"));
    }
    static final Set<String> bandHits=new TreeSet<>();static int bandDrawHits;
    static boolean bandDraw(ClassDef cls,Method m){return cls.getType().equals(VOLUME+"Panel;")&&m.getName().equals("onDraw");}
    static boolean bandShow(ClassDef cls,Method m){return cls.getType().equals(VOLUME+"State;")&&m.getName().equals("show");}
    static ImmutableMethodReference band(ClassDef cls,Method m,Instruction i){
        if(!bandShow(cls,m)||i.getOpcode()!=Opcode.INVOKE_INTERFACE&&i.getOpcode()!=Opcode.INVOKE_VIRTUAL)return null;
        MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();return BAND_CALLS.get(r.getDefiningClass()+"->"+r.getName());
    }
    static final String HOLD="Ldev/neev/ccnc_media/MediaHold;";
    static int holdPatchHits,settingsHits,progressHits;
    static boolean progressSite(ClassDef cls,Method m){return cls.getType().equals("Ldev/neev/ccnc_media/BottomMediaView;")&&m.getName().equals("dispatchDraw");}
    static boolean settingsSite(ClassDef cls,Method m){return cls.getType().equals("Ldev/neev/ccnc_media/AppSlot;")&&m.getName().equals("showSettings");}
    static boolean holdSite(ClassDef cls,Method m){return cls.getType().equals("Ldev/neev/ccnc_media/BottomMediaView;")&&m.getName().equals("onTouchEvent");}
    static byte[] canonical(ClassDef cls)throws Exception{
        DexPool pool=new DexPool(Opcodes.forApi(19));pool.internClass(cls);
        MemoryDataStore data=new MemoryDataStore();pool.writeTo(data);return data.getData();
    }
    static boolean target(String type){if(type.equals(VOLUME+"State;")||coverType(type)||type.equals(SURFACE)||type.equals(DISCONNECT)||type.equals(RUNTIME)||literalType(type)||type.equals(BEAT)||lookupType(type)||LOG_SITES.containsKey(type)||type.equals(ARRIVAL))return true;if(type.equals(POLL)||HOLD_SITES.contains(type)||type.equals(TRANSIENT))return true;if(UI_MODE.containsKey(type)||COLOR_SITES.containsKey(type))return true;for(Site s:SITES)if(s.type.equals(type))return true;return false;}
    public static void main(String[] args)throws Exception{
        Opcodes op=Opcodes.forApi(19);
        DexBackedDexFile base=DexFileFactory.loadDexFile(new File(args[0]),op);
        DexBackedDexFile added=DexFileFactory.loadDexFile(new File(args[1]),op);
        checkCamera(base);
        DexPool pool=new DexPool(op);
        Set<String> addedTypes=new HashSet<>();
        for(ClassDef cls:added.getClasses()){
            if(!cls.getType().equals(STYLE)&&!cls.getType().startsWith("Ldev/neev/ccnc_media/NavResume")&&!cls.getType().equals(SHAPE)&&!cls.getType().equals(STOCK_NAVI)&&!cls.getType().equals(KEEPER)&&!cls.getType().equals(LOOK)&&!cls.getType().equals(BAND)&&!cls.getType().startsWith(BAND.replace(";","$"))&&!replaced(cls.getType())&&!cls.getType().startsWith("Ldev/neev/ccnc_media/MediaHold"))throw new IllegalStateException("Unexpected replacement "+cls.getType());
            addedTypes.add(cls.getType());pool.internClass(cls);
        }
        if(!addedTypes.contains(RESUME)||!addedTypes.contains(LOOK)||!addedTypes.contains(BAND)||!addedTypes.contains(STYLE)||!addedTypes.contains(SHEET+";")||!addedTypes.contains(SHEET+"$Listener;")||!addedTypes.contains(NOTICE+";")||!addedTypes.contains(POLICY)||!addedTypes.contains(COVER)||!addedTypes.contains(SHAPE)||!addedTypes.contains(STOCK_NAVI)||!addedTypes.contains(BT+";")||!addedTypes.contains(FEED+";")||!addedTypes.contains(CLOCK)||!addedTypes.contains(KEEPER)||!addedTypes.contains(MONITOR+";")||!addedTypes.contains(MONITOR+"$Sink;"))throw new IllegalStateException("Missing replacement classes");
        for(ClassDef cls:base.getClasses()){
            if(replaced(cls.getType()))continue;
            if(addedTypes.contains(cls.getType()))throw new IllegalStateException("Duplicate "+cls.getType());
            if(!target(cls.getType())){pool.internClass(cls);continue;}
            List<Method> direct=new ArrayList<>(),virtual=new ArrayList<>();
            for(Method m:cls.getDirectMethods())direct.add(patch(cls,m));
            for(Method m:cls.getVirtualMethods())virtual.add(patch(cls,m));
            pool.internClass(new ImmutableClassDef(cls.getType(),cls.getAccessFlags(),cls.getSuperclass(),cls.getInterfaces(),
                    cls.getSourceFile(),cls.getAnnotations(),cls.getStaticFields(),cls.getInstanceFields(),direct,virtual));
        }
        for(Site s:SITES)if(s.hits!=s.expected)throw new IllegalStateException(s.type+s.method+" "+s.from+" hits="+s.hits);
        for(Literal l:LITERALS)if(l.hits!=1)throw new IllegalStateException(l.type+l.method+" "+l.from+" hits="+l.hits);
        if(!lookHits.equals(LOOK_SITES.keySet()))throw new IllegalStateException("navigation look "+lookHits+" expected "+LOOK_SITES.keySet());
        if(bandDrawHits!=1||!bandHits.toString().equals("[add, later, update]"))throw new IllegalStateException("volume band "+bandDrawHits+" "+bandHits);
        if(songHits!=2)throw new IllegalStateException("song in the event file "+songHits+" expected 2");
        if(disconnectHits!=1)throw new IllegalStateException("disconnect filter "+disconnectHits+" expected 1");
        if(beatHits!=1)throw new IllegalStateException("camera beat "+beatHits+" expected 1");
        if(swipeSeedHits!=1||swipeRunHits!=1||swipeModeHits!=1)throw new IllegalStateException("swipe default "+swipeSeedHits+" "+swipeRunHits+" expected 1 and 1");
        if(holdHits!=2)throw new IllegalStateException("bar holds "+holdHits+" expected 2");
        if(noticeWidthHits!=1||noticeLeftHits!=1)throw new IllegalStateException("notice width "+noticeWidthHits+" left "+noticeLeftHits+" expected 1 and 1");
        if(pictureHits!=1||!coverHits.equals(COVER_SITES))throw new IllegalStateException("USB covers "+pictureHits+" "+coverHits);
        if(progressHits!=1)throw new IllegalStateException("progress line "+progressHits);
        if(settingsHits!=1)throw new IllegalStateException("settings target "+settingsHits);
        if(holdPatchHits!=1||!addedTypes.contains(HOLD))throw new IllegalStateException("media hold patch "+holdPatchHits);
        if(!lookupHits.toString().equals(LOOKUPS.toString()))throw new IllegalStateException("stock look-ups "+lookupHits+" expected "+LOOKUPS);
        if(!logHits.equals(LOG_SITES))throw new IllegalStateException("log lines "+logHits+" expected "+LOG_SITES);
        if(arrivalHits!=3)throw new IllegalStateException("arrival readout "+arrivalHits+" expected 3");
        if(retargetHits!=1)throw new IllegalStateException("render-mode checks "+retargetHits+" expected 1");
        if(!colorHits.equals(COLOR_SITES))throw new IllegalStateException("color consts "+colorHits+" expected "+COLOR_SITES);
        if(!uiModeHits.equals(UI_MODE))throw new IllegalStateException("uiMode reads "+uiModeHits+" expected "+UI_MODE);
        File out=new File(args[2]);
        FileDataStore store=new FileDataStore(out);
        try{pool.writeTo(store);}finally{store.close();}
        verify(base,DexFileFactory.loadDexFile(out,op),added);
    }
    static void verify(DexBackedDexFile before,DexBackedDexFile after,DexBackedDexFile added)throws Exception{
        Map<String,ClassDef> next=new HashMap<>();
        for(ClassDef c:after.getClasses())next.put(c.getType(),c);
        // The callers' view of the replaced classes must stay the same.
        for(String type:new String[]{SHEET+";",BT+";"}){
            ClassDef old=null,now=next.get(type);
            for(ClassDef c:before.getClasses())if(c.getType().equals(type))old=c;
            for(Method m:old.getMethods())if((m.getAccessFlags()&1)!=0){
                boolean found=false;for(Method n:now.getMethods())if(n.equals(m))found=true;
                if(!found)throw new IllegalStateException("Public method missing: "+m);
            }
        }
        // Classes that stay use the watch inside the package.
        for(String type:new String[]{MONITOR+";",MONITOR+"$Sink;"}){
            Set<String> old=new TreeSet<>(),now=new TreeSet<>();
            for(ClassDef c:before.getClasses())if(c.getType().equals(type))for(Method m:c.getMethods())if((m.getAccessFlags()&0x1002)==0)old.add(m.getAccessFlags()+m.toString());
            for(Method m:next.get(type).getMethods())if((m.getAccessFlags()&0x1002)==0)now.add(m.getAccessFlags()+m.toString());
            if(old.isEmpty()||!old.equals(now))throw new IllegalStateException(type+" was "+old+", is "+now);
        }
        int unchanged=0,patched=0;
        for(ClassDef c:before.getClasses()){
            if(replaced(c.getType()))continue;
            ClassDef d=next.get(c.getType());
            if(d==null)throw new IllegalStateException("Missing "+c.getType());
            boolean same=Arrays.equals(canonical(c),canonical(d));
            if(same==target(c.getType()))throw new IllegalStateException((same?"Unpatched ":"Unexpected change in ")+c.getType());
            if(same){unchanged++;continue;}
            patched++;
            for(Method m:c.getMethods()){
                Method n=null;for(Method x:d.getMethods())if(x.equals(m))n=x;
                List<Instruction> a=new ArrayList<>(),b=new ArrayList<>();
                if(m.getImplementation()!=null)for(Instruction i:m.getImplementation().getInstructions())a.add(i);
                if(n.getImplementation()!=null)for(Instruction i:n.getImplementation().getInstructions())b.add(i);
                int j=0;
                if(disconnectSite(c,m)){
                    if(b.size()!=1||b.get(0).getOpcode()!=Opcode.RETURN_VOID)throw new IllegalStateException("disconnect filter still there");
                    System.out.println("  "+c.getType()+"->"+m.getName()+": nothing, the notice goes its way");
                    continue;
                }
                if(holdSite(c,m)){
                    MethodReference r=(MethodReference)((ReferenceInstruction)b.get(0)).getReference();
                    if(!r.getDefiningClass().equals(HOLD)||b.get(1).getOpcode()!=Opcode.MOVE_RESULT||b.get(2).getOpcode()!=Opcode.IF_EQZ||b.get(3).getOpcode()!=Opcode.CONST_4||b.get(4).getOpcode()!=Opcode.RETURN)throw new IllegalStateException("media hold prologue missing");
                    System.out.println("  "+c.getType()+"->"+m.getName()+": MediaHold.touch() first");
                    j=5;
                }
                if(lookSite(c,m)){
                    j=LOOK_SITES.get(m.getName());
                    if(b.size()!=a.size()+j||!((ReferenceInstruction)b.get(0)).getReference().equals(LOOK_ON)||b.get(1).getOpcode()!=Opcode.MOVE_RESULT||b.get(2).getOpcode()!=Opcode.IF_EQZ
                            ||b.get(j-1).getOpcode()!=(j==4?Opcode.RETURN_VOID:Opcode.RETURN))throw new IllegalStateException("navigation look not asked in "+m);
                    int to=0,at=0;for(int i=0;i<j;i++){if(i==2)to=at+((OffsetInstruction)b.get(i)).getCodeOffset();at+=b.get(i).getCodeUnits();}
                    if(to!=at)throw new IllegalStateException("navigation look branch wrong in "+m);
                    System.out.println("  "+c.getType()+"->"+m.getName()+": NaviLook.on() first");
                }
                if(bandDraw(c,m)){
                    if(b.get(0).getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!((ReferenceInstruction)b.get(0)).getReference().equals(BAND_DRAW)||b.get(1).getOpcode()!=Opcode.MOVE_RESULT||b.get(2).getOpcode()!=Opcode.IF_EQZ
                            ||b.get(3).getOpcode()!=Opcode.RETURN_VOID||((OffsetInstruction)b.get(2)).getCodeOffset()!=b.get(2).getCodeUnits()+b.get(3).getCodeUnits())throw new IllegalStateException("volume band not asked in "+m);
                    System.out.println("  "+c.getType()+"->"+m.getName()+": VolumeBand.draw() first");
                    j=4;
                }
                if(beatSite(c,m)){
                    if(!calls(b.get(0),CAMERA,"access$400")||b.get(4).getOpcode()!=Opcode.IF_NEZ||!calls(b.get(5),CAMERA,"lambda$enable$3")||b.get(6).getOpcode()!=Opcode.GOTO
                            ||!calls(b.get(7),CAMERA,"access$000")||!calls(b.get(8),CAMERA,"access$100"))throw new IllegalStateException("camera beat not patched");
                    int toReport=0,toNext=0,at=0;
                    for(int i=0;i<b.size();i++){if(i==4)toReport=at+((OffsetInstruction)b.get(i)).getCodeOffset();if(i==6)toNext=at+((OffsetInstruction)b.get(i)).getCodeOffset();
                        if(i==7&&toReport!=at||i==8&&toNext!=at)throw new IllegalStateException("camera beat branches wrong");at+=b.get(i).getCodeUnits();}
                    System.out.println("  "+c.getType()+"->"+m.getName()+": looks for the camera window again while unknown");
                    j=7;
                }
                for(int i=0;i<a.size();i++,j++){
                    Instruction x=a.get(i),y=b.get(j);
                    if(literalType(c.getType())&&x.getOpcode()==y.getOpcode()&&x instanceof NarrowLiteralInstruction){
                        Literal l=literal(c,m,x);
                        if(value(y)!=(l==null?value(x):l.to))throw new IllegalStateException("Unexpected number in "+m);
                        if(l!=null)System.out.println("  "+c.getType()+"->"+m.getName()+": "+(l.opcode==Opcode.CONST?Float.intBitsToFloat(l.from)+" -> "+Float.intBitsToFloat(l.to):l.from+" -> "+l.to+" ms"));
                    }
                    if(song(c,m,x)){
                        if(!text(y,"-")||register(x)!=register(y))throw new IllegalStateException("song still written in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": song -> -");
                        continue;
                    }
                    if(swipeSite(c,m)&&m.getName().equals("runSwipe")&&text(x,"mode")){
                        if(!text(y,NO_MODE)||register(x)!=register(y))throw new IllegalStateException("swipe still asks for a mode in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": always Apps");
                        continue;
                    }
                    if(swipeSite(c,m)&&text(x,"warm")){
                        if(register(x)!=register(y)||!(m.getName().equals("runSwipe")?text(y,"apps"):y.getOpcode()==Opcode.CONST_4&&value(y)==0))throw new IllegalStateException("swipe default not changed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": "+(m.getName().equals("runSwipe")?"nothing chosen -> Apps":"nothing chosen -> says so"));
                        continue;
                    }
                    if(swipeSite(c,m)&&m.getName().equals("runSwipe")&&text(x,"none")){
                        if(!text(y,"none")||!text(b.get(++j),"warm"))throw new IllegalStateException("swipe comparison lost in "+m);
                        continue;
                    }
                    if(band(c,m,x)!=null){
                        Instruction35c p=(Instruction35c)x,q=(Instruction35c)y;
                        if(y.getOpcode()!=Opcode.INVOKE_STATIC||!q.getReference().equals(band(c,m,x))||p.getRegisterCount()!=q.getRegisterCount()||p.getRegisterC()!=q.getRegisterC()||p.getRegisterD()!=q.getRegisterD()||p.getRegisterE()!=q.getRegisterE()||p.getRegisterF()!=q.getRegisterF())throw new IllegalStateException("volume window not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": "+((MethodReference)p.getReference()).getName()+" -> VolumeBand."+band(c,m,x).getName()+"()");
                        continue;
                    }
                    if(picture(c,m,x)){
                        Instruction35c p=(Instruction35c)x,q=(Instruction35c)y;
                        if(y.getOpcode()!=Opcode.INVOKE_STATIC||!q.getReference().equals(PICTURE)||p.getRegisterC()!=q.getRegisterC()||p.getRegisterD()!=q.getRegisterD())throw new IllegalStateException("picture not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": picture -> GlobalMediaNotice.navigationPicture()");
                        continue;
                    }
                    if(melon(c,m,x)){
                        if(y.getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!((ReferenceInstruction)y).getReference().equals(COVER_MODE)||b.get(j+1).getOpcode()!=Opcode.MOVE_RESULT||!melon(c,m,b.get(j+2)))throw new IllegalStateException("cover check not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": Melon's cover check takes USB too");
                        j+=2;continue;
                    }
                    if(x.getOpcode()==y.getOpcode()&&warmerCheck(x)){
                        MethodReference r=(MethodReference)((ReferenceInstruction)y).getReference();
                        if(!r.getDefiningClass().equals(RESUME)||!r.getName().equals("hold"))throw new IllegalStateException("bar hold not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": bar hold -> NavResume.hold()");
                        continue;
                    }
                    if(lookupSite(c,m)&&ask(x)!=null){
                        Instruction35c p=(Instruction35c)x,q=(Instruction35c)y;
                        if(y.getOpcode()!=Opcode.INVOKE_STATIC||!q.getReference().equals(ask(x))||p.getRegisterCount()!=q.getRegisterCount()||p.getRegisterC()!=q.getRegisterC()||p.getRegisterD()!=q.getRegisterD()||p.getRegisterE()!=q.getRegisterE())throw new IllegalStateException("stock look-up not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": Class."+((MethodReference)p.getReference()).getName()+" -> StockShape."+ask(x).getName()+"()");
                        continue;
                    }
                    if(logLine(c,x)!=null){
                        if(y.getOpcode()!=Opcode.CONST_STRING||!logLine(c,x).equals(((com.android.tools.smali.dexlib2.iface.reference.StringReference)((ReferenceInstruction)y).getReference()).getString()))throw new IllegalStateException("log line not changed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": log line numbers of both firmwares");
                        continue;
                    }
                    if(arrival(c,m,x)!=null){
                        if(y.getOpcode()!=Opcode.INVOKE_STATIC||!((ReferenceInstruction)y).getReference().equals(arrival(c,m,x)))throw new IllegalStateException("arrival readout not routed in "+m);
                        if(x.getOpcode()==Opcode.CONST_WIDE_32&&b.get(++j).getOpcode()!=Opcode.MOVE_RESULT_WIDE)throw new IllegalStateException("address not taken in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": StockNavi."+arrival(c,m,x).getName()+"()");
                        continue;
                    }
                    if(x.getOpcode()==y.getOpcode()&&renderCheck(x)){
                        MethodReference r=(MethodReference)((ReferenceInstruction)y).getReference();
                        if(!r.getDefiningClass().equals(RESUME)||!r.getName().equals("normalMap"))throw new IllegalStateException("render check not routed in "+m);
                        System.out.println("  "+c.getType()+"->"+m.getName()+": render mode -> NavResume.normalMap()");
                        continue;
                    }
                    if(x.getOpcode()==y.getOpcode()){
                        if(colorConst(c.getType(),x)){
                            Instruction call=b.get(j+1),move=b.get(j+2);
                            if(call.getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!"color".equals(((MethodReference)((ReferenceInstruction)call).getReference()).getName())||move.getOpcode()!=Opcode.MOVE_RESULT)
                                throw new IllegalStateException("color not wrapped in "+m);
                            j+=2;
                        }
                        if(uiModeRead(x)){
                            Instruction call=b.get(j+1),move=b.get(j+2);
                            if(call.getOpcode()!=Opcode.INVOKE_STATIC_RANGE||!"uiMode".equals(((MethodReference)((ReferenceInstruction)call).getReference()).getName())||move.getOpcode()!=Opcode.MOVE_RESULT)
                                throw new IllegalStateException("uiMode not wrapped in "+m);
                            System.out.println("  "+c.getType()+"->"+m.getName()+": uiMode -> UiStyle.uiMode()");
                            j+=2;
                        }
                        continue;
                    }
                    if(x.getOpcode()!=Opcode.CONST_HIGH16||y.getOpcode()!=Opcode.INVOKE_STATIC||b.get(j+1).getOpcode()!=Opcode.MOVE_RESULT)
                        throw new IllegalStateException("Unexpected change in "+m);
                    MethodReference r=(MethodReference)((ReferenceInstruction)y).getReference();
                    System.out.println("  "+c.getType()+"->"+m.getName()+": "+Float.intBitsToFloat(((Instruction21ih)x).getNarrowLiteral())+"f -> UiStyle."+r.getName()+"()");
                    j++;
                }
                if(j!=b.size())throw new IllegalStateException("Trailing change in "+m);
            }
        }
        int addedCount=0;for(ClassDef c:added.getClasses())addedCount++;
        System.out.println("Pleos colors: "+colorHits);
        System.out.println("Verified: "+patched+" classes patched, "+unchanged+" unchanged, "+addedCount+" replaced/added (UiStyle, NavResume, AppSlotSheet*, GlobalMediaNotice*, GlobalNoticePolicy, UsbCover, NaviLook, VolumeBand*, StockShape, StockNavi, StockBtControlBridge*, RouteFeed*, RouteClock, RouteArrival, NavScrollMonitor*)");
    }
}
