/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import java.util.Arrays;









final class UsbCover {
 /** The song has no cover, or what it has is none (the player then sends 16 empty bytes). */
 static final byte[] NONE=new byte[0];
 /** From the player's word that the cover is made to its next status, which it sends right behind. */
 static final long SETTLE_MS=200;
 private String name,song,file,madeFor;private byte[] art,before;private long madeAt=-1;

 /** The split status; false when it says the same as the last one. */
 synchronized boolean status(String title,byte[] cover){
  if(title==null)title="";boolean next=!title.equals(name);
  if(!next&&Arrays.equals(cover,art))return false;
  if(next){name=title;before=art;}
  art=cover==null?null:cover.clone();return true;
 }
 /** The widget broadcast: its title and the file its cover was made from, null for what it does not say. */
 synchronized void broadcast(String title,String made,long now){
  if(title!=null&&!title.equals(song)){song=title;madeAt=-1;}
  if(made==null||song==null)return;
  // Asked by a widget the player says its last file again, also while the next cover is not made yet.
  if(!made.equals(file)){file=made;madeFor=song;madeAt=now;}else if(madeAt<0&&song.equals(madeFor))madeAt=now;
 }
 /** Title of the last broadcast, or null. */
 synchronized String song(){return song;}
 /** The cover of this song, NONE when it has none, null while that is not known. */
 synchronized byte[] of(String title,long now){
  if(title==null||title.length()==0||!title.equals(name))return null;
  boolean none=art==null||art.length<32,made=title.equals(song)&&madeAt>=0&&now-madeAt>=SETTLE_MS;
  if(!made&&(none||Arrays.equals(art,before)))return null;
  return none?NONE:art;
 }
}
