/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/**
 * Who stands on the card of a ringing call. The stock window's own text decides, also what the private mode hides. In its first
 * second that window shows only the number while it looks up the name; the name of the same number may stand there then.
 */
public final class CallerText {
 private CallerText(){}
 /** shown: the text of the stock window; privacy: its check box, 0 off, 1 on, -1 not known; call: what the stock split was told. */
 public static String ringing(String shown,int privacy,PhoneState call){
  String text=shown==null?"":shown;
  if(privacy!=0||call==null||call.kind!=PhoneState.Kind.INCOMING)return text;
  if(text.isEmpty())return call.caller;
  return number(text)&&!call.name.isEmpty()&&!number(call.name)&&same(text,call.number)?call.name:text;
 }
 /** The number under the name on the card; "" when the card shows the number itself, or when the private mode is on or not known. */
 public static String number(String card,int privacy,PhoneState call){
  if(privacy!=0||call==null||call.kind!=PhoneState.Kind.INCOMING||card==null||card.isEmpty()||number(card)||!card.equals(call.name))return "";
  return number(call.number)?call.number:"";
 }
 private static String digits(String value){StringBuilder out=new StringBuilder();for(int i=0;i<value.length();i++){char c=value.charAt(i);if(c>='0'&&c<='9')out.append(c);}return out.toString();}
 private static boolean number(String value){for(int i=0;i<value.length();i++){char c=value.charAt(i);if((c<'0'||c>'9')&&"+-() .*#".indexOf(c)<0)return false;}return !digits(value).isEmpty();}
 /** With and without the country code. */
 private static boolean same(String a,String b){a=digits(a);b=digits(b);int n=Math.min(a.length(),b.length());return a.equals(b)?n>0:n>=8&&a.regionMatches(a.length()-8,b,b.length()-8,8);}
}
