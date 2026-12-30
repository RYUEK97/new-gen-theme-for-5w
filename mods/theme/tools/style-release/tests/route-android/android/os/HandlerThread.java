/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package android.os;
/** The battery reader's thread: its jobs are thrown away, only its looper is asked for. */
public class HandlerThread { public HandlerThread(String name){} public void start(){} public Looper getLooper(){return Looper.MAIN;} public boolean quit(){return true;} }
