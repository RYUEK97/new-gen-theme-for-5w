/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;
/** Uses light colors only when the system explicitly reports its light theme. */
public final class ThemeMode {
 public static boolean isLight(int uiMode) { return (uiMode & 0x30) == 0x10; }
 private ThemeMode() {}
}
