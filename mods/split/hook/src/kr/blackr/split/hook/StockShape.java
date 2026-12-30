/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import hmgapi.hook.ModContext;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The stock classes this jar names directly, with the shape they have in the files of firmware 260902 and 261103.
 * Their short names are handed out when a stock app is built, so in another build the same name can be another class
 * or another method. A key has one row for each firmware where its class differs; the first row that fits is taken.
 * Every key is compared once per process. When no row fits, get() answers null, one log line says what differs, and
 * only that feature stays off or takes a way that needs no short name.
 *
 * Row: key, class, what happens without it, then the checks:
 *   extends X             direct super class
 *   implements X          a direct interface
 *   field N D             a declared field N of type D
 *   fields D N...         the declared fields of type D are exactly these
 *   methods S N...        the declared methods with signature S are exactly these
 *   getter N D            a static method N without arguments that returns D
 *   shape N H             N declared methods; H is the hash of their sorted signatures (names do not count)
 * and what is no check:
 *   on F                  the firmware of this row, for the log; a row without it is from 260902
 *   as W N                this build calls the member that we call W by the name N, see name()
 * Names in this kind of build count up through the whole app, so one method added anywhere before ours shows up as
 * another list of names in "methods" and "fields".
 */
public final class StockShape {
    private StockShape(){}
    private static final String RIGHT="com.mobis.splitscreen.right.",R="Lcom/mobis/splitscreen/right/",AIDL="Lcom/hkmc/splitaidl/",
            TEXT="Ljava/lang/String;",VOICE="com.mobis.voicehandler.",VRM="Lcom/mediazen/vrmservice/jni/VrmDefinition$";
    static final String STUB="com.hkmc.splitaidl.ISplitServiceManager$Stub",HEV="Lcom/hkmc/hev/HEVManager;";
    static final String[][] ROWS={
        // RightScreenHome.odex of 260902, md5 4e6bcde439ff0a7ef299895ece175474. "service" and "navi" are the same in 261103.
        {"service",RIGHT+"k.w","stock widget data, connection cards and media titles off","extends "+STUB},
        {"commands",RIGHT+"k.q","end call and Bluetooth pause go straight to the stock listener",
            "field AW "+AIDL+"ISplitBtAudioListener;","field AX "+AIDL+"ISplitBtPhoneListener;",
            "methods (I)V ae ag ah ai aj ak al am an ao ap aq ar as at au av aw ax ay az bA bz"},
        {"bt-panel",RIGHT+"v.a","first Bluetooth title and picture off",
            "field mSongName "+TEXT,"field mArtist "+TEXT,"fields J wJ wK","fields Landroid/graphics/Bitmap; vV",
            "fields I bA bc bd be bf bg bz fd mCount vR viewId wO wT wW wX wY wZ xa xb",
            "as home oI","as playback wO","as position wJ","as duration wK","as picture vV"},
        {"station-logo",RIGHT+"i.l","built-in station pictures off","fields Ljava/util/HashMap; rJ rK","fields "+R+"i/l; rL",
            "methods ()"+R+"i/l; dP","methods ("+TEXT+")I o","as self dP","as picture o"},
        {"navi","com.b.a.a","charging station page off","fields Landroid/os/IBinder; eV","shape 29 e1fa99"},
        {"media-off",RIGHT+"q","media off card off","extends "+RIGHT+"k","fields "+R+"r/i; yj","methods ()V ad f fv fw w","methods ()Z isOsdShowing"},
        {"media-osd",RIGHT+"r.i","media off card off","methods ()Landroid/view/View; getView","methods ()Z isOsdShowing mP mQ mR"},
        {"media-view",RIGHT+"k","media off card off","fields Landroid/view/View; mView uZ va vb"},
        // RightScreenHome.odex of 261103, md5 87152a888a37532184789b10b9a5b295: the same code under these names.
        {"commands",RIGHT+"k.q","end call and Bluetooth pause go straight to the stock listener","on 261103",
            "field Ba "+AIDL+"ISplitBtAudioListener;","field Bb "+AIDL+"ISplitBtPhoneListener;",
            "methods (I)V ae ag ah ai aj ak al am an ao ap aq ar as at au av aw ax ay az bA bz"},
        {"bt-panel",RIGHT+"v.a","first Bluetooth title and picture off","on 261103",
            "field mSongName "+TEXT,"field mArtist "+TEXT,"fields J wQ wR","fields Landroid/graphics/Bitmap; wc",
            "fields I bA bc bd be bf bg bz fv mCount vY viewId wV xa xd xe xf xg xh xi",
            "as home oP","as playback wV","as position wQ","as duration wR","as picture wc"},
        {"station-logo",RIGHT+"i.l","built-in station pictures off","on 261103","fields Ljava/util/HashMap; rQ rR","fields "+R+"i/l; rS",
            "methods ()"+R+"i/l; dR","methods ("+TEXT+")I o","as self dR","as picture o"},
        {"media-off",RIGHT+"r","media off card off","on 261103","extends "+RIGHT+"k","fields "+R+"r/i; yq","methods ()V ad f fx fy w","methods ()Z isOsdShowing"},
        {"media-osd",RIGHT+"r.i","media off card off","on 261103","methods ()Landroid/view/View; getView","methods ()Z isOsdShowing mT mU mV"},
        {"media-view",RIGHT+"k","media off card off","on 261103","fields Landroid/view/View; mView vg vh vi"},
        // HKMC_VoiceHandler.odex of 260902, md5 e55bac367477132d023ca16f84cf63e6. "voice-log" is the same in 261103.
        {"voice-log",VOICE+"util.g","spoken answer text off","field m_strLogFileName "+TEXT,"methods ("+TEXT+TEXT+")V d e i w"},
        {"voice-guidance",VOICE+"manager.ar","voice notice text off","implements com.mediazen.vrmservice.jni.IVrmVuiCall",
            "methods ("+VRM+"eVRM_DIALOG_ID;"+VRM+"eVRM_SCREEN_EVENT;"+TEXT+TEXT+VRM+"eVRM_RESULT_TYPE;)"+VRM+"eVRM_SYNCHRONIZATION; VUI_ScreenUpdate_Set"},
        // HKMC_VoiceHandler.odex of 261103, md5 bb99b0f4a0f351c99f0da95398880c0b
        {"voice-guidance",VOICE+"manager.aq","voice notice text off","on 261103","implements com.mediazen.vrmservice.jni.IVrmVuiCall",
            "methods ("+VRM+"eVRM_DIALOG_ID;"+VRM+"eVRM_SCREEN_EVENT;"+TEXT+TEXT+VRM+"eVRM_RESULT_TYPE;)"+VRM+"eVRM_SYNCHRONIZATION; VUI_ScreenUpdate_Set"},
    };





    private static final String PHONE="com.android.phone.utils.",POPUP=PHONE+"ab";
    private static final String[][] POPUPS={
        {"260902",POPUP,"the stock popup stays","as alive hA","as privacy iu"},
        {"261103",POPUP,"the stock popup stays","fields L"+PHONE.replace('.','/')+"ab; vs","field hz Z","fields Landroid/widget/CheckBox; it",
            "fields Landroid/view/Window; mWindow","fields L"+PHONE.replace('.','/')+"aJ; aP","as alive hz","as privacy it"},
    };
    /** The call list behind the 261103 popup, asked with bq(4) and bq(5). */
    private static final String[] CALLS={"261103",PHONE+"aJ","","methods (I)Z bp bq"};

    private static volatile ModContext mod;
    private static final Map<String,Object> KNOWN=new HashMap<String,Object>();
    /** The row that fits, by the same id as KNOWN. */
    private static final Map<String,String[]> FITS=new HashMap<String,String[]>();
    static void use(ModContext m){mod=m;}

    /** The stock class of this row, or null when this build has something else there. Never throws. */
    public static synchronized Class<?> get(String key,ClassLoader loader){
        String id=key+'@'+System.identityHashCode(loader);
        if(KNOWN.containsKey(id))return (Class<?>)KNOWN.get(id);
        Class<?> result=null;
        try{
            String[] row=null;String why="",others="";
            for(String[] r:ROWS)if(r[0].equals(key)){
                Class<?> named=find(r[1],loader);
                String is=differs(named,r);
                if(is==null){result=named;FITS.put(id,r);break;}
                if(row==null){row=r;why=is;}else others+="; as on "+word(r,"on")+": "+r[1]+" "+is;
            }
            if(result==null){
                Class<?> moved=moved(key,loader);
                if(moved!=null)for(String[] r:ROWS)if(result==null && r[0].equals(key) && differs(moved,r)==null){result=moved;FITS.put(id,r);}
                say(key+": "+row[1]+" "+why+"; "+(result==null?row[2]:"it is "+result.getName()+" here")+others);
            }
        }catch(Exception | LinkageError failure){result=null;say(key+": off, "+failure);}
        KNOWN.put(id,result);
        return result;
    }

    /** What this build calls a member of that class: the "as" of the row that fits. Null when none fits or it has no such word. */
    public static synchronized String name(String key,ClassLoader loader,String what){
        return get(key,loader)==null?null:word(FITS.get(key+'@'+System.identityHashCode(loader)),"as "+what);
    }
    private static String word(String[] row,String start){
        if(row!=null)for(int i=3;i<row.length;i++)if(row[i].startsWith(start+' '))return row[i].substring(start.length()+1);
        return null;
    }

    /** The class that shows the ringing popup, or null on a firmware whose phone app was not compared. */
    static synchronized Class<?> popup(ClassLoader loader){
        String id="popup@"+System.identityHashCode(loader);
        if(KNOWN.containsKey(id))return (Class<?>)KNOWN.get(id);
        Class<?> result=null;
        String product=product(),firmware=product.substring(product.lastIndexOf('.')+1),why="is only known on 260902 and 261103, this is \""+product+"\"";
        try{
            for(String[] r:POPUPS)if(r[0].equals(firmware)){
                Class<?> named=find(r[1],loader);
                why=differs(named,r);
                if(why==null && r!=POPUPS[0]){why=differs(find(CALLS[1],loader),CALLS);if(why!=null)why="uses "+CALLS[1]+", which "+why;}
                if(why==null){result=named;FITS.put(id,r);}
            }
        }catch(Exception | LinkageError failure){result=null;why="off, "+failure;}
        if(result==null)say("phone-popup: "+POPUP+" "+why+"; the stock popup stays");
        KNOWN.put(id,result);
        return result;
    }
    /** The popup's own name for "alive" or "privacy" on this firmware, or null when popup() is. */
    static synchronized String popupName(ClassLoader loader,String what){
        return popup(loader)==null?null:word(FITS.get("popup@"+System.identityHashCode(loader)),"as "+what);
    }

    /** The static field that holds the one instance of a stock class: "nG" (260902) or "nN" (261103) in SplitScreenHome, else the only one of its own type. */
    public static synchronized Field self(Class<?> owner){
        if(owner==null)return null;
        String id="self@"+System.identityHashCode(owner);
        if(KNOWN.containsKey(id))return (Field)KNOWN.get(id);
        Field result=null;
        try{
            for(String name:new String[]{"nG","nN"})if(result==null)
                try{Field f=owner.getDeclaredField(name);if(Modifier.isStatic(f.getModifiers()) && f.getType()==owner)result=f;}
                catch(NoSuchFieldException moved){}
            if(result==null){
                for(Field f:owner.getDeclaredFields())if(Modifier.isStatic(f.getModifiers()) && f.getType()==owner){
                    if(result!=null){result=null;break;}
                    result=f;
                }
                say("home: "+owner.getName()+" has no static nG of its own type; "+(result==null?"the split page stays stock":"it is "+result.getName()+" here"));
            }
            if(result!=null)result.setAccessible(true);
        }catch(Exception | LinkageError failure){result=null;say("home: off, "+failure);}
        KNOWN.put(id,result);
        return result;
    }

    /** The stock getter of the hybrid / EV manager: n.j.gK (260902) or gN (261103), else the only method of n.j that returns one. */
    static synchronized Method hev(ClassLoader loader){
        String id="hev@"+System.identityHashCode(loader);
        if(KNOWN.containsKey(id))return (Method)KNOWN.get(id);
        Method result=null;
        String why="no class "+RIGHT+"n.j";
        try{
            Class<?> owner=find(RIGHT+"n.j",loader);
            if(owner!=null){
                for(String name:new String[]{"gK","gN"})if(result==null)
                    try{Method m=owner.getMethod(name);if(Modifier.isStatic(m.getModifiers()) && HEV.equals(desc(m.getReturnType())))result=m;}
                    catch(NoSuchMethodException moved){}
                if(result==null){Method m=only(owner,"()"+HEV);why=owner.getName()+" has no static gK that returns "+HEV;if(m!=null && Modifier.isStatic(m.getModifiers()) && Modifier.isPublic(m.getModifiers())){result=m;say("power: "+why+"; it is "+m.getName()+" here");}}
            }
        }catch(Exception | LinkageError failure){result=null;why=failure.toString();}
        if(result==null)say("power: "+why+"; power use page off");
        KNOWN.put(id,result);
        return result;
    }

    /** SplitScreenHome's method that takes a phone update: "a", else the name the only such method of its super class has. */
    static Method phoneUpdate(Class<?> owner,Class<?> status){
        String signature="("+desc(status)+")V";
        try{
            Method m=owner.getDeclaredMethod("a",status);
            if(m.getReturnType()==void.class)return m;
        }catch(NoSuchMethodException moved){}
        Method result=null;String why="";
        try{
            Method base=only(owner.getSuperclass(),signature);
            if(base!=null)result=owner.getDeclaredMethod(base.getName(),status);
        }catch(Exception | LinkageError failure){why=" ("+failure+")";}
        if(result!=null && result.getReturnType()!=void.class)result=null;
        say("phone: "+owner.getName()+" has no a"+signature+why+"; "+(result==null?"calls stay with the stock screen":"it is "+result.getName()+" here"));
        return result;
    }

    /** The one declared method of c with this signature, or null when there is none or more than one. */
    public static Method only(Class<?> c,String signature){
        Method found=null;
        for(Method m:c.getDeclaredMethods())if(!m.isSynthetic() && signature.equals(signature(m))){if(found!=null)return null;found=m;}
        return found;
    }
    /** The one declared field of c with this type, or null when there is none or more than one. */
    public static Field onlyField(Class<?> c,String type){
        Field found=null;
        for(Field f:c.getDeclaredFields())if(type.equals(desc(f.getType()))){if(found!=null)return null;found=f;}
        return found;
    }

    /**
     * A class whose short name moved, only where one thing with a kept name leads to it:
     * the split service is the one class next to SplitScreenHome's super class that extends the AIDL stub,
     * the voice screen callback is the one field type of VoiceMain that implements the AIDL-like interface.
     */
    private static Class<?> moved(String key,ClassLoader loader){
        Class<?> found=null;
        if("service".equals(key)){
            Class<?> home=find(RIGHT+"SplitScreenHome",loader);
            if(home==null || home.getSuperclass()==null)return null;
            String base=home.getSuperclass().getName(),folder=base.substring(0,base.lastIndexOf('.')+1);
            if(!folder.startsWith(RIGHT))return null;
            for(int i=0;i<52;i++){
                char name=(char)(i<26?'a'+i:'A'+i-26);
                Class<?> c=find(folder+name,loader);
                if(c==null && i>=26)break;
                if(c==null || c.getSuperclass()==null || !STUB.equals(c.getSuperclass().getName()))continue;
                if(found!=null)return null;
                found=c;
            }
        }else if("voice-guidance".equals(key)){
            Class<?> main=find(VOICE+"manager.VoiceMain",loader);
            if(main==null)return null;
            for(Field f:main.getDeclaredFields()){
                Class<?> c=f.getType();
                if(c==found || !has(c,"com.mediazen.vrmservice.jni.IVrmVuiCall"))continue;
                if(found!=null)return null;
                found=c;
            }
        }
        return found;
    }

    /** What is not as in the row, or null when everything fits. */
    static String differs(Class<?> c,String[] row){
        if(c==null)return "is not there";
        Field[] fields=null;Method[] methods=null;
        for(int i=3;i<row.length;i++){
            String[] w=row[i].split(" ");
            if("on".equals(w[0]) || "as".equals(w[0]))continue;
            if("extends".equals(w[0])){
                String is=c.getSuperclass()==null?"nothing":c.getSuperclass().getName();
                if(!w[1].equals(is))return "extends "+is+", not "+w[1];
            }else if("implements".equals(w[0])){
                if(!has(c,w[1]))return "does not implement "+w[1];
            }else if("field".equals(w[0])){
                try{String is=desc(c.getDeclaredField(w[1]).getType());if(!w[2].equals(is))return "field "+w[1]+" is "+is+", not "+w[2];}
                catch(NoSuchFieldException missing){return "has no field "+w[1];}
            }else if("shape".equals(w[0])){
                if(methods==null)methods=c.getDeclaredMethods();
                List<String> all=new ArrayList<String>();
                for(Method m:methods)if(!m.isSynthetic())all.add(signature(m));
                String[] sorted=all.toArray(new String[0]);Arrays.sort(sorted);
                StringBuilder b=new StringBuilder();for(String s:sorted){if(b.length()>0)b.append(' ');b.append(s);}
                String is=sorted.length+" "+Integer.toHexString(b.toString().hashCode());
                if(!is.equals(w[1]+" "+w[2]))return "methods are "+is+", not "+w[1]+" "+w[2];
            }else{
                boolean field="fields".equals(w[0]);
                List<String> names=new ArrayList<String>();
                if(field){if(fields==null)fields=c.getDeclaredFields();for(Field f:fields)if(w[1].equals(desc(f.getType())))names.add(f.getName());}
                else{if(methods==null)methods=c.getDeclaredMethods();for(Method m:methods)if(!m.isSynthetic() && w[1].equals(signature(m)))names.add(m.getName());}
                String[] is=names.toArray(new String[0]),want=Arrays.copyOfRange(w,2,w.length);Arrays.sort(is);Arrays.sort(want);
                if(!Arrays.equals(is,want))return w[0]+" "+w[1]+" are "+Arrays.toString(is)+", not "+Arrays.toString(want);
            }
        }
        return null;
    }

    private static boolean has(Class<?> c,String name){for(Class<?> i:c.getInterfaces())if(name.equals(i.getName()))return true;return false;}
    private static Class<?> find(String name,ClassLoader loader){try{return Class.forName(name,false,loader);}catch(ClassNotFoundException | LinkageError missing){return null;}}
    static String signature(Method m){StringBuilder b=new StringBuilder("(");for(Class<?> p:m.getParameterTypes())b.append(desc(p));return b.append(')').append(desc(m.getReturnType())).toString();}
    static String desc(Class<?> c){
        if(c.isArray())return c.getName().replace('.','/');
        if(!c.isPrimitive())return 'L'+c.getName().replace('.','/')+';';
        return c==int.class?"I":c==boolean.class?"Z":c==void.class?"V":c==long.class?"J":c==float.class?"F":c==double.class?"D":c==byte.class?"B":c==char.class?"C":"S";
    }
    private static String product(){
        try{return String.valueOf(Class.forName("android.os.SystemProperties").getMethod("get",String.class).invoke(null,"ro.build.product"));}
        catch(Exception | LinkageError failure){return "";}
    }
    private static void say(String line){
        try{ModContext m=mod;if(m!=null)m.log("stock shape "+line);else android.util.Log.w("CustomSplitShape",line);}catch(RuntimeException | LinkageError ignored){}
    }
}
