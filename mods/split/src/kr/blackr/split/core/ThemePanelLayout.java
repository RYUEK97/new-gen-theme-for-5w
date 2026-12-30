/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;
/** An installed theme is not evidence that its bar can receive touches. */
public final class ThemePanelLayout {
 public enum Mode { CENTERED, RESERVE_THEME_BAR }
 private ThemePanelLayout(){}
 public static Mode choose(boolean installed,boolean barAvailable,boolean verifiedFreeRegion,boolean stockPriority){
  return installed&&barAvailable&&verifiedFreeRegion&&!stockPriority?Mode.RESERVE_THEME_BAR:Mode.CENTERED;
 }
}
