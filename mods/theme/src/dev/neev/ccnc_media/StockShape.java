/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The stock classes this theme hooks or calls by a short name, with the shape they have in firmware 260902
 * (RightScreenHome.odex md5 4e6bcde439ff0a7ef299895ece175474) and in firmware 261103 (87152a888a37532184789b10b9a5b295).
 *
 * Short names are handed out when the stock app is built and count up through the whole app, so in another build "w"
 * can be another method: one stock method that is not a popup would be swallowed. The row lists every name with the
 * same signature; one method more or less anywhere before ours shows up as another list. When no row fits,
 * forName() throws, the caller logs that its hook is unavailable and the stock method runs as it is.
 *
 * The callers ask with the names of 260902. A row of a later firmware says what they are called there; each of these
 * was matched by the code of the method or by the only place that fits, not by its name.
 *
 * Row: the class as it is asked for, then the checks:
 *   is X              the class is called X in this firmware
 *   extends X         direct super class
 *   methods S N...    the declared methods with signature S are exactly these
 *   fields D N...     the declared fields of type D are exactly these
 *   now A=B...        the member A of 260902 is called B in this firmware
 */
public final class StockShape {
    private StockShape() {}
    private static final String RIGHT = "com.mobis.splitscreen.right.", R = "Lcom/mobis/splitscreen/right/", PAGE = "extends " + RIGHT + "k";
    private static final String CONNECTIVITY = "Lcom/hkmc/splitaidl/ConnectivitySplitStatus;", NAVI = "com.mnsoft.navi.", BT = "com.android.settings2.bluetooth.";
    /** The same in both firmwares; only the class itself was renamed. */
    private static final String NAVI_INTS = "methods ()I cZ dA dY dc di dn do dr ds dt du dv eB eC eO eQ ej ek ex fA fI fJ fO fZ fl fq getBTPhoneStatus"
            + " getOccupationConsentState getOccupationPopupState getRegulationStatus getStepOfSpecValue"
            + " getTelephoneStatus getVehicleIntakeStatus nativeGetRPIsRunning";
    private static final String BT_NOTICE = "methods (Ljava/lang/String;Landroid/content/Context;I)V a",
            BT_OSD = "methods (Landroid/content/Context;Ljava/lang/String;ILjava/util/ArrayList;)V a", BT_CONTEXT = "methods (Landroid/content/Context;)V C D E F I J K T aB aF aG aI aJ aN aQ ab ac ad ai aj ak ao ap aq ar as at au av z";
    static final String SERVICE = RIGHT + "k.w";
    static final String[][] V260902 = {
        // media popups: w, eR and aa(boolean) show them
        {RIGHT + "p.j", PAGE, "methods ()V A cE f setDefaultValues w y"},
        {RIGHT + "media.a", PAGE, "methods ()V aS aT f setDefaultValues w y"},
        {RIGHT + "v.a", PAGE, "methods ()V A eN eO eP eR eS eT eU eV f fa", "methods ()Z cS eQ eW eX eY eZ fb", "fields " + R + "r/i; wv", "fields Landroid/graphics/Bitmap; vV"},
        {RIGHT + "i.A", PAGE, "methods (Z)V H V W X Z aU aV aW aX aY aZ aa f p r x"},
        {RIGHT + "i.D", "extends " + RIGHT + "i.A", "methods (Z)V H V W X Y Z aa f r x"},
        // "media off" page
        {RIGHT + "q", PAGE, "methods ()V ad f fv fw w", "methods ()Z isOsdShowing"},
        // CarPlay / Android Auto music popup and the state it shows
        {RIGHT + "connectivity.n", PAGE, "methods (I)V ae cr cs ct cu cv cw", "methods ()" + R + "connectivity/e; lS"},
        {RIGHT + "connectivity.e", "extends java.lang.Object", "fields " + CONNECTIVITY + " iU"},
        // built-in station pictures
        {RIGHT + "i.l", "extends java.lang.Object", "methods ()" + R + "i/l; dP", "methods (Ljava/lang/String;)I o"},
        // the Bluetooth popup over the map: the readers tell it from the other popups by the fields nG, oI and wv
        {RIGHT + "SplitScreenHome", "extends " + RIGHT + "k.q", "fields " + R + "SplitScreenHome; nG", "fields " + R + "v/a; oI"},
        {RIGHT + "r.i", "extends java.lang.Object", "methods (II)V show", "methods ()Z isOsdShowing mP mQ mR"},
        // the split service; its other names come from the AIDL file
        {SERVICE, "extends com.hkmc.splitaidl.ISplitServiceManager$Stub"},
        // page dots of the edge handle: the page on screen and the number of each page
        {RIGHT + "SlidingView", "extends android.view.ViewGroup", "fields I fD fE fs fu fv fx fy mY"},
        {RIGHT + "F", "extends java.lang.Object", "methods ()I getIndex iO"},
        // navigation: ej is the kind of screen the map shows
        {NAVI + "b.i", "extends java.lang.Object", NAVI_INTS},
        // Bluetooth settings: the "disconnected" notice and its popup
        {BT + "iP", "extends java.lang.Object", BT_NOTICE, BT_OSD, BT_CONTEXT},
    };
    /** Only what is not as in 260902. The other classes fit their row above and do the same. */
    static final String[][] V261103 = {
        {RIGHT + "p.j", PAGE, "methods ()V A cG f setDefaultValues w y"},
        {RIGHT + "v.a", PAGE, "methods ()V A eP eQ eR eT eU eV eW eX f fc", "methods ()Z cU eS eY eZ fa fb fd", "fields " + R + "r/i; wC", "fields Landroid/graphics/Bitmap; wc", "now eR=eT wv=wC vV=wc"},
        {RIGHT + "q", "is " + RIGHT + "r", PAGE, "methods ()V ad f fx fy w", "methods ()Z isOsdShowing"},
        {RIGHT + "connectivity.n", PAGE, "methods (I)V ae cr cs ct cu cv cw", "methods ()" + R + "connectivity/e; lX", "now lS=lX"},
        {RIGHT + "connectivity.e", "extends java.lang.Object", "fields " + CONNECTIVITY + " iW", "now iU=iW"},
        {RIGHT + "i.l", "extends java.lang.Object", "methods ()" + R + "i/l; dR", "methods (Ljava/lang/String;)I o", "now dP=dR"},
        {RIGHT + "SplitScreenHome", "extends " + RIGHT + "k.q", "fields " + R + "SplitScreenHome; nN", "fields " + R + "v/a; oP", "now nG=nN oI=oP"},
        {RIGHT + "r.i", "extends java.lang.Object", "methods (II)V show", "methods ()Z isOsdShowing mT mU mV"},
        {RIGHT + "SlidingView", "extends android.view.ViewGroup", "fields I eZ fb fc fe ff fk fl mY", "now fx=fe"},
        {RIGHT + "F", "extends java.lang.Object", "methods ()I getIndex iS"},
        {NAVI + "b.i", "is " + NAVI + "util.NaviConfig", "extends java.lang.Object", NAVI_INTS},
        {BT + "iP", "is " + BT + "iO", "extends java.lang.Object", BT_NOTICE, BT_OSD, BT_CONTEXT},
    };
    static final String[][][] ROWS = {V260902, V261103};

    /** Class or the reason it does not fit, per class name and loader. Each class is compared once. */
    private static final Map<String, Object> KNOWN = new HashMap<String, Object>();
    /** The row each of these classes fits. */
    private static final Map<Class<?>, String[]> FITS = new HashMap<Class<?>, String[]>();

    /** Class.forName() for the classes above. StylePatch puts it and the look-ups below in place of the plain ones. */
    public static Class<?> forName(String name, boolean initialize, ClassLoader loader) throws ClassNotFoundException {
        Object known = look(name, loader);
        if (known instanceof Class) return (Class<?>) known;
        throw new ClassNotFoundException(name + " " + known);
    }

    /** The same without the exception: null when this build has something else there. */
    static Class<?> get(String name, ClassLoader loader) {
        Object known = look(name, loader);
        return known instanceof Class ? (Class<?>) known : null;
    }

    /** Class.getDeclaredField(), getDeclaredMethod() and getMethod() with the name of 260902. */
    public static Field field(Class<?> c, String name) throws NoSuchFieldException { return c.getDeclaredField(now(c, name)); }
    public static Method method(Class<?> c, String name, Class<?>[] types) throws NoSuchMethodException { return c.getDeclaredMethod(now(c, name), types); }
    public static Method open(Class<?> c, String name, Class<?>[] types) throws NoSuchMethodException { return c.getMethod(now(c, name), types); }

    /** What this build calls the member; a class without a row keeps its names. */
    private static synchronized String now(Class<?> c, String name) {
        String[] row = FITS.get(c);
        if (row != null) for (String part : row) if (part.startsWith("now "))
            for (String pair : part.split(" ")) if (pair.startsWith(name + "=")) return pair.substring(name.length() + 1);
        return name;
    }

    private static synchronized Object look(String name, ClassLoader loader) {
        String id = name + '@' + System.identityHashCode(loader);
        Object known = KNOWN.get(id);
        if (known != null) return known;
        String why = null;
        for (String[][] firmware : ROWS) for (String[] row : firmware) if (known == null && row[0].equals(name)) {
            String not;
            try {
                Class<?> c = Class.forName(row[1].startsWith("is ") ? row[1].substring(3) : name, false, loader);
                not = differs(c, row);
                if (not == null) { known = c; FITS.put(c, row); }
            } catch (ClassNotFoundException e) { not = "is not there";
            } catch (RuntimeException e) { not = "cannot be compared: " + e;
            } catch (LinkageError e) { not = "cannot be compared: " + e; }
            why = why == null ? not : why + ", or " + not;
        }
        if (known == null) {
            known = why == null ? "is not in the list" : why;
            try { android.util.Log.w("ccNCStockShape", name + " " + known + "; the stock app keeps its own"); } catch (RuntimeException ignored) {}
        }
        KNOWN.put(id, known);
        return known;
    }

    /** The one declared field of c with this type, or null when there is none or more than one. */
    static Field onlyField(Class<?> c, String type) {
        Field found = null;
        for (Field f : c.getDeclaredFields()) if (type.equals(f.getType().getName())) { if (found != null) return null; found = f; }
        return found;
    }

    /** What is not as in the row, or null when everything fits. */
    static String differs(Class<?> c, String[] row) {
        Method[] methods = null;
        for (int i = 1; i < row.length; i++) {
            String[] w = row[i].split(" ");
            if ("is".equals(w[0]) || "now".equals(w[0])) continue;
            if ("extends".equals(w[0])) {
                String is = c.getSuperclass() == null ? "nothing" : c.getSuperclass().getName();
                if (!w[1].equals(is)) return "extends " + is + ", not " + w[1];
                continue;
            }
            List<String> names = new ArrayList<String>();
            if ("fields".equals(w[0])) {
                for (Field f : c.getDeclaredFields()) if (w[1].equals(desc(f.getType()))) names.add(f.getName());
            } else {
                if (methods == null) methods = c.getDeclaredMethods();
                for (Method m : methods) if (!m.isSynthetic() && w[1].equals(signature(m))) names.add(m.getName());
            }
            String[] is = names.toArray(new String[0]), want = Arrays.copyOfRange(w, 2, w.length);
            Arrays.sort(is); Arrays.sort(want);
            if (!Arrays.equals(is, want)) return w[0] + " " + w[1] + " are " + Arrays.toString(is) + ", not " + Arrays.toString(want);
        }
        return null;
    }

    private static String signature(Method m) {
        StringBuilder b = new StringBuilder("(");
        for (Class<?> p : m.getParameterTypes()) b.append(desc(p));
        return b.append(')').append(desc(m.getReturnType())).toString();
    }

    private static String desc(Class<?> c) {
        if (c.isArray()) return c.getName().replace('.', '/');
        if (!c.isPrimitive()) return 'L' + c.getName().replace('.', '/') + ';';
        return c == int.class ? "I" : c == boolean.class ? "Z" : c == void.class ? "V" : c == long.class ? "J" : c == float.class ? "F"
                : c == double.class ? "D" : c == byte.class ? "B" : c == char.class ? "C" : "S";
    }
}
