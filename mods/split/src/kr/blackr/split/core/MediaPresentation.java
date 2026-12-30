/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;
/** Resolves presentation without treating mere theme installation as visible content. */
public final class MediaPresentation {
 public enum Choice { HIDDEN, BOTTOM, PAGE }
 public enum Display { HIDDEN, BOTTOM, PAGE, THEME_BAR }
 private MediaPresentation(){}
 public static Display resolve(Choice choice, boolean themeIntegration, boolean authenticatedLease, boolean themeBarVisible){
  if(choice==null)throw new IllegalArgumentException("choice");
  if(themeIntegration && authenticatedLease && themeBarVisible && choice==Choice.BOTTOM)return Display.THEME_BAR;
  switch(choice){case BOTTOM:return Display.BOTTOM;case PAGE:return Display.PAGE;default:return Display.HIDDEN;}
 }
}
