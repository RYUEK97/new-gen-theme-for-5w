/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/** The climate rail can need the shared media feed even when no widget page is open. */
public final class MediaUsePolicy {
    private MediaUsePolicy() {}
    public static boolean needsFeed(boolean ready,boolean priorityScreen,boolean pageVisible,boolean railVisible){
        return ready && !priorityScreen && (pageVisible || railVisible);
    }
}
