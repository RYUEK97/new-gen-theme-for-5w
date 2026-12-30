/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

/**
 * Where the navigation library keeps what the arrival readout looks up, for the two libraries it was read from:
 * g_hServiceMap and remainTimeList, both exported names of libExSLNavi.so. The rest of the way is the same in both.
 * StylePatch puts these in place of the hash comparison and the two numbers in ArrivalInfoReader.
 */
final class StockNavi {
    private StockNavi() {}
    /** SHA-256 of the library in firmware 261103; the one of 260902 is in ArrivalInfoReader. */
    static final String V261103 = "a1be8d9130d4c49ae0a5f7579dc77e11e8de366a61993ff70bdcaddda7ab4bab";
    private static volatile boolean later;

    /** String.equals() with the hash of 260902, and the library of 261103. */
    static boolean known(String first, String hash) {
        later = V261103.equals(hash);
        return later || first.equals(hash);
    }
    static long services() { return later ? 73754864L : 73296080L; }
    static long remainTimes() { return later ? 74098148L : 73639332L; }
}
