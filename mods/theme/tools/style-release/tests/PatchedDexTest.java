/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.reference.FieldReference;
import com.android.tools.smali.dexlib2.iface.reference.MethodReference;
import com.android.tools.smali.dexlib2.iface.reference.StringReference;
import java.io.File;
import java.util.*;

/** Steps through small patched methods of the finished DEX and compares the calls they make. */
public final class PatchedDexTest {
    static final String P="Ldev/neev/ccnc_media/";
    static final Map<String,Method> METHODS=new HashMap<>();
    static void check(String what,Object got,Object want){if(!got.equals(want))throw new AssertionError(what+": "+got+", expected "+want);}

    /** answers: method name -> returned object (null allowed). Only the instructions these methods use are known. */
    static List<String> run(String method,Map<String,Object> answers){
        List<Instruction> code=new ArrayList<>();List<Integer> at=new ArrayList<>();int address=0;
        for(Instruction i:METHODS.get(method).getImplementation().getInstructions()){code.add(i);at.add(address);address+=i.getCodeUnits();}
        Map<Integer,Object> registers=new HashMap<>();List<String> calls=new ArrayList<>();Object result=null;
        for(int i=0,steps=0;;steps++){
            if(steps>100)throw new AssertionError("endless "+method);
            Instruction x=code.get(i);
            switch(x.getOpcode()){
                case INVOKE_STATIC:case INVOKE_VIRTUAL:{
                    FiveRegisterInstruction r=(FiveRegisterInstruction)x;String name=((MethodReference)((ReferenceInstruction)x).getReference()).getName();
                    int[] used={r.getRegisterC(),r.getRegisterD(),r.getRegisterE(),r.getRegisterF(),r.getRegisterG()};
                    StringBuilder numbers=new StringBuilder();
                    for(int n=0;n<r.getRegisterCount();n++)if(registers.get(used[n]) instanceof Number)numbers.append(' ').append(registers.get(used[n]));
                    calls.add(name+numbers);result=answers.get(name);i++;break;}
                case MOVE_RESULT_OBJECT:case MOVE_RESULT:registers.put(((OneRegisterInstruction)x).getRegisterA(),result);i++;break;
                case IF_NEZ:case IF_EQZ:{
                    Object v=registers.get(((OneRegisterInstruction)x).getRegisterA());boolean zero=v==null||Boolean.FALSE.equals(v);
                    i=zero==(x.getOpcode()==Opcode.IF_EQZ)?at.indexOf(at.get(i)+((OffsetInstruction)x).getCodeOffset()):i+1;break;}
                case GOTO:i=at.indexOf(at.get(i)+((OffsetInstruction)x).getCodeOffset());break;
                case CONST_WIDE_16:registers.put(((OneRegisterInstruction)x).getRegisterA(),((NarrowLiteralInstruction)x).getNarrowLiteral());i++;break;
                case IGET_OBJECT:registers.put(((OneRegisterInstruction)x).getRegisterA(),"field");i++;break;
                case IGET_BOOLEAN:registers.put(((OneRegisterInstruction)x).getRegisterA(),answers.get(((FieldReference)((ReferenceInstruction)x).getReference()).getName()));i++;break;
                case CONST_STRING:registers.put(((OneRegisterInstruction)x).getRegisterA(),"text");i++;break;
                case CONST_4:registers.put(((OneRegisterInstruction)x).getRegisterA(),((NarrowLiteralInstruction)x).getNarrowLiteral()!=0);i++;break;
                case RETURN:calls.add("returns "+registers.get(((OneRegisterInstruction)x).getRegisterA()));return calls;
                case RETURN_VOID:return calls;
                default:throw new AssertionError(method+" uses "+x.getOpcode());
            }
        }
    }
    static List<Integer> floats(String method){
        List<Integer> all=new ArrayList<>();
        for(Instruction i:METHODS.get(method).getImplementation().getInstructions())if(i.getOpcode()==Opcode.CONST||i.getOpcode()==Opcode.CONST_HIGH16)all.add(((NarrowLiteralInstruction)i).getNarrowLiteral());
        return all;
    }
    static Set<String> strings(String method){
        Set<String> all=new TreeSet<>();
        for(Instruction i:METHODS.get(method).getImplementation().getInstructions())if(i instanceof ReferenceInstruction&&((ReferenceInstruction)i).getReference() instanceof StringReference)all.add(((StringReference)((ReferenceInstruction)i).getReference()).getString());
        return all;
    }
    /** Members a method still asks the class itself for, past the guard. */
    static int direct(String method){
        int found=0;
        for(Instruction i:METHODS.get(method).getImplementation().getInstructions())if(i instanceof ReferenceInstruction&&((ReferenceInstruction)i).getReference() instanceof MethodReference){
            MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
            if(r.getDefiningClass().equals("Ljava/lang/Class;")&&Arrays.asList("forName","getDeclaredField","getDeclaredMethod","getField","getMethod").contains(r.getName()))found++;
        }
        return found;
    }
    /** How often a method looks a class up through the guard, where a refused class ends in its own "unavailable" branch. */
    static int guarded(String method){
        MethodImplementation body=METHODS.get(method).getImplementation();int at=0,found=0;
        for(Instruction i:body.getInstructions()){
            if(i.getOpcode()==Opcode.INVOKE_STATIC){
                MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();
                if(r.getName().equals("forName")){
                    check(method+" asks",r.getDefiningClass(),P+"StockShape;");
                    boolean caught=false;
                    for(TryBlock<? extends ExceptionHandler> t:body.getTryBlocks())if(t.getStartCodeAddress()<=at&&at<t.getStartCodeAddress()+t.getCodeUnitCount())
                        for(ExceptionHandler h:t.getExceptionHandlers())caught|=h.getExceptionType()==null||Arrays.asList("Ljava/lang/ReflectiveOperationException;","Ljava/lang/Exception;","Ljava/lang/Throwable;").contains(h.getExceptionType());
                    check(method+" goes on without the class",caught,true);found++;
                }
            }
            at+=i.getCodeUnits();
        }
        return found;
    }
    /** Compiled against stand-ins: every member these classes ask the theme's other classes for, and they ask of them, must be there. */
    static final String[] STAND_INS={"Route","NavScrollMonitor","GlobalNoticePolicy;","GlobalMediaNotice","UsbCover;"};
    static boolean standIn(String type){for(String s:STAND_INS)if(type.startsWith(P+s))return true;return false;}
    static void links(DexFile dex){
        Map<String,ClassDef> classes=new HashMap<>();int asked=0;
        for(ClassDef c:dex.getClasses())classes.put(c.getType(),c);
        for(ClassDef c:dex.getClasses())for(Method m:c.getMethods())if(m.getImplementation()!=null)
            for(Instruction i:m.getImplementation().getInstructions())if(i instanceof ReferenceInstruction){
                Object r=((ReferenceInstruction)i).getReference();FieldReference f=r instanceof FieldReference?(FieldReference)r:null;MethodReference g=r instanceof MethodReference?(MethodReference)r:null;
                String owner=g!=null?g.getDefiningClass():f!=null?f.getDefiningClass():"";
                if(!owner.startsWith(P)||!standIn(owner)&&!standIn(c.getType()))continue;
                boolean found=false,android=false;
                for(ClassDef at=classes.get(owner);at!=null&&!found;at=classes.get(at.getSuperclass())){
                    if(g!=null){for(Method x:at.getMethods())if(x.getName().equals(g.getName())&&x.getReturnType().equals(g.getReturnType())&&x.getParameterTypes().toString().equals(g.getParameterTypes().toString()))
                        found=(x.getAccessFlags()&8)!=0==(i.getOpcode()==Opcode.INVOKE_STATIC||i.getOpcode()==Opcode.INVOKE_STATIC_RANGE);}
                    else for(Field x:at.getFields())if(x.getName().equals(f.getName())&&x.getType().equals(f.getType()))found=true;
                    android=String.valueOf(at.getSuperclass()).startsWith("Landroid/");
                }
                // A view's or an activity's own Android methods.
                if(!found&&!(g!=null&&android))throw new AssertionError(c.getType()+"->"+m.getName()+" asks for "+r);
                asked++;
            }
        check("stand-ins looked through",asked>120,true);
        for(String t:new String[]{"RouteFeed;","RouteArrival;","RouteClock;"})check(t+" there",classes.containsKey(P+t),true);
    }
    static Map<String,Object> answers(Object... pairs){Map<String,Object> m=new HashMap<>();for(int i=0;i<pairs.length;i+=2)m.put((String)pairs[i],pairs[i+1]);return m;}

    public static void main(String[] args)throws Exception{
        for(ClassDef c:DexFileFactory.loadDexFile(new File(args[0]),Opcodes.forApi(19)).getClasses())
            for(Method m:c.getMethods())if(m.getImplementation()!=null)METHODS.put(c.getType()+m.getName(),m);
        String beat=P+"CameraVisibilityObserver$1;run";
        // access$000 = publish, lambda$enable$3 = observeExisting (publishes once itself), access$100 = the handler, access$400 = the watched window
        check("camera window known",run(beat,answers("access$400","ref","get","view","access$100","ui")),Arrays.asList("access$400","get","access$000","access$100","access$100","postDelayed 500"));
        check("camera window unknown",run(beat,answers("access$400","ref","get",null,"access$100","ui")),Arrays.asList("access$400","get","lambda$enable$3","access$100","access$100","postDelayed 500"));
        check("no handler",run(beat,answers("access$400","ref","get",null)),Arrays.asList("access$400","get","lambda$enable$3","access$100"));
        check("guide card",run(P+"GuideOverlay$3;run",answers("access$100",true,"access$300","ui")),Arrays.asList("access$100","access$200","access$300","postDelayed 200"));
        check("guide card stopped",run(P+"GuideOverlay$3;run",answers("access$100",false)),Arrays.asList("access$100"));
        check("map point keys",run(P+"RouteBarView$1;run",answers()),Arrays.asList("access$000","postDelayed 250"));
        // The stock navigation in its ccNC look: the theme's bar, arrival line and map keys stay away; without it nothing is different.
        check("bar, new look",run(P+"BottomBarSurface;tryAttach",answers("on",true,"wanted",true)),Arrays.asList("on"));
        check("bar, stock look",run(P+"BottomBarSurface;tryAttach",answers("on",false,"wanted",false)),Arrays.asList("on","set"));
        check("map keys, new look",run(P+"BottomBarSurface;updateArrivalVisibility",answers("on",true,"wanted",true)),Arrays.asList("on"));
        check("map keys, stock look",run(P+"BottomBarSurface;updateArrivalVisibility",answers("on",false,"wanted",false)),Arrays.asList("on","update","shouldShow","allow"));
        for(boolean there:new boolean[]{true,false})
            check("is a bar there, new look",run(P+"BottomBarSurface;isCustomSplitBarVisible",answers("on",true,"bar",there)),Arrays.asList("on","bar","returns "+there));
        check("is a bar there, stock look",run(P+"BottomBarSurface;isCustomSplitBarVisible",answers("on",false,"wanted",false)),Arrays.asList("on","returns false"));
        // The volume window: its three calls go through the band, each once; nothing else of it asks for a window or a time.
        List<String> window=new ArrayList<>();for(Instruction i:METHODS.get(P+"VolumePanelHook$State;show").getImplementation().getInstructions())if(i instanceof ReferenceInstruction&&((ReferenceInstruction)i).getReference() instanceof MethodReference){
            MethodReference r=(MethodReference)((ReferenceInstruction)i).getReference();if(r.getDefiningClass().endsWith("VolumeBand;")||r.getName().matches("addView|updateViewLayout|postDelayed"))window.add(r.getDefiningClass().replace(P,"")+r.getName());}
        check("volume window",window,Arrays.asList("VolumeBand;update","VolumeBand;add","VolumeBand;later"));
        // The Bluetooth disconnect notice is no longer thrown away.
        check("disconnect filter",run(P+"BluetoothDisconnectNoticeFilter;install",answers()),Collections.emptyList());check("disconnect filter names",strings(P+"BluetoothDisconnectNoticeFilter;install"),new TreeSet<String>());
        int one=Float.floatToIntBits(1f);
        for(String button:new String[]{"BottomMediaView$9;onTouch","GuideOverlay$1;onTouch"})check(button+" keeps its size",floats(P+button),Arrays.asList(one,one));
        for(String m:new String[]{"BottomMediaView;showOff","PauseOverlayPolicy;hasTrack"})
            check(m+" title without media",Arrays.asList(strings(P+m).contains("미디어 꺼짐"),strings(P+m).contains("Media Off")),Arrays.asList(false,true));
        // Every stock class with a short name that is hooked or called has its row in the guard.
        String right="com.mobis.splitscreen.right.",service=right+"k.w";
        String[] asks={"UniversalEntry;suppress 1","UniversalEntry;suppressConnectivity 2","RadioArtBridge;loadSquareLogo 1","StockBtOsdReader;isCurrentBluetoothController 3","StockBtOsdReader$Reader;resolve 3",
            "StockPanelArtworkReader;read 2","StockPanelArtworkReader;field 0","NavigationRenderMode;resolve 1","../edge/EdgeHandlePager;install 2"};
        Set<String> rows=strings(P+"StockShape;<clinit>"),named=new TreeSet<>(),guarded=new HashSet<>();
        for(String a:asks){
            String m=a.startsWith("../")?"Ldev/neev/"+a.substring(3,a.indexOf(' ')):P+a.substring(0,a.indexOf(' '));
            check(m+" look-ups",guarded(m),Integer.parseInt(a.substring(a.indexOf(' ')+1)));check(m+" asks past the guard",direct(m),0);guarded.add(m);
        }
        String navi="com.mnsoft.navi.",bt="com.android.settings2.bluetooth.";
        // Names kept in plain sight by the stock app: the split service, the navigation's own calls and the popup controller's show(int,int), which is only listened to.
        Set<String> plain=new TreeSet<>(Arrays.asList(navi+"NaviApp",navi+"NativeCall",navi+"u",navi+"w",service)),others=new TreeSet<>();
        for(Map.Entry<String,Method> m:METHODS.entrySet())if(!m.getKey().startsWith(P+"StockShape;"))
            for(String name:strings(m.getKey()))if((name.startsWith(right)||name.startsWith(navi)||name.startsWith(bt))&&!plain.contains(name)&&name.length()>right.length()){
                boolean inside=guarded.contains(m.getKey())||m.getKey().startsWith(P+"UniversalEntry;");(inside?named:others).add(name);
            }
        check("stock classes named",named,new TreeSet<>(Arrays.asList(right+"p.j",right+"media.a",right+"v.a",right+"i.A",right+"i.D",right+"q",right+"connectivity.n",right+"connectivity.e",right+"i.l",right+"SplitScreenHome",right+"r.i",right+"SlidingView",right+"F")));
        check("named elsewhere",others,new TreeSet<>(Arrays.asList(right+"r.i")));
        for(String name:named)check(name+" has a row",rows.contains(name),true);
        check("map screen",strings(P+"NavigationRenderMode;resolve"),new TreeSet<>(Arrays.asList(navi+"b.i","ej")));check("map screen has a row",rows.contains(navi+"b.i"),true);
        // The edge handle is in another package.
        for(ClassDef c:DexFileFactory.loadDexFile(new File(args[0]),Opcodes.forApi(19)).getClasses())if(c.getType().equals(P+"StockShape;"))check("guard class is open to it",c.getAccessFlags()&1,1);
        check("guard is open to it",(METHODS.get(P+"StockShape;forName").getAccessFlags()&METHODS.get(P+"StockShape;field").getAccessFlags()&METHODS.get(P+"StockShape;method").getAccessFlags()&1),1);
        Set<String> bluetooth=new TreeSet<>();for(String m:new String[]{"capture","callStock"})bluetooth.addAll(strings(P+"StockBtControlBridge;"+m));
        check("Bluetooth command by name",bluetooth,new TreeSet<>(Arrays.asList("com.hkmc.splitaidl.ISplitBtAudioListener","onDoCommand",service)));
        links(DexFileFactory.loadDexFile(new File(args[0]),Opcodes.forApi(19)));
        System.out.println("PatchedDexTest ok");
    }
}
