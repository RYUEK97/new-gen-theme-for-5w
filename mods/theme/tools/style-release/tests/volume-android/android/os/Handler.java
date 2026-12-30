package android.os;public class Handler{public Runnable waiting;public long ms;public int posts;
 public final boolean postDelayed(Runnable r,long delay){waiting=r;ms=delay;posts++;return true;}public final void removeCallbacks(Runnable r){if(waiting==r)waiting=null;}}
