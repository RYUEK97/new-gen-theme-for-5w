package android.view;public class View{private Object tag;private OnClickListener click;public int drawn;private final android.content.Context context;
 public interface OnClickListener{void onClick(View v);}public View(android.content.Context c){context=c;}public final android.content.Context getContext(){return context;}
 public void setTag(Object o){tag=o;}public Object getTag(){return tag;}public void setOnClickListener(OnClickListener l){click=l;}public boolean performClick(){if(click==null)return false;click.onClick(this);return true;}
 public void invalidate(){drawn++;}public final int getWidth(){return 896;}public final int getHeight(){return 90;}}
