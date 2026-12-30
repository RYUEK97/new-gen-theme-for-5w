package android.content;
import android.os.Bundle;
public class Intent {
    public static final int FLAG_RECEIVER_REGISTERED_ONLY=0x40000000;
    private final String action; private final Bundle extras=new Bundle();
    public Intent(String a){action=a;} public String getAction(){return action;} public Bundle getExtras(){return extras;}
    public Intent putExtra(String k,Object v){extras.all.put(k,v);return this;}
    public int getIntExtra(String k,int d){Object v=extras.all.get(k);return v instanceof Integer?(Integer)v:d;}
    public Intent setPackage(String p){return this;} public Intent addFlags(int f){return this;}
}
