/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.media;

/** The DiPO builds this jar was compared with, and the names that differ between them. */
final class CarPlayBuild {
 private static final String[][] KNOWN={
  // md5 of HKMC_DiPO.odex, the class that listens to the CarPlay session, DipoService's "is playing" field, its "voice hint shown" field
  {"3b26cdcbf3c43f75623311f2bdfc3471","com.daudio.app.dipo.service.q","go","iV"}, // 260902
  {"68149781ee02dda1bb1fd3ee5d9f999a","com.daudio.app.dipo.service.r","gp","iX"}, // 261103: "go" is the call status there
 };
 final String listener,playing,hinted;
 private CarPlayBuild(String[] row){listener=row[1];playing=row[2];hinted=row[3];}
 /** Null for any other file: its names are not known. */
 static CarPlayBuild of(String md5){for(String[] row:KNOWN)if(row[0].equals(md5))return new CarPlayBuild(row);return null;}
}
