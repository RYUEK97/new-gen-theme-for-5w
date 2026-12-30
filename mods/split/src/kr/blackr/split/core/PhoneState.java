/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.core;

/** Interprets only states observed on the target head unit. Unknown states stay unknown. */
public final class PhoneState {
 public enum Kind { IDLE, INCOMING, ACTIVE, UNKNOWN }
 public final Kind kind;
 public final String caller;
 /** The two parts of caller, each "" when the stock did not say it. */
 public final String name,number;
 public final long elapsedMillis;
 private PhoneState(Kind kind,String name,String number,long elapsedMillis){this.kind=kind;this.name=name;this.number=number;caller=name.isEmpty()?number:name;this.elapsedMillis=elapsedMillis;}
 public static PhoneState fromStock(int status,String name,String number,long elapsedMillis){
  Kind kind=status==0?Kind.IDLE:status==4?Kind.INCOMING:status==2?Kind.ACTIVE:Kind.UNKNOWN;
  if(kind==Kind.IDLE||kind==Kind.UNKNOWN)return new PhoneState(kind,"","",-1);
  long elapsed=kind==Kind.ACTIVE&&elapsedMillis>=0&&elapsedMillis<=7L*24*60*60*1000?elapsedMillis:-1;
  return new PhoneState(kind,clean(name),clean(number),elapsed);
 }
 private static String clean(String value){if(value==null)return "";String s=value.trim();return s.length()>80?"":s;}
}
