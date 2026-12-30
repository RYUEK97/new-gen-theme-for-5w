package android.os;
/** The battery reader's thread: its jobs are thrown away, only its looper is asked for. */
public class HandlerThread { public HandlerThread(String name){} public void start(){} public Looper getLooper(){return Looper.MAIN;} public boolean quit(){return true;} }
