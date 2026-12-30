package android.graphics;public class Paint{public enum Style{FILL,STROKE}public enum Cap{ROUND}public enum Align{LEFT}public int color;public float size;public Paint(int flags){}
 public void setStyle(Style s){}public void setColor(int c){color=c;}public void setTextAlign(Align a){}public Typeface setTypeface(Typeface t){return t;}public void setTextSize(float s){size=s;}
 public float measureText(String t){return t.length()*size*.9f;}public float ascent(){return -size;}public float descent(){return size/4;}public void setStrokeWidth(float w){}public void setStrokeCap(Cap c){}}
