/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;
/** The navigation process owns its existing notice; projection screens never show this overlay. */
final class GlobalNoticePolicy {
 static boolean canShow(String pkg){return pkg!=null&&!pkg.isEmpty()&&!pkg.equals("com.mnsoft.navi")&&!pkg.equals("com.daudio.app.dipo")&&!pkg.startsWith("com.google.android.projection")&&!pkg.startsWith("com.google.android.apps.automotive");}

 static boolean ownScreen(int mode,String pkg){String own=mode>=2&&mode<=4?"com.hkmc.av.app.radioge":mode==49?"com.daudio.av.app.usbmusic":mode==54?"com.daudio.av.app.btaudio.ui":mode==131||mode==132?"com.daudio.app.musicstreaming":null;return own!=null&&own.equals(pkg);}
 private GlobalNoticePolicy(){}
}
