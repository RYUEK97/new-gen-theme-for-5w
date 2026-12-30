/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * The last answer about the seats, the wheel and the fan. The split asks once a second; a card or bar that is made anew
 * between two questions shows this instead of "연결 중". Only for the eye: a press is checked by its own session.
 */
public final class ClimateMemory {
    static final long FRESH_MS=2000;
    private int[] state;
    private long session, at;
    /** No state or no session is an answer too: nothing is known any more. */
    public void answer(long now,long from,int[] values) { state=values==null || from<=0 ? null : values.clone(); session=from; at=now; }
    /** Null when it is too old or from another session than the one asked now. */
    public int[] recent(long now,long current) {
        return state==null || current<=0 || current!=session || now<at || now-at>FRESH_MS ? null : state.clone();
    }
}
