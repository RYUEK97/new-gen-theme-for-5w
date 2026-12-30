/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;
final class CustomSplitBarPolicy {
 private CustomSplitBarPolicy(){}
 static boolean preserve(int splitState,boolean hostActive,boolean configured,boolean rightPanel,int contentWidth){
  return splitState==1&&hostActive&&configured&&rightPanel&&contentWidth==1920;
 }
 static boolean holdOpening(int splitState,boolean hostActive,boolean configured,long opened,long now){
  return splitState==1&&!hostActive&&configured&&opened>0&&now>=opened&&now-opened<1500L;
 }
}
