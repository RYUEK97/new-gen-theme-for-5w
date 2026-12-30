/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package android.graphics;public class Canvas{public final java.util.List<String> all=new java.util.ArrayList<>();
 private static String hex(Paint p){return Integer.toHexString(p.color&0xffffff);}public int save(){return 0;}public void restore(){}public void scale(float x,float y){}
 public void drawRoundRect(RectF r,float x,float y,Paint p){all.add("box "+hex(p)+" "+Math.round(r.left)+"-"+Math.round(r.right)+" r"+Math.round(x));}
 public void drawRect(float l,float t,float r,float b,Paint p){all.add("bar "+hex(p)+" "+Math.round(l)+"-"+Math.round(r));}
 public void drawText(String t,float x,float y,Paint p){all.add("text "+t+" "+hex(p)+" "+Math.round(x));}public void drawPath(Path p,Paint q){all.add("shape "+hex(q));}
 public void drawArc(RectF r,float a,float b,boolean c,Paint p){all.add("wave");}public void drawLine(float a,float b,float c,float d,Paint p){all.add("line "+hex(p));}}
