/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import com.android.tools.smali.dexlib2.*;
import com.android.tools.smali.dexlib2.iface.*;
import com.android.tools.smali.dexlib2.iface.instruction.*;
import com.android.tools.smali.dexlib2.iface.instruction.formats.*;
import com.android.tools.smali.dexlib2.iface.reference.*;
import java.io.File;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.function.Function;
import kr.blackr.split.hook.ShapeLoader;

/**
 * Runs the methods of the finished DEX that look for stock names, instruction by instruction, on the stock classes of
 * 260902 and of 261103 (names and types only, no stock code). It checks which stock method is really handed to the hook
 * and which stock field is really read, and that the navigation log lines and the arrival numbers of both are understood.
 */
public final class PatchedRunTest {
    static final String P="Ldev/neev/ccnc_media/",R="com.mobis.splitscreen.right.",NAVI="com.mnsoft.navi.",BT="com.android.settings2.bluetooth.";
    static void check(Object got,Object want,String what){if(!Objects.equals(got,want))throw new AssertionError(what+": "+got+", expected "+want+"\n  log: "+android.util.Log.lines);}

    /** An object of a class in the DEX, or a stand-in with only the fields a method reads. */
    static final class Obj{final String type;final Map<String,Object> fields=new HashMap<>();Obj(String type){this.type=type;}
        Obj with(String name,Object value){fields.put(name,value);return this;}@Override public String toString(){return type;}}
    /** A number object; plain numbers are Integer and Long here. */
    static final class Box{final Object value;Box(Object value){this.value=value;}}
    /** Something the steps below do not know. Never caught by the code under test. */
    static final class Unknown extends Error{Unknown(String why){super(why);}}
    static final class New{final String type;Object made;New(String type){this.type=type;}}

    static final Map<String,ClassDef> DEX=new HashMap<>();
    static final Map<String,Object> STATIC=new HashMap<>();static final Set<String> READY=new HashSet<>();
    static final Map<String,Function<Object[],Object>> INSTEAD=new HashMap<>();
    /** The classes that look for stock names. What they call in other classes of the DEX does nothing here. */
    static final List<String> RUN=Arrays.asList("StockShape;","StockNavi;","UniversalEntry;","StockBtOsdReader;","StockBtOsdReader$Reader;","StockPanelArtworkReader;","NavigationRenderMode;","BluetoothDisconnectNoticeFilter;","RadioArtBridge;","NavScrollState;","NavLogProbe;","ArrivalInfoReader;");
    static boolean runs(String type){return type.equals("Ldev/neev/edge/EdgeHandlePager;")||type.startsWith(P)&&RUN.contains(type.substring(P.length()));}
    static final List<String> HOOKED=new ArrayList<>(),SAID=new ArrayList<>();

    static Object box(Object o){return o instanceof Integer||o instanceof Long||o instanceof Boolean||o instanceof Float?new Box(o):o;}
    static Object open(Object o){return o instanceof Box?((Box)o).value:o instanceof New?((New)o).made:o;}
    /** A result of type t as it is kept in a register. */
    static Object plain(Object o,Class<?> t){return !t.isPrimitive()?box(o):o instanceof Boolean?((Boolean)o?1:0):o instanceof Character?(int)(Character)o:o;}
    static int num(Object o){return o==null?0:(Integer)o;}
    static boolean zero(Object o){o=o instanceof New?((New)o).made:o;return o==null||o.equals(0);}
    static boolean same(Object a,Object b){if(zero(a)||zero(b))return zero(a)&&zero(b);a=open(a);b=open(b);return a instanceof Integer?a.equals(b):a==b;}
    static Class<?> type(String d)throws ClassNotFoundException{
        switch(d.charAt(0)){case 'I':return int.class;case 'Z':return boolean.class;case 'V':return void.class;case 'J':return long.class;case 'F':return float.class;case 'B':return byte.class;case 'C':return char.class;
            case '[':return Array.newInstance(type(d.substring(1)),0).getClass();}
        if(DEX.containsKey(d))return Object.class;
        return Class.forName(d.substring(1,d.length()-1).replace('/','.'),false,PatchedRunTest.class.getClassLoader());
    }
    static void ready(String type)throws Throwable{
        ClassDef c=DEX.get(type);if(c==null||!runs(type)||!READY.add(type))return;
        for(Method m:c.getMethods())if(m.getName().equals("<clinit>"))run(m,new Object[0]);
    }
    static Method method(MethodReference r){ClassDef c=DEX.get(r.getDefiningClass());if(c!=null)for(Method m:c.getMethods())if(m.getName().equals(r.getName())&&m.getParameterTypes().equals(r.getParameterTypes())&&m.getReturnType().equals(r.getReturnType()))return m;return null;}
    static Object call(String type,String name,Object... args)throws Throwable{
        ready(type);for(Method m:DEX.get(type).getMethods())if(m.getName().equals(name)&&m.getParameterTypes().size()+((m.getAccessFlags()&8)!=0?0:1)==args.length)return run(m,args);
        throw new AssertionError(type+name);
    }

    static Object invoke(MethodReference r,Object[] a,boolean isStatic)throws Throwable{
        String key=r.getDefiningClass()+r.getName();
        Function<Object[],Object> instead=INSTEAD.get(key);if(instead!=null)return instead.apply(a);
        if(DEX.containsKey(r.getDefiningClass())&&!runs(r.getDefiningClass()))return null;
        Method m=method(r);if(m!=null&&m.getImplementation()!=null){ready(r.getDefiningClass());return run(m,a);}
        if(r.getName().equals("<init>")){
            if(a[0] instanceof Obj)return null;
            Class<?>[] t=types(r);Constructor<?> c=type(r.getDefiningClass()).getDeclaredConstructor(t);
            try{((New)a[0]).made=c.newInstance(fit(t,a,1));return null;}catch(InvocationTargetException e){throw e.getCause();}
        }
        Class<?> owner;try{owner=type(r.getDefiningClass());}catch(ClassNotFoundException e){throw new Unknown("no "+key);}
        if(!isStatic&&open(a[0])==null)throw new NullPointerException(key);
        Class<?>[] t=types(r);java.lang.reflect.Method j=null;
        for(Class<?> c=owner;j==null&&c!=null;c=c.getSuperclass())try{j=c.getDeclaredMethod(r.getName(),t);}catch(NoSuchMethodException e){}
        if(j==null)j=owner.getMethod(r.getName(),t);
        try{j.setAccessible(true);}catch(RuntimeException e){}
        try{return plain(j.invoke(isStatic?null:open(a[0]),fit(t,a,isStatic?0:1)),j.getReturnType());}catch(InvocationTargetException e){throw e.getCause();}
    }
    static Class<?>[] types(MethodReference r)throws ClassNotFoundException{Class<?>[] t=new Class<?>[r.getParameterTypes().size()];for(int i=0;i<t.length;i++)t[i]=type(r.getParameterTypes().get(i).toString());return t;}
    static Object[] fit(Class<?>[] t,Object[] a,int from){
        Object[] r=new Object[t.length];
        for(int i=0;i<t.length;i++){Object o=a[from+i];r[i]=t[i]==boolean.class?(Object)(num(o)!=0):t[i]==char.class?(Object)(char)num(o):t[i]==byte.class?(Object)(byte)num(o):t[i]==int.class?(Object)num(o):t[i]==long.class?o:zero(o)?null:open(o);}
        return r;
    }

    static Object run(Method method,Object[] args)throws Throwable{
        MethodImplementation body=method.getImplementation();
        List<Instruction> code=new ArrayList<>();Map<Integer,Integer> index=new HashMap<>();List<Integer> at=new ArrayList<>();int address=0;
        for(Instruction i:body.getInstructions()){index.put(address,code.size());at.add(address);code.add(i);address+=i.getCodeUnits();}
        Object[] v=new Object[body.getRegisterCount()+1];
        List<String> types=new ArrayList<>();if((method.getAccessFlags()&8)==0)types.add("L");for(CharSequence t:method.getParameterTypes())types.add(t.toString());
        int in=0;for(String t:types)in+=t.equals("J")||t.equals("D")?2:1;
        int reg=body.getRegisterCount()-in;for(int i=0;i<types.size();i++){v[reg]=args[i];reg+=types.get(i).equals("J")||types.get(i).equals("D")?2:1;}
        Object result=null;Throwable caught=null;
        for(int i=0,steps=0;;){
            if(++steps>3000000)throw new Unknown("endless "+method);
            Instruction x=code.get(i);int a=x instanceof OneRegisterInstruction?((OneRegisterInstruction)x).getRegisterA():-1,b=x instanceof TwoRegisterInstruction?((TwoRegisterInstruction)x).getRegisterB():-1,c=x instanceof ThreeRegisterInstruction?((ThreeRegisterInstruction)x).getRegisterC():-1;
            int next=i+1;Object ref=x instanceof ReferenceInstruction?((ReferenceInstruction)x).getReference():null;
            try{
                switch(x.getOpcode()){
                    case NOP:case MONITOR_ENTER:case MONITOR_EXIT:break;
                    case CHECK_CAST:if(!zero(v[a])&&!(open(v[a]) instanceof Obj)&&!type(ref.toString()).isInstance(open(v[a])))throw new ClassCastException(ref.toString());break;
                    case INSTANCE_OF:v[a]=!zero(v[b])&&!(open(v[b]) instanceof Obj)&&type(ref.toString()).isInstance(open(v[b]))?1:0;break;
                    case MOVE:case MOVE_FROM16:case MOVE_16:case MOVE_OBJECT:case MOVE_OBJECT_FROM16:case MOVE_OBJECT_16:case MOVE_WIDE:case MOVE_WIDE_FROM16:case MOVE_WIDE_16:v[a]=v[b];break;
                    case MOVE_RESULT:case MOVE_RESULT_OBJECT:case MOVE_RESULT_WIDE:v[a]=result;break;
                    case MOVE_EXCEPTION:v[a]=caught;break;
                    case CONST_4:case CONST_16:case CONST:case CONST_HIGH16:v[a]=((NarrowLiteralInstruction)x).getNarrowLiteral();break;
                    case CONST_WIDE_16:case CONST_WIDE_32:case CONST_WIDE:case CONST_WIDE_HIGH16:v[a]=((WideLiteralInstruction)x).getWideLiteral();break;
                    case CONST_STRING:case CONST_STRING_JUMBO:v[a]=((StringReference)ref).getString();break;
                    case CONST_CLASS:v[a]=type(ref.toString());break;
                    case NEW_INSTANCE:v[a]=DEX.containsKey(ref.toString())?new Obj(ref.toString()):new New(ref.toString());break;
                    case NEW_ARRAY:v[a]=Array.newInstance(type(ref.toString().substring(1)),num(v[b]));break;
                    case FILLED_NEW_ARRAY:case FILLED_NEW_ARRAY_RANGE:{int[] u=used(x);result=Array.newInstance(type(ref.toString().substring(1)),u.length);for(int n=0;n<u.length;n++)Array.set(result,n,open(v[u[n]]));break;}
                    case ARRAY_LENGTH:v[a]=Array.getLength(v[b]);break;
                    case AGET:case AGET_BOOLEAN:case AGET_BYTE:case AGET_CHAR:case AGET_WIDE:{Object o=Array.get(v[b],num(v[c]));v[a]=o instanceof Byte?(int)(Byte)o:plain(o,int.class);break;}
                    case AGET_OBJECT:v[a]=box(Array.get(v[b],num(v[c])));break;
                    case APUT:Array.setInt(v[b],num(v[c]),num(v[a]));break;
                    case APUT_BOOLEAN:Array.setBoolean(v[b],num(v[c]),num(v[a])!=0);break;
                    case APUT_OBJECT:Array.set(v[b],num(v[c]),zero(v[a])?null:open(v[a]));break;
                    case IGET:case IGET_BOOLEAN:case IGET_WIDE:case IGET_OBJECT:{Object o=v[b];if(zero(o))throw new NullPointerException(ref.toString());if(!(o instanceof Obj))throw new Unknown("field "+ref);v[a]=((Obj)o).fields.get(((FieldReference)ref).getName());break;}
                    case IPUT:case IPUT_BOOLEAN:case IPUT_WIDE:case IPUT_OBJECT:((Obj)v[b]).fields.put(((FieldReference)ref).getName(),v[a]);break;
                    case SGET:case SGET_BOOLEAN:case SGET_WIDE:case SGET_OBJECT:{
                        FieldReference f=(FieldReference)ref;ready(f.getDefiningClass());
                        if(DEX.containsKey(f.getDefiningClass()))v[a]=STATIC.getOrDefault(f.getDefiningClass()+f.getName(),x.getOpcode()==Opcode.SGET_WIDE?0L:null);
                        else{java.lang.reflect.Field j=type(f.getDefiningClass()).getField(f.getName());v[a]=plain(j.get(null),j.getType());}break;}
                    case SPUT:case SPUT_BOOLEAN:case SPUT_WIDE:case SPUT_OBJECT:{FieldReference f=(FieldReference)ref;ready(f.getDefiningClass());STATIC.put(f.getDefiningClass()+f.getName(),v[a]);break;}
                    case INVOKE_STATIC:case INVOKE_VIRTUAL:case INVOKE_DIRECT:case INVOKE_INTERFACE:case INVOKE_SUPER:case INVOKE_STATIC_RANGE:case INVOKE_VIRTUAL_RANGE:case INVOKE_DIRECT_RANGE:case INVOKE_INTERFACE_RANGE:{
                        MethodReference r=(MethodReference)ref;boolean isStatic=x.getOpcode()==Opcode.INVOKE_STATIC||x.getOpcode()==Opcode.INVOKE_STATIC_RANGE;
                        int[] u=used(x);List<Object> all=new ArrayList<>();int n=0;if(!isStatic)all.add(v[u[n++]]);
                        for(CharSequence t:r.getParameterTypes()){all.add(v[u[n]]);n+=t.toString().equals("J")||t.toString().equals("D")?2:1;}
                        if(n!=u.length)throw new Unknown("registers of "+r);
                        result=invoke(r,all.toArray(),isStatic);
                        if(r.getName().equals("<init>")&&v[u[0]] instanceof New&&((New)v[u[0]]).made!=null){Object made=v[u[0]];for(int k=0;k<v.length;k++)if(v[k]==made)v[k]=((New)made).made;}
                        break;}
                    case IF_EQZ:if(zero(v[a]))next=to(x,i,at,index);break;
                    case IF_NEZ:if(!zero(v[a]))next=to(x,i,at,index);break;
                    case IF_LTZ:if(num(v[a])<0)next=to(x,i,at,index);break;
                    case IF_GEZ:if(num(v[a])>=0)next=to(x,i,at,index);break;
                    case IF_GTZ:if(num(v[a])>0)next=to(x,i,at,index);break;
                    case IF_LEZ:if(num(v[a])<=0)next=to(x,i,at,index);break;
                    case IF_EQ:if(same(v[a],v[b]))next=to(x,i,at,index);break;
                    case IF_NE:if(!same(v[a],v[b]))next=to(x,i,at,index);break;
                    case IF_LT:if(num(v[a])<num(v[b]))next=to(x,i,at,index);break;
                    case IF_GE:if(num(v[a])>=num(v[b]))next=to(x,i,at,index);break;
                    case IF_GT:if(num(v[a])>num(v[b]))next=to(x,i,at,index);break;
                    case IF_LE:if(num(v[a])<=num(v[b]))next=to(x,i,at,index);break;
                    case GOTO:case GOTO_16:case GOTO_32:next=to(x,i,at,index);break;
                    case ADD_INT_LIT8:case ADD_INT_LIT16:v[a]=num(v[b])+((NarrowLiteralInstruction)x).getNarrowLiteral();break;
                    case AND_INT_LIT8:case AND_INT_LIT16:v[a]=num(v[b])&((NarrowLiteralInstruction)x).getNarrowLiteral();break;
                    case ADD_INT_2ADDR:v[a]=num(v[a])+num(v[b]);break;
                    case ADD_INT:v[a]=num(v[b])+num(v[c]);break;
                    case SUB_INT:v[a]=num(v[b])-num(v[c]);break;
                    case CMP_LONG:v[a]=Long.compare((Long)v[b],(Long)v[c]);break;
                    case ADD_LONG_2ADDR:v[a]=(Long)v[a]+(Long)v[b];break;
                    case ADD_LONG:v[a]=(Long)v[b]+(Long)v[c];break;
                    case SUB_LONG_2ADDR:v[a]=(Long)v[a]-(Long)v[b];break;
                    case SUB_LONG:v[a]=(Long)v[b]-(Long)v[c];break;
                    case REM_LONG_2ADDR:v[a]=(Long)v[a]%(Long)v[b];break;
                    case REM_LONG:v[a]=(Long)v[b]%(Long)v[c];break;
                    case AND_LONG_2ADDR:v[a]=(Long)v[a]&(Long)v[b];break;
                    case AND_LONG:v[a]=(Long)v[b]&(Long)v[c];break;
                    case LONG_TO_INT:v[a]=(int)(long)(Long)v[b];break;
                    case INT_TO_LONG:v[a]=(long)num(v[b]);break;
                    case THROW:throw (Throwable)open(v[a]);
                    case RETURN_VOID:return null;
                    case RETURN_OBJECT:return zero(v[a])?null:v[a];
                    case RETURN:case RETURN_WIDE:return v[a];
                    default:throw new Unknown(method+" uses "+x.getOpcode());
                }
            }catch(Unknown e){throw e;
            }catch(Throwable e){
                int handler=-1;
                for(TryBlock<? extends ExceptionHandler> t:body.getTryBlocks())if(handler<0&&t.getStartCodeAddress()<=at.get(i)&&at.get(i)<t.getStartCodeAddress()+t.getCodeUnitCount())
                    for(ExceptionHandler h:t.getExceptionHandlers())if(handler<0&&(h.getExceptionType()==null||type(h.getExceptionType()).isInstance(e)))handler=h.getHandlerCodeAddress();
                if(handler<0)throw e;
                caught=e;next=index.get(handler);
            }
            i=next;
        }
    }
    static int to(Instruction x,int i,List<Integer> at,Map<Integer,Integer> index){return index.get(at.get(i)+((OffsetInstruction)x).getCodeOffset());}
    static int[] used(Instruction x){
        if(x instanceof RegisterRangeInstruction){RegisterRangeInstruction r=(RegisterRangeInstruction)x;int[] u=new int[r.getRegisterCount()];for(int i=0;i<u.length;i++)u[i]=r.getStartRegister()+i;return u;}
        FiveRegisterInstruction r=(FiveRegisterInstruction)x;return Arrays.copyOf(new int[]{r.getRegisterC(),r.getRegisterD(),r.getRegisterE(),r.getRegisterF(),r.getRegisterG()},r.getRegisterCount());
    }

    // ---- the stock side ----
    static File[] lists;static int firmware;static Object unsafe;
    static String at(String on260902,String on261103){return firmware==0?on260902:on261103;}
    static Object make(Class<?> c)throws Exception{return unsafe.getClass().getMethod("allocateInstance",Class.class).invoke(unsafe,c);}
    static void put(Object target,Class<?> c,String name,Object value)throws Exception{java.lang.reflect.Field f=c.getDeclaredField(name);f.setAccessible(true);f.set(target,value);}
    /** Every class of the DEX starts over, as in a new process. */
    static ShapeLoader process()throws Exception{STATIC.clear();READY.clear();HOOKED.clear();SAID.clear();android.util.Log.lines.clear();ShapeLoader.CALLS.clear();return new ShapeLoader(lists[firmware]);}
    static Obj app(ShapeLoader l,String name){return new Obj("Lhmgapi/hook/LoadedApp;").with("packageName",name).with("classLoader",l).with("context",new Obj("Landroid/content/Context;"));}
    static final Obj MOD=new Obj("Lhmgapi/hook/ModContext;");

    static void popups(boolean moved)throws Throwable{
        ShapeLoader l=process();
        if(moved){String t=at(R+"q",R+"r");for(String[] m:l.shape(t).methods)if(m[0].equals("w"))m[0]="x";for(String[] m:l.shape(R+"v.a").methods)if(m[0].equals(at("eR","eT")))m[0]="zz";}
        call(P+"UniversalEntry;","appLoaded",new Obj(P+"UniversalEntry;"),MOD,app(l,"com.mobis.splitscreen.right"));
        String z="(boolean)";
        List<String> want=new ArrayList<>(Arrays.asList(R+"p.j.w()",R+at("q","r")+".w()",R+"p.j.w()",R+"media.a.w()",R+"v.a."+at("eR","eT")+"()",R+"i.A.aa"+z,R+"i.D.aa"+z,R+"connectivity.n.cr(int)"));
        if(moved)want.removeAll(Arrays.asList(R+at("q","r")+".w()",R+"v.a."+at("eR","eT")+"()"));
        check(HOOKED,want,"popups held back"+(moved?" when two of them moved":""));
        check(SAID,moved?Arrays.asList("media popup hook unavailable: "+R+"q","media popup hook unavailable: "+R+"v.a"):Collections.emptyList(),"said about popups");
        check(android.util.Log.lines.size(),moved?2:0,"lines about shapes");
    }
    static void bluetoothNotice()throws Throwable{
        ShapeLoader l=process();
        call(P+"BluetoothDisconnectNoticeFilter;","install",MOD,app(l,"com.android.btsettings"));
        check(HOOKED,Collections.<String>emptyList(),"Bluetooth notice: every one goes its way");check(SAID,Collections.<String>emptyList(),"nothing said about Bluetooth");
    }
    /** The one popup of the Bluetooth page, among others of the same class. */
    static void bluetoothPopup()throws Throwable{
        ShapeLoader l=process();
        Class<?> home=l.loadClass(R+"SplitScreenHome"),page=l.loadClass(R+"v.a"),popup=l.loadClass(R+"r.i");
        Object h=make(home),p=make(page),mine=make(popup),other=make(popup);
        put(null,home,at("nG","nN"),h);put(h,home,at("oI","oP"),p);put(p,page,at("wv","wC"),mine);put(mine,popup,"mState",2);
        check(call(P+"StockBtOsdReader;","isCurrentBluetoothController",l,mine),1,"the Bluetooth popup");
        check(num(call(P+"StockBtOsdReader;","isCurrentBluetoothController",l,other)),0,"another popup");
        check(((Box)call(P+"StockBtOsdReader;","read",l)).value,true,"popup shown");
        put(mine,popup,"mState",0);check(((Box)call(P+"StockBtOsdReader;","read",l)).value,false,"popup hidden");
        // Its picture, only for the song it belongs to.
        Object picture=make(Class.forName("android.graphics.Bitmap"));
        put(p,page,"mSongName","song");put(p,page,"mArtist","singer");put(p,page,at("vV","wc"),picture);
        check(call(P+"StockPanelArtworkReader;","read",l,"song","singer"),picture,"picture");
        check(call(P+"StockPanelArtworkReader;","read",l,"song","someone"),null,"picture of another song");
        check(android.util.Log.lines.isEmpty(),true,"no line");
        l.shape(R+"v.a");ShapeLoader next=process();next.shape(R+"v.a").fields.add(new String[]{"zz","Landroid/graphics/Bitmap;","private"});
        check(call(P+"StockBtOsdReader;","read",next),null,"unknown build: popup");check(call(P+"StockPanelArtworkReader;","read",next,"song","singer"),null,"unknown build: picture");
    }
    static void others()throws Throwable{
        ShapeLoader l=process();
        java.lang.reflect.Method kind=(java.lang.reflect.Method)call(P+"NavigationRenderMode;","resolve",l);
        check(kind.getDeclaringClass().getName()+"."+kind.getName(),NAVI+at("b.i","util.NaviConfig")+".ej","kind of map screen");
        Obj pager=new Obj("Ldev/neev/edge/EdgeHandlePager;").with("mod",MOD);call("Ldev/neev/edge/EdgeHandlePager;","install",pager,app(l,"com.mobis.splitscreen.right"));
        check(String.valueOf(((java.lang.reflect.Field)pager.fields.get("pageIndex")).getName())+" "+((java.lang.reflect.Method)pager.fields.get("stableIndex")).getName()+" "+SAID,at("fx","fe")+" getIndex []","page dots");
        call(P+"RadioArtBridge;","loadSquareLogo",MOD,app(l,"com.mobis.splitscreen.right"),2,0,0L,"station[1]");
        check(ShapeLoader.CALLS,Arrays.asList(R+"i.l."+at("dP","dR")+" -1",R+"i.l.o -1"),"station picture");
        check(android.util.Log.lines.isEmpty(),true,"no line");
    }
    /** The numbers in front of the text are those of the stock source file, another one per firmware. */
    static void logLines()throws Throwable{
        process();long now=System.currentTimeMillis();int pid=2133;String head=new SimpleDateFormat("MM-dd HH:mm:ss.SSS",Locale.US).format(new Date(now))+" "+pid+" 2644 I ExSL : [2644]";
        String scroll=head+"[mBool CMapControl::setScrollMo: "+at("14088","14086")+"] [MC] setScrollMode session(Front), activity(Mainview), _bScrollMode(1), bForce(0)";
        String stop=head+"[mBool CMapControl::isOverviewW: "+at("55973","55981")+"] [MC] checkOverviewWhileStop session(Front) activity(Mainview), whileStop(1), isGuide(1), isOnRoute(1), isShowTBT(1), isOffRoute(1), x(0)";
        String guide=head+"[mVoid CServiceShareData::updat: 1671] Update Is Guidance Status [1]";
        Object[] r={pid,now-1000,now+500};
        check(((Box)call(P+"NavScrollState;","parse",scroll,r[0],r[1],r[2])).value,true,"map moved by hand");
        check(call(P+"NavScrollState;","parse",scroll.replace(": 14","]: 9"),r[0],r[1],r[2]),null,"another line");
        SAID.clear();check(((Box)call(P+"NavScrollState;","guidance",stop,r[0],r[1],r[2])).value,true,"guidance on");
        check(SAID,Arrays.asList("off route true","list true"),"route list and off route");
        check(((Box)call(P+"NavScrollState;","guidance",guide,r[0],r[1],r[2])).value,true,"guidance changed");
        check(call(P+"NavScrollState;","guidance",stop.replaceAll(": 559\\d\\d\\]",": 55990]"),r[0],r[1],r[2]),null,"another line");
        ready(P+"NavLogProbe;");check(((java.util.regex.Pattern)STATIC.get(P+"NavLogProbe;LINE")).matcher(scroll).matches(),true,"probe");
    }
    /** A small copy of what the navigation keeps in memory: 81 % at the destination, 47 minutes. */
    static void arrival()throws Throwable{
        process();String first="de162d7015504906105037ae306d1514655791bc04d5e8a5caed10ff476b73b3";
        long base=0x50000000L,map=base+at(0x45e68d0L,0x46568f0L),times=base+at(0x463a5a4L,0x46aa5e4L);
        Map<Long,Long> memory=new HashMap<>();
        long node=0x60000000L,left=node+64,service=node+0x100,control=node+0x200,data=node+0x1000,sections=node+0x8000,list=node+0x20000;
        memory.put(map+8,node);memory.put(node+16,20L);memory.put(node+20,1L);memory.put(node+8,left);memory.put(node+12,0L);memory.put(left+16,16L);memory.put(left+20,service);memory.put(left+8,0L);memory.put(left+12,0L);
        memory.put(service+112,control);memory.put(control+20,data);
        long vector=data+8+2*3184+3168;memory.put(vector,sections);memory.put(vector+4,sections+2*3144);
        memory.put(sections,1L);memory.put(sections+512,70L);memory.put(sections+3144,0L);memory.put(sections+3144+512,81L);
        memory.put(times,list);memory.put(times+4,list+8);memory.put(list,list+64);memory.put(list+4,list+96);memory.put(list+64,1L);memory.put(list+68,12L);memory.put(list+96,4L);memory.put(list+100,47L);
        INSTEAD.put("Ljava/io/RandomAccessFile;<init>",a->null);INSTEAD.put("Ljava/io/RandomAccessFile;close",a->null);
        INSTEAD.put(P+"ArrivalInfoReader;base",a->base);
        INSTEAD.put(P+"ArrivalInfoReader;word",a->{Long w=memory.get(a[1]);if(w==null)throw new IllegalStateException("reads "+Long.toHexString((Long)a[1]));return w;});
        for(String hash:new String[]{at(first,StockNavi.V261103),"0"+first.substring(1)}){
            INSTEAD.put(P+"ArrivalInfoReader;supported",a->{try{return call(P+"StockNavi;","known",first,hash);}catch(Throwable e){throw new Unknown(e.toString());}});
            boolean known=!hash.startsWith("0");
            check(Arrays.toString((int[])call(P+"ArrivalInfoReader;","read",1)),known?"[81, 47]":"null","arrival readout");
            check(Arrays.toString((int[])call(P+"ArrivalInfoReader;","read",0)),known?"[81]":"null","battery at the destination");
        }
    }

    static void swipe()throws Throwable{
        Map<String,Object> chosen=new HashMap<>(),handed=new HashMap<>();List<String> done=new ArrayList<>();
        Obj store=new Obj("Landroid/content/SharedPreferences;"),slot=new Obj(P+"AppSlot;").with("prefs",new Obj("Landroid/content/SharedPreferences;own"));
        INSTEAD.put("Landroid/app/Activity;isFinishing",a->0);
        INSTEAD.put(P+"AppSlot;swipePrefs",a->store);
        INSTEAD.put("Landroid/content/SharedPreferences;getString",a->a[0]==store&&chosen.containsKey(a[1])?chosen.get(a[1]):a[2]);
        INSTEAD.put("Landroid/content/SharedPreferences;getBoolean",a->a[2]);
        INSTEAD.put(P+"WarmerSwipe;open",a->{done.add("warm");return null;});
        INSTEAD.put(P+"AppSlot;showApps",a->{done.add("apps");return null;});
        INSTEAD.put(P+"AppSlot;launch",a->{done.add("favorite "+a[1]);return null;});
        INSTEAD.put(P+"AppSlot;routeTarget",a->"Apps");
        INSTEAD.put("Landroid/os/Bundle;<init>",a->null);
        INSTEAD.put("Landroid/os/Bundle;putString",a->{handed.put((String)a[1],zero(a[2])?null:a[2]);return null;});
        INSTEAD.put(P+"AppSlot;getContext",a->new Obj("Landroid/content/Context;"));
        INSTEAD.put("Landroid/content/Context;getContentResolver",a->new Obj("Landroid/content/ContentResolver;"));
        INSTEAD.put("Landroid/content/ContentResolver;call",a->{done.add((String)a[2]);return null;});
        for(String mode:new String[]{null,"warm","apps","favorite","none"}){
            chosen.clear();handed.clear();done.clear();if(mode!=null)chosen.put("mode",mode);chosen.put("favorite","some.app");
            call(P+"AppSlot;","runSwipe",new Obj("Landroid/app/Activity;"));
            check(done,Arrays.asList("apps"),"swipe with "+mode);
            done.clear();call(P+"AppSlot;","syncSettings",slot);
            check(done,Arrays.asList("sync"),"settings asked");
            check(handed.containsKey("mode"),true,"swipe handed over");check(handed.get("mode"),mode,"choice handed over");
        }
        INSTEAD.put(P+"AppSlot;swipePrefs",a->null);done.clear();
        call(P+"AppSlot;","runSwipe",new Obj("Landroid/app/Activity;"));check(done,Arrays.asList("apps"),"swipe without the store");
        System.out.println("PatchedRunTest ok: swipe on the bottom bar");
    }
    static long at(long on260902,long on261103){return firmware==0?on260902:on261103;}

    public static void main(String[] args)throws Throwable{
        for(ClassDef c:DexFileFactory.loadDexFile(new File(args[0]),Opcodes.forApi(19)).getClasses())DEX.put(c.getType(),c);
        lists=new File[]{new File(args[1]),new File(args[2])};
        java.lang.reflect.Field f=Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe");f.setAccessible(true);unsafe=f.get(null);
        INSTEAD.put("Lhmgapi/hook/ModContext;log",a->{SAID.add((String)a[1]);return null;});
        INSTEAD.put("Lhmgapi/hook/ModContext;enabled",a->1);
        INSTEAD.put("Lhmgapi/hook/Bridge;hookMethod",a->{
            java.lang.reflect.Method m=(java.lang.reflect.Method)a[0];StringBuilder b=new StringBuilder(m.getDeclaringClass().getName()+"."+m.getName()+"(");
            for(Class<?> p:m.getParameterTypes())b.append(b.charAt(b.length()-1)=='('?"":",").append(p.getName());HOOKED.add(b.append(')').toString());return null;});
        INSTEAD.put("Landroid/os/SystemClock;elapsedRealtime",a->1000L);
        INSTEAD.put("Landroid/content/Context;getResources",a->new Obj("Landroid/content/res/Resources;"));
        INSTEAD.put("Landroid/content/res/Resources;getIdentifier",a->a[1].hashCode()|1);
        INSTEAD.put(P+"AndroidRealMode;read",a->2);
        INSTEAD.put(P+"GuidanceProxy;setOffRoute",a->{SAID.add("off route "+open(a[0]));return null;});
        INSTEAD.put(P+"GuidanceProxy;setExpanded",a->{SAID.add("list "+open(a[0]));return null;});
        INSTEAD.put(P+"Diagnostic;set",a->null);
        INSTEAD.put("Ljava/lang/reflect/Modifier;isVolatile",a->1);      // the lists are built without it
        INSTEAD.put("Landroid/graphics/Bitmap;isRecycled",a->0);INSTEAD.put("Landroid/graphics/Bitmap;getWidth",a->300);INSTEAD.put("Landroid/graphics/Bitmap;getHeight",a->300);
        // The station list answers with itself, so its look-up can be asked.
        INSTEAD.put("Ljava/lang/reflect/Method;invoke",a->{try{
            java.lang.reflect.Method m=(java.lang.reflect.Method)a[0];Object r=m.invoke(open(a[1]),(Object[])a[2]);
            return r==null&&m.getReturnType().getName().equals(R+"i.l")?make(m.getReturnType()):box(r);}catch(Exception e){throw new IllegalStateException(e);}});
        INSTEAD.put(P+"UniversalEntry;installGenieArtwork",a->null);INSTEAD.put(P+"RadioArtBridge;install",a->null);      // AIDL names only
        for(firmware=0;firmware<2;firmware++){
            popups(false);popups(true);bluetoothNotice();bluetoothPopup();others();logLines();arrival();
            System.out.println("PatchedRunTest ok on "+at("260902","261103"));
        }
        swipe();
    }
}
