package android.view;public interface WindowManager{void addView(View v,ViewGroup.LayoutParams p);void updateViewLayout(View v,ViewGroup.LayoutParams p);
 class LayoutParams extends ViewGroup.LayoutParams{public static final int FLAG_NOT_TOUCHABLE=16;public int flags;}}
