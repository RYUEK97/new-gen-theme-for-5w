/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;
/** Eligibility remains independent of whether the right-hand panel is open. */
final class ArrivalInfoPolicy {
 static boolean shouldShow(boolean wanted,boolean navigationAllowed,Boolean guidance,boolean viewportKnown){return wanted&&navigationAllowed&&Boolean.TRUE.equals(guidance)&&viewportKnown;}
 private ArrivalInfoPolicy(){}
}
