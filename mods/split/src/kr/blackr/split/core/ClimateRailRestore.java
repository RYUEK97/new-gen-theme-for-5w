/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/** Research-only state for a standalone rail displaced by a temporary panel.
 * The caller applies the returned value only after the owned panel is closed. */
public final class ClimateRailRestore {
    private static final long LIMIT_MS = 10000;
    private boolean captured, owned, closing, original;
    private long start, closeStarted, generation;


    public long capture(long now, int splitState, boolean railRequested) {
        if (now < 0 || splitState != 0 || captured) return -1;
        captured = true; owned = false; closing = false;
        original = railRequested; start = now;
        return ++generation;
    }


    public void openedOwned(long token) { if (captured && token == generation) owned = true; }
    public void reopened(long token) { if (captured && token == generation) closing = false; }
    public void closeRequested(long token, long now) {
        if (captured && token == generation && !closing && now >= start) {
            closing = true; closeStarted = now;
        }
    }


    public void cancel() { captured = false; owned = false; closing = false; generation++; }

    /** Null: no restoration; Boolean: original standalone rail request. */
    public Boolean observe(long token, long now, int splitState, boolean priority) {
        if (!captured || token != generation) return null;
        if (priority || now < start || (closing && (now < closeStarted || now - closeStarted > LIMIT_MS))
                || (splitState != 0 && splitState != 1)) {
            cancel(); return null;
        }
        if (!owned || !closing || splitState != 0) return null;
        Boolean result = Boolean.valueOf(original);
        cancel();
        return result;
    }
}
