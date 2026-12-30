/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import android.util.Log;
import java.io.File;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import kr.blackr.split.hook.ShapeLoader;

/**
 * The guard in front of the stock short names, on the stock classes of 260902 and of 261103: each member asked for by
 * its 260902 name is the one that was matched by its code; on a build where the names moved by one the class is refused,
 * once and with one line. The Bluetooth command goes to the stock listener itself, never through a command method
 * picked by its short name.
 */
public final class StockShapeTest {
    static final String R = "com.mobis.splitscreen.right.", RD = "Lcom/mobis/splitscreen/right/", LISTENER = "Lcom/hkmc/splitaidl/ISplitBtAudioListener;";
    static final String NAVI = "com.mnsoft.navi.", BT = "com.android.settings2.bluetooth.";
    /** What the theme hooks, calls or reads: class and member of 260902, type or signature, then what they are called in 261103. */
    static final String[][] USED = {
        {R + "p.j", "w", "()V", R + "p.j", "w"}, {R + "media.a", "w", "()V", R + "media.a", "w"}, {R + "v.a", "eR", "()V", R + "v.a", "eT"},
        {R + "i.A", "aa", "(Z)V", R + "i.A", "aa"}, {R + "i.D", "aa", "(Z)V", R + "i.D", "aa"}, {R + "q", "w", "()V", R + "r", "w"},
        {R + "connectivity.n", "cr", "(I)V", R + "connectivity.n", "cr"}, {R + "connectivity.n", "lS", "()" + RD + "connectivity/e;", R + "connectivity.n", "lX"},
        {R + "connectivity.e", "iU", "Lcom/hkmc/splitaidl/ConnectivitySplitStatus;", R + "connectivity.e", "iW"},
        {R + "r.i", "show", "(II)V", R + "r.i", "show"}, {R + "i.l", "o", "(Ljava/lang/String;)I", R + "i.l", "o"}, {R + "i.l", "dP", "()" + RD + "i/l;", R + "i.l", "dR"},
        {R + "SplitScreenHome", "nG", RD + "SplitScreenHome;", R + "SplitScreenHome", "nN"}, {R + "SplitScreenHome", "oI", RD + "v/a;", R + "SplitScreenHome", "oP"},
        {R + "v.a", "wv", RD + "r/i;", R + "v.a", "wC"}, {R + "v.a", "vV", "Landroid/graphics/Bitmap;", R + "v.a", "wc"},
        {R + "SlidingView", "fx", "I", R + "SlidingView", "fe"}, {R + "F", "getIndex", "()I", R + "F", "getIndex"},
        {NAVI + "b.i", "ej", "()I", NAVI + "util.NaviConfig", "ej"},
        {BT + "iP", "a", "(Ljava/lang/String;Landroid/content/Context;I)V", BT + "iO", "a"}, {BT + "iP", "a", "(Landroid/content/Context;Ljava/lang/String;ILjava/util/ArrayList;)V", BT + "iO", "a"},
    };
    /** Read as well, by names that are the same in both and need no row. */
    static final String[][] PLAIN = {{R + "r.i", "mState"}, {R + "v.a", "mSongName"}, {R + "v.a", "mArtist"}};
    /** All classes that are asked for. */
    static final List<String> NAMES = new ArrayList<String>();
    static { for (String[] row : StockShape.V260902) NAMES.add(row[0]); }
    /** 0: 260902, 1: 261103 */
    static int firmware;
    static File[] lists; static Object unsafe;
    static void check(boolean value, String why) { if (!value) throw new AssertionError(why + "\n  log: " + Log.lines); }
    static ShapeLoader car() throws Exception { Log.lines.clear(); ShapeLoader.CALLS.clear(); return new ShapeLoader(lists[firmware]); }
    static String real(String name) { if (firmware == 1) for (String[] u : USED) if (u[0].equals(name)) return u[3]; return name; }
    static boolean fits(String name, ClassLoader loader) {
        boolean found;
        try { Class<?> c = StockShape.forName(name, false, loader); check(c.getName().equals(real(name)) && c.getClassLoader() == loader, "the named class"); found = true; }
        catch (ClassNotFoundException refused) { check(refused.getMessage().startsWith(name + " "), "says which: " + refused); found = false; }
        check(found == (StockShape.get(name, loader) != null), "both look-ups agree");
        return found;
    }
    static Class<?> type(String d, ClassLoader l) throws Exception {
        return d.equals("I") ? int.class : d.equals("Z") ? boolean.class : d.equals("V") ? void.class : Class.forName(d.startsWith("[") ? d.replace('/', '.') : d.substring(1, d.length() - 1).replace('/', '.'), false, l);
    }
    static Class<?>[] types(String signature, ClassLoader l) throws Exception {
        List<Class<?>> all = new ArrayList<Class<?>>();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[*(?:L[^;]+;|[A-Z])").matcher(signature.substring(1, signature.indexOf(')')));
        while (m.find()) all.add(type(m.group(), l));
        return all.toArray(new Class<?>[0]);
    }
    /** The members the theme gets when it asks by the names of 260902. */
    static void members(ClassLoader l) throws Exception {
        for (String[] u : USED) {
            Class<?> c = StockShape.forName(u[0], false, l);
            String want = firmware == 0 ? u[1] : u[4];
            if (u[2].startsWith("(")) {
                Class<?>[] p = types(u[2], l);
                Method m = StockShape.method(c, u[1], p);
                check(m.getName().equals(want) && m.getDeclaringClass() == c && m.getReturnType() == type(u[2].substring(u[2].indexOf(')') + 1), l), u[0] + "." + u[1] + " is " + m);
                if ((m.getModifiers() & 1) != 0) check(StockShape.open(c, u[1], p).equals(m), "public " + m);
            } else {
                Field f = StockShape.field(c, u[1]);
                check(f.getName().equals(want) && f.getType() == type(u[2], l), u[0] + "." + u[1] + " is " + f);
            }
        }
        for (String[] u : PLAIN) check(StockShape.field(StockShape.forName(u[0], false, l), u[1]).getName().equals(u[1]), "plain " + u[1]);
        check(StockShape.method(String.class, "length", new Class<?>[0]).getName().equals("length"), "a class without a row");
        try { StockShape.field(StockShape.forName(R + "r.i", false, l), "gone"); check(false, "a member that is not there"); } catch (NoSuchFieldException expected) {}
    }
    /** What one more member in front does to a row of names: each moves to the next one's name. */
    static void shift(ShapeLoader l, String type, String signature, String added) {
        List<String[]> row = new ArrayList<String[]>();
        for (String[] m : signature.startsWith("(") ? l.shape(type).methods : l.shape(type).fields) if (m[1].equals(signature) && !m[2].contains("synthetic")) row.add(m);
        check(!row.isEmpty(), "row of " + type + signature);
        for (int i = 0; i < row.size(); i++) row.get(i)[0] = i + 1 < row.size() ? row.get(i + 1)[0] : added;
    }
    /** Only this class is refused, in one line however often it is asked. */
    static void only(String name, ShapeLoader l, String why) {
        for (int i = 0; i < 3; i++) for (String n : NAMES) check(fits(n, l) == !n.equals(name), n + " with " + name + " " + why);
        check(Log.lines.size() == 1 && Log.lines.get(0).contains(name + " ") && Log.lines.get(0).contains(why), "one line about " + name + " " + why);
    }

    static Object make(Class<?> c) throws Exception { return unsafe.getClass().getMethod("allocateInstance", Class.class).invoke(unsafe, c); }
    static Object make(String name, ClassLoader l) throws Exception { return make(Class.forName(name, false, l)); }
    static void set(Object target, String type, Object value) throws Exception {
        for (Field f : target.getClass().getDeclaredFields()) if (f.getType().getName().equals(type)) { f.setAccessible(true); f.set(target, value); return; }
        throw new AssertionError(type);
    }
    static boolean send(StockBtControlBridge b) throws Exception { Method m = StockBtControlBridge.class.getDeclaredMethod("callStock"); m.setAccessible(true); return (Boolean) m.invoke(b); }
    /** A split service with its listener on this build; answers what arrived at the listener, or null when nothing was kept. */
    static List<String> press(ShapeLoader l, String service, String commands, final boolean dead) throws Exception {
        final List<String> got = new ArrayList<String>();
        Object owner = make(service, l), target = make(commands, l);
        set(owner, commands, target);
        Class<?> type = Class.forName("com.hkmc.splitaidl.ISplitBtAudioListener", false, l);
        StockBtControlBridge b = new StockBtControlBridge();
        check(!send(b), "nothing kept yet");
        if (!b.capture(owner)) { check(!send(b), "nothing kept"); return null; }
        check(!send(b) && got.isEmpty(), "no listener registered");
        set(target, type.getName(), Proxy.newProxyInstance(l, new Class<?>[]{type}, new InvocationHandler() {
            public Object invoke(Object p, Method m, Object[] a) throws Throwable { got.add(m.getName() + Arrays.toString(a)); if (dead) throw new IllegalStateException("dead"); return null; }
        }));
        check(b.capture(owner), "asked again");
        check(send(b) == !dead, "answer");
        b.clear();
        check(!send(b), "cleared");
        check(ShapeLoader.CALLS.isEmpty(), "no stock method of its own is called: " + ShapeLoader.CALLS);
        return got;
    }

    static void run() throws Exception {
        String fw = firmware == 0 ? "260902" : "261103";
        ShapeLoader known = car();
        for (int i = 0; i < 2; i++) for (String n : NAMES) check(fits(n, known), n + " of " + fw);
        check(Log.lines.isEmpty(), "nothing to say on " + fw);
        members(known);
        for (String[] u : USED) {
            String type = firmware == 0 ? u[0] : u[3], name = firmware == 0 ? u[1] : u[4], kind = u[2].startsWith("(") ? "methods " : "fields ";
            boolean there = false; for (String[] m : kind.equals("fields ") ? known.shape(type).fields : known.shape(type).methods) there |= m[0].equals(name) && m[1].equals(u[2]);
            boolean compared = false; for (String[][] table : StockShape.ROWS) for (String[] row : table) if (row[0].equals(u[0])) for (String c : row) compared |= c.startsWith(kind + u[2] + " ") && Arrays.asList(c.split(" ")).contains(name);
            check(there && compared, "the row of " + u[0] + " has " + name + u[2]);
        }
        check(!fits(R + "k", known), "a class without a row is never answered");

        for (String[] u : USED) {
            String type = real(u[0]), kind = u[2].startsWith("(") ? "methods " : "fields ";
            ShapeLoader l = car(); shift(l, type, u[2], "zz"); only(u[0], l, kind + u[2]);
            l = car(); (kind.equals("fields ") ? l.shape(type).fields : l.shape(type).methods).add(new String[]{"zz", u[2], "private"}); only(u[0], l, kind + u[2]);
        }
        String off = real(R + "q");
        ShapeLoader l = car(); l.shape(R + "p.j").sup = "java.lang.Object"; only(R + "p.j", l, "extends java.lang.Object");
        l = car(); l.rename(R + "media.a", R + "media.zz"); only(R + "media.a", l, "is not there");
        l = car(); l.rename(real(NAVI + "b.i"), NAVI + "zz"); only(NAVI + "b.i", l, "is not there");
        l = car(); for (String[] m : l.shape(off).methods) if (m[0].equals("isOsdShowing")) m[1] = "()Lgone/Type;"; l.absent.add("gone.Type"); only(R + "q", l, "cannot be compared");
        // The class of the next page got this name: another class, its own list of names.
        l = car(); l.rename(R + "p.j", R + "p.k"); l.rename(R + "media.a", R + "p.j"); check(!fits(R + "p.j", l) && !fits(R + "media.a", l) && fits(R + "v.a", l), "moved classes");

        String s = R + "k.w", q = R + "k.q"; List<String> one = Arrays.asList("onDoCommand[0]");
        check(one.equals(press(car(), s, q, false)), fw);
        check(one.equals(press(car(), s, q, true)), "a dead listener is no success");
        l = car(); shift(l, q, "(I)V", "zz"); check(one.equals(press(l, s, q, false)), "another at(int)");
        l = car(); l.rename(q, R + "k.p"); check(one.equals(press(l, s, R + "k.p", false)), "another holder");
        l = car(); for (String[] m : l.shape(q).fields) if (m[1].equals(LISTENER)) m[0] = "BC"; check(one.equals(press(l, s, q, false)), "another field name");
        l = car(); l.shape(q).fields.add(new String[]{"BD", LISTENER, "private"}); check(press(l, s, q, false) == null, "two listeners");
        l = car(); l.shape(s).fields.add(new String[]{"Rm", "I", "private"}); check(press(l, s, q, false) == null, "two fields in the service");
        l = car(); l.shape(s).sup = "java.lang.Object"; check(press(l, s, q, false) == null, "not the split service");
        l = car(); l.rename(s, R + "k.x"); check(press(l, R + "k.x", q, false) == null, "service under another name");
        System.out.println("StockShapeTest ok on " + fw + ": " + NAMES.size() + " classes, " + USED.length + " members, refused when a name moves");
    }

    public static void main(String[] args) throws Exception {
        lists = new File[]{new File(args[0]), new File(args[1])};
        Field f = Class.forName("sun.misc.Unsafe").getDeclaredField("theUnsafe"); f.setAccessible(true); unsafe = f.get(null);
        for (firmware = 0; firmware < 2; firmware++) run();
        check(!new StockBtControlBridge().capture(null) && !new StockBtControlBridge().capture("text"), "something else");
        // On 261103 other classes and members have these names of 260902.
        firmware = 1; ShapeLoader l = car();
        check(l.shapes.containsKey(R + "q") && l.shapes.containsKey(BT + "iP") && !l.shapes.containsKey(NAVI + "b.i"), "the old names are taken");
        for (String[] pair : new String[][]{{R + "v.a", "eR", "()V"}, {R + "connectivity.n", "lS", "()"}}) {
            boolean there = false; for (String[] m : l.shape(pair[0]).methods) there |= m[0].equals(pair[1]) && m[1].startsWith(pair[2]);
            Class<?> c = StockShape.forName(pair[0], false, l);
            if (there) check(!StockShape.method(c, pair[1], new Class<?>[0]).getName().equals(pair[1]), "not the other " + pair[1]);
        }
        // The library of either firmware, and no other.
        String first = "de162d7015504906105037ae306d1514655791bc04d5e8a5caed10ff476b73b3";
        check(StockNavi.known(first, first) && StockNavi.services() == 0x45e68d0L && StockNavi.remainTimes() == 0x463a5a4L, "library of 260902");
        check(StockNavi.known(first, StockNavi.V261103) && StockNavi.services() == 0x46568f0L && StockNavi.remainTimes() == 0x46aa5e4L, "library of 261103");
        check(!StockNavi.known(first, "00" + first.substring(2)) && !StockNavi.known(first, ""), "another library");
        System.out.println("StockNavi ok");
    }
}
