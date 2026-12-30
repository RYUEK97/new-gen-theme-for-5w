/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package android.os;
/** Stand-in: the platform's own class is not in the SDK. */
public final class SystemProperties {
    public static String name = "", value = "";
    public static String get(String key, String none) { return key.equals(name) ? value : none; }
}
