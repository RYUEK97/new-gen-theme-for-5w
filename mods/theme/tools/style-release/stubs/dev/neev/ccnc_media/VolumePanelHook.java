/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;
/** Stand-in for the base module's volume window: only what VolumeBand reads. Not shipped. */
final class VolumePanelHook {
    static final class Panel extends android.view.View {
        final android.graphics.Paint paint=new android.graphics.Paint(3);int value,min,max;boolean muted;String label;
        Panel(android.content.Context c){super(c);}
    }
}
