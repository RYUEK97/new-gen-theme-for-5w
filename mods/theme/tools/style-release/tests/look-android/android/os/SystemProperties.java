package android.os;
/** Stand-in: the platform's own class is not in the SDK. */
public final class SystemProperties {
    public static String name = "", value = "";
    public static String get(String key, String none) { return key.equals(name) ? value : none; }
}
