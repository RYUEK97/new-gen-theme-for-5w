/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package dev.neev.ccnc_media;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.*;
import android.widget.*;
import java.util.ArrayList;






public final class AppSlotSheet {
 public static final String FULLSCREEN_CONTENT_TAG="ccnc_apps_fullscreen_content";
 static final int PLEOS_COLUMNS=5, PLEOS_ROWS=2;
 // Send the framework parcelable class name across processes, retaining its callback binder.
 public static android.os.ResultReceiver remoteReceiver(android.os.ResultReceiver receiver) {
  android.os.Parcel parcel=android.os.Parcel.obtain();
  try {
   receiver.writeToParcel(parcel,0);
   parcel.setDataPosition(0);
   return android.os.ResultReceiver.CREATOR.createFromParcel(parcel);
  } finally {parcel.recycle();}
 }
 public interface Listener { void finished(int index); }

 static Drawable icon(Context context,String key){
  try {
   android.content.ComponentName component=android.content.ComponentName.unflattenFromString(key);
   return component==null?context.getPackageManager().getApplicationIcon(key):context.getPackageManager().getActivityIcon(component);
  }catch(android.content.pm.PackageManager.NameNotFoundException | RuntimeException ignored){return null;}
 }
 static Typeface stockFont(){
  try{return Typeface.createFromFile("/system/fonts/Mobis-Regular.ttf");}catch(RuntimeException ignored){return Typeface.DEFAULT;}
 }
 /** Number of pages for the Pleos grid. */
 static int pages(int count){return Math.max(1,(count+PLEOS_COLUMNS*PLEOS_ROWS-1)/(PLEOS_COLUMNS*PLEOS_ROWS));}

 /** Lays itself over everything as its own window, comes up by itself and tells the listener what was chosen (-1: nothing). */
 public static Dialog show(final Context context, View anchor, boolean light, String heading,
         final ArrayList<String> labels, final ArrayList<String> keys, final Listener listener) {
  final Dialog dialog=new Dialog(context);
  dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
  final int[] selection={-1};
  android.util.DisplayMetrics screen=new android.util.DisplayMetrics();
  ((WindowManager)context.getSystemService(Context.WINDOW_SERVICE)).getDefaultDisplay().getRealMetrics(screen);
  if(screen.widthPixels<=48 || screen.heightPixels<=0)throw new IllegalStateException("Display unavailable");
  if(anchor!=null&&anchor.getWindowToken()==null)throw new IllegalStateException("Panel detached");
  final Sheet sheet=new Sheet(context,screen.widthPixels,UiStyle.drawerPleos(context),light,UiStyle.drawerTint(context,light),labels,keys,null,new Moves(){
   public void picked(int index){selection[0]=index;dialog.dismiss();}
   public void at(boolean open){if(!open)dialog.dismiss();}
  });
  // LAYOUT_IN_SCREEN must be forced before setContentView creates the decor.
  // Setting flags directly on attributes afterwards leaves PhoneWindow's
  // floating-dialog decor using its prior inset policy on Android 4.4.
  // 2046: the stock split OSD layer, so both the panel and climate rail sit below it.
  // 2010: over the ccNC bottom bar, a TYPE_SYSTEM_ALERT window.
  Window window=dialog.getWindow();
  window.setType(anchor!=null?2046:2010);
  window.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
  window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
  dialog.setContentView(sheet);
  final android.content.BroadcastReceiver voice=closeOnVoice(context,dialog);
  dialog.setOnDismissListener(ignored->{
   if(voice!=null)try{context.getApplicationContext().unregisterReceiver(voice);}catch(RuntimeException alreadyGone){}
   listener.finished(selection[0]);
  });
  // A display-sized clear window: the sheet stands in display coordinates and touches beside it come here as well.
  WindowManager.LayoutParams lp=window.getAttributes();
  lp.width=screen.widthPixels;lp.height=screen.heightPixels;
  lp.gravity=Gravity.TOP|Gravity.LEFT;lp.x=0;lp.y=0;
  if(anchor!=null){
   // The split host owns a system window; an attached dialog is constrained to the split panel.
   lp.token=null;
   lp.setTitle("CustomSplitAppsModal");
  }
  window.setBackgroundDrawableResource(android.R.color.transparent);
  window.setAttributes(lp);
  dialog.show();
  sheet.rise();
  return dialog;
 }

 public static final String[] VOICE_START={"com.mobis.intent.action.VR_START","com.mobis.intent.action.VR_ACTIVITY_BEGIN","com.mobis.intent.action.VR_ACTIVITY_BEGIN_TO_NAVI"};
 /** Voice recognition dims the screen; the drawer would stay lit above it, so it closes instead. */
 static android.content.BroadcastReceiver closeOnVoice(Context context,final Dialog dialog){
  android.content.BroadcastReceiver r=new android.content.BroadcastReceiver(){
   @Override public void onReceive(Context c,android.content.Intent i){if(dialog.isShowing())dialog.dismiss();}
  };
  android.content.IntentFilter f=new android.content.IntentFilter();
  for(String a:VOICE_START)f.addAction(a);
  try{context.getApplicationContext().registerReceiver(r,f);return r;}catch(RuntimeException unavailable){return null;}
 }

 // ---- the sheet and the finger ----
 public interface Moves {
  void picked(int index);
  /** It stands there whole, or has gone below the edge. */
  void at(boolean open);
 }
 static final int FLICK_MS=250,FLICK=60;static final float QUICK=.5f;
 /**
  * Let go: does it go on up? By the place and the speed, as the quick control does: a short flick past 60, a finger that is
  * quick in the end goes where it was going, a slow one stays up from a third of the height on. speed: dots per ms, up is more.
  */
 public static boolean opens(long ms,float up,float speed,int height){
  if(ms<FLICK_MS)return up>FLICK;
  if(Math.abs(speed)>QUICK)return speed>0;
  return up>=height/3f;
 }
 /** The same for the way down, from the whole height. */
 public static boolean closes(long ms,float down,float speed,int height){return opens(ms,down,-speed,height);}

 /** The drawer at the lower edge and the clear rest of the screen around it. Whoever has it says where it stands, or it goes by itself. */
 public static final class Sheet extends FrameLayout {
  public final int height;
  private final View card;private final Drawer drawer;private final Moves moves;
  private float up;private android.animation.ValueAnimator way;
  private final int slop;
  /** icons: from icons(), read ahead beside the main thread; null reads them now. */
  public Sheet(Context context,int screenWidth,boolean pleos,boolean light,int tint,ArrayList<String> labels,ArrayList<String> keys,android.graphics.Bitmap[] icons,Moves moves){
   super(context);this.moves=moves;slop=ViewConfiguration.get(context).getScaledTouchSlop();
   int width=Math.min(screenWidth-48,900);
   drawer=new Drawer(context,new Palette(context,pleos,light,tint),labels,keys,icons!=null?icons:icons(context,keys,pleos),index->moves.picked(index));
   card=drawer.content;card.setTag(FULLSCREEN_CONTENT_TAG);card.setClickable(true);
   card.measure(MeasureSpec.makeMeasureSpec(width,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
   height=card.getMeasuredHeight();
   card.layout(0,0,width,height);   // paints the ground now, not at the first pull
   addView(card,new LayoutParams(width,height,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL));
   setFocusableInTouchMode(true);place(0);
  }
  private void place(float to){up=Math.max(0,Math.min(height,to));card.setTranslationY(height-up);}
  public float up(){return up;}
  private void stop(){if(way!=null){android.animation.ValueAnimator w=way;way=null;w.removeAllListeners();w.removeAllUpdateListeners();w.cancel();}}
  /** Its upper edge is this far above the screen's lower edge. */
  public void follow(float to){stop();place(to);}
  public void settle(final boolean open){settle(open,170);}
  private void settle(final boolean open,int most){
   stop();
   final float to=open?height:0;
   way=android.animation.ValueAnimator.ofFloat(up,to);way.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
   way.setDuration(Math.max(1,Math.round(most*Math.sqrt(Math.abs(to-up)/height))));
   way.addUpdateListener(a->place((Float)a.getAnimatedValue()));
   way.addListener(new android.animation.AnimatorListenerAdapter(){@Override public void onAnimationEnd(android.animation.Animator a){way=null;place(to);moves.at(open);}});
   way.start();
  }
  /** Comes up without a finger, from its first picture on. */
  public void rise(){
   place(0);requestFocus();
   getViewTreeObserver().addOnPreDrawListener(new ViewTreeObserver.OnPreDrawListener(){public boolean onPreDraw(){
    getViewTreeObserver().removeOnPreDrawListener(this);settle(true,240);return true;
   }});
   invalidate();
  }
  public void close(){settle(false,240);}
  /** As it is first seen: the first page, no app being moved. */
  public void fresh(){drawer.fresh();}

  @Override public boolean dispatchKeyEvent(KeyEvent e){
   if(e.getKeyCode()==KeyEvent.KEYCODE_BACK){if(e.getAction()==KeyEvent.ACTION_UP){if(drawer.editing)drawer.setEditing(false);else close();}return true;}
   return super.dispatchKeyEvent(e);
  }
  private float x0,y0,from;private long at;private boolean beside,pulls;private VelocityTracker speed;
  private boolean over(MotionEvent e){return e.getX()>=card.getLeft()&&e.getX()<card.getRight()&&e.getY()>=getHeight()-up;}
  private void begin(MotionEvent e){x0=e.getX();y0=e.getY();at=e.getEventTime();pulls=false;beside=!over(e);if(speed!=null)speed.recycle();speed=VelocityTracker.obtain();speed.addMovement(e);}
  /** The finger goes down, more than aside: from here on it holds the sheet. */
  private boolean pull(MotionEvent e){
   float dy=e.getY()-y0;
   if(pulls||drawer.editing||dy<slop||dy<=Math.abs(e.getX()-x0))return pulls;
   pulls=true;from=up+dy;return true;
  }
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
   if(e.getActionMasked()==MotionEvent.ACTION_DOWN){
    begin(e);
    if(way!=null){stop();pulls=true;from=up;return true;}   // caught on its way
    return beside;
   }
   if(speed!=null)speed.addMovement(e);
   return e.getActionMasked()==MotionEvent.ACTION_MOVE&&pull(e);
  }
  @Override public boolean onTouchEvent(MotionEvent e){
   if(speed!=null)speed.addMovement(e);
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_MOVE:if(pull(e))follow(from-(e.getY()-y0));break;
    case MotionEvent.ACTION_UP:
     if(pulls){
      speed.computeCurrentVelocity(1);float v=-speed.getYVelocity();
      settle(!closes(e.getEventTime()-at,height-up,v,height));
     }else if(beside&&Math.abs(e.getX()-x0)<slop*2&&Math.abs(e.getY()-y0)<slop*2){if(drawer.editing)drawer.setEditing(false);else close();}
     pulls=false;break;
    case MotionEvent.ACTION_CANCEL:if(pulls)settle(true);pulls=false;break;
   }
   return true;
  }
  @Override protected void onDetachedFromWindow(){stop();super.onDetachedFromWindow();}
 }

 /** The apps' pictures, cut to the style's corner. Slow: beside the main thread where the drawer is made ready ahead. */
 public static android.graphics.Bitmap[] icons(Context context,java.util.List<String> keys,boolean pleos){
  android.graphics.Bitmap[] out=new android.graphics.Bitmap[keys.size()];
  float round=pleos?UiStyle.PLEOS_SMALL:UiStyle.CCNC_SMALL;
  for(int i=0;i<out.length;i++){
   Drawable d=PleosIcon.forKey(keys.get(i));if(d==null)d=icon(context,keys.get(i));
   if(d==null)continue;
   try{
    android.graphics.Bitmap whole=android.graphics.Bitmap.createBitmap(ICON,ICON,android.graphics.Bitmap.Config.ARGB_8888),cut=android.graphics.Bitmap.createBitmap(ICON,ICON,android.graphics.Bitmap.Config.ARGB_8888);
    d.setBounds(0,0,ICON,ICON);d.draw(new Canvas(whole));
    Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);p.setShader(new android.graphics.BitmapShader(whole,android.graphics.Shader.TileMode.CLAMP,android.graphics.Shader.TileMode.CLAMP));
    new Canvas(cut).drawRoundRect(new RectF(0,0,ICON,ICON),round,round,p);
    out[i]=cut;
   }catch(RuntimeException broken){}
  }
  return out;
 }
 static final int ICON=76;

 // ---- the two styles ----
 static final class Palette {
  final int top,bottom,stroke,ink,muted,divider,dot,dotActive,pressed;
  final float radius,small;final Typeface font;
  Palette(Context context,boolean pleos,boolean light,int tint){
   radius=pleos?UiStyle.PLEOS_RADIUS:UiStyle.CCNC_RADIUS;small=pleos?UiStyle.PLEOS_SMALL:UiStyle.CCNC_SMALL;
   font=pleos?stockFont():themeFont();
   if(!pleos){
    // The slate of ccNC's own surfaces; a colour-only look brings its own ground and a readable ink.
    top=bottom=tint!=0?tint:light?0xff45545f:0xff202a32;
    ink=tint!=0?UiStyle.ink(tint):0xfff5f6f4;
    boolean dark=ink!=0xff121619;
    stroke=dark?0x26ffffff:0x26000000;muted=dark?0xffa9b4bb:0xff5b656b;divider=dark?0x6694a3aa:0x66566066;
    dot=dark?0x59ffffff:0x40000000;dotActive=ink;pressed=dark?0x33ffffff:0x26000000;
    return;
   }
   // Opaque, with a soft vertical gradient: card grey to almost black / white to the light card grey.
   top=light?UiStyle.PLEOS_LIGHT_BG:UiStyle.PLEOS_DARK_CARD;
   bottom=light?UiStyle.PLEOS_LIGHT_CARD:UiStyle.PLEOS_DARK_BG;
   stroke=light?UiStyle.PLEOS_LIGHT_LINE:UiStyle.PLEOS_DARK_LINE;
   ink=light?UiStyle.PLEOS_LIGHT_INK:UiStyle.PLEOS_DARK_INK;
   muted=light?UiStyle.PLEOS_LIGHT_MUTED:UiStyle.PLEOS_DARK_MUTED;
   divider=stroke;
   dot=light?UiStyle.PLEOS_LIGHT_TRACK:UiStyle.PLEOS_DARK_OFF;
   dotActive=ink;
   pressed=light?UiStyle.PLEOS_LIGHT_PRESSED:UiStyle.PLEOS_DARK_PRESSED;
  }
 }
 /** The theme's own typeface (Asta Sans) as elsewhere in the ccNC style; the car's own where the settings or a missing file say so. */
 static String fontFile="/data/ngcore/mods/new-gen-theme-for-5w/fonts/AstaSans-Regular.ttf",fontStock="/data/data/kr.blackr.customsplit/files/font-stock";
 private static Typeface ours;
 static synchronized Typeface themeFont(){
  try{
   java.io.File f=new java.io.File(fontFile);
   if(new java.io.File(fontStock).exists()||!f.isFile()||f.length()<=100000)return stockFont();
   if(ours==null)ours=Typeface.createFromFile(f.getPath());
   return ours;
  }catch(RuntimeException unreadable){return stockFont();}
 }

 static final String ORDER_KEY="neev_app_order", ORDER_PREFS="ccnc_app_drawer";

 /** Pure: original indices in saved order; apps missing from the saved order keep their place at the end. */
 static ArrayList<Integer> applyOrder(java.util.List<String> keys,String saved){
  ArrayList<Integer> order=new ArrayList<>();
  if(saved!=null)for(String key:saved.split("\n")){
   int index=keys.indexOf(key);
   if(index>=0&&!order.contains(index))order.add(index);
  }
  for(int i=0;i<keys.size();i++)if(!order.contains(i))order.add(i);
  return order;
 }
 /** Pure: move the item at position from to position to. */
 static void move(java.util.List<Integer> order,int from,int to){
  if(from<0||from>=order.size()||to<0||to>=order.size()||from==to)return;
  order.add(to,order.remove(from));
 }
 static String serialize(java.util.List<Integer> order,java.util.List<String> keys){
  StringBuilder out=new StringBuilder();
  for(int index:order){if(out.length()>0)out.append('\n');out.append(keys.get(index));}
  return out.toString();
 }
 // The split host runs as system and can share the order through Settings.System;
 // other processes keep it in their own preferences.
 static String loadOrder(Context context){
  try{String shared=android.provider.Settings.System.getString(context.getContentResolver(),ORDER_KEY);if(shared!=null)return shared;}catch(RuntimeException ignored){}
  return context.getSharedPreferences(ORDER_PREFS,0).getString(ORDER_KEY,null);
 }
 static void saveOrder(Context context,String value){
  try{android.provider.Settings.System.putString(context.getContentResolver(),ORDER_KEY,value);}catch(RuntimeException notAllowed){}
  context.getSharedPreferences(ORDER_PREFS,0).edit().putString(ORDER_KEY,value).apply();
 }

 /** The drawer itself: paged grid, long press to enter edit mode and drag apps to reorder. */
 static final class Drawer {
  static final int CELL_HEIGHT=150;
  final Context context;final Listener chosen;final Palette palette;final Typeface font;
  final ArrayList<String> labels,keys;final ArrayList<Integer> order;
  final android.graphics.Bitmap[] icons;
  final android.widget.FrameLayout content;final LinearLayout grid;final TextView done;final Pager pager;final Dots dots;
  final ArrayList<LinearLayout> pages=new ArrayList<>();
  boolean editing;int dragging=-1;
  final android.os.Handler ui=new android.os.Handler(android.os.Looper.getMainLooper());
  int edgeDirection;
  final Runnable edgeFlip=new Runnable(){public void run(){
   if(dragging<0||edgeDirection==0)return;
   int target=pager.current+edgeDirection;
   if(target<0||target>=pages.size())return;
   // Carry the app to the first or last slot of the next page.
   int position=order.indexOf(dragging);
   int to=edgeDirection>0?Math.min(order.size()-1,target*PLEOS_COLUMNS*PLEOS_ROWS):Math.min(order.size()-1,(target+1)*PLEOS_COLUMNS*PLEOS_ROWS-1);
   move(order,position,to);render();pager.go(target,edgeDirection>0);
   ui.postDelayed(this,900);
  }};

  Drawer(Context c,Palette p,ArrayList<String> l,ArrayList<String> k,android.graphics.Bitmap[] pictures,Listener picked){
   context=c;chosen=picked;palette=p;font=p.font;labels=l;keys=k;icons=pictures;
   order=applyOrder(keys,loadOrder(context));
   content=new android.widget.FrameLayout(context);
   grid=new LinearLayout(context);
   grid.setOrientation(LinearLayout.VERTICAL);
   grid.setPadding(36,22,36,22);
   content.addView(grid,new android.widget.FrameLayout.LayoutParams(-1,-2));
   content.setBackgroundDrawable(new Ground(palette));

   // No heading or divider: the drawer is only the grid. "완료" appears beside the page dots while editing.
   done=new TextView(context);
   done.setText("완료");done.setTextColor(palette.ink);done.setTypeface(font);
   done.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,20);done.setGravity(Gravity.CENTER);
   GradientDrawable doneBackground=new GradientDrawable();doneBackground.setColor(palette.pressed);doneBackground.setCornerRadius(palette.small);
   done.setBackground(doneBackground);done.setVisibility(View.GONE);
   done.setOnClickListener(v->setEditing(false));

   pager=new Pager(context);
   int pageCount=pages(labels.size());
   for(int i=0;i<pageCount;i++){
    LinearLayout page=new LinearLayout(context);page.setOrientation(LinearLayout.VERTICAL);
    pages.add(page);pager.addPage(page);
   }
   // Turn the page while an app is held near the left or right edge.
   pager.setOnDragListener((v,e)->{
    if(dragging<0)return false;
    if(e.getAction()==android.view.DragEvent.ACTION_DRAG_LOCATION)edge(e.getX());
    else if(e.getAction()==android.view.DragEvent.ACTION_DRAG_EXITED||e.getAction()==android.view.DragEvent.ACTION_DRAG_ENDED){
     edgeDirection=0;ui.removeCallbacks(edgeFlip);
     if(e.getAction()==android.view.DragEvent.ACTION_DRAG_ENDED)finishDrag();
    }
    return true;
   });
   grid.addView(pager,new LinearLayout.LayoutParams(-1,CELL_HEIGHT*PLEOS_ROWS));
   dots=new Dots(context,palette,pageCount);
   pager.listener=dots::select;
   grid.addView(dots,new LinearLayout.LayoutParams(-1,28));
   if(pageCount<2)dots.setVisibility(View.GONE);
   android.widget.FrameLayout.LayoutParams corner=new android.widget.FrameLayout.LayoutParams(96,40,Gravity.BOTTOM|Gravity.RIGHT);
   corner.setMargins(0,0,30,8);content.addView(done,corner);
   render();
  }

  /** Hold near the left or right edge of the grid to turn the page. */
  void edge(float xInPager){
   int direction=xInPager<48?-1:xInPager>pager.getWidth()-48?1:0;
   if(direction!=edgeDirection){edgeDirection=direction;ui.removeCallbacks(edgeFlip);if(direction!=0)ui.postDelayed(edgeFlip,650);}
  }
  void fresh(){if(editing)setEditing(false);pager.first();}
  void setEditing(boolean on){
   editing=on;
   done.setVisibility(on?View.VISIBLE:View.GONE);
   render();
  }
  void finishDrag(){
   if(dragging<0)return;
   dragging=-1;
   saveOrder(context,serialize(order,keys));
   render();
  }
  // Slot views are created once: views added during a drag would not receive drag events.
  final ArrayList<Slot> slots=new ArrayList<>();
  void build(){
   int perPage=PLEOS_COLUMNS*PLEOS_ROWS;
   for(int p=0;p<pages.size();p++){
    LinearLayout page=pages.get(p);
    for(int r=0;r<PLEOS_ROWS;r++){
     LinearLayout row=new LinearLayout(context);
     // Five equal shares; a row with fewer apps is centred (empty slots are GONE).
     row.setWeightSum(PLEOS_COLUMNS);row.setGravity(Gravity.CENTER_HORIZONTAL);
     for(int c=0;c<PLEOS_COLUMNS;c++){
      Slot slot=new Slot(p*perPage+r*PLEOS_COLUMNS+c);slots.add(slot);
      row.addView(slot,new LinearLayout.LayoutParams(0,-1,1));
     }
     page.addView(row,new LinearLayout.LayoutParams(-1,CELL_HEIGHT));
    }
   }
  }
  void render(){
   if(slots.isEmpty())build();
   for(Slot slot:slots)slot.bind();
  }
  final class Slot extends LinearLayout {
   final int position;final Picture image;final TextView text;
   Slot(int at){
    super(context);position=at;
    setOrientation(VERTICAL);setGravity(Gravity.CENTER_HORIZONTAL);setPadding(4,10,4,4);
    image=new Picture(context);addView(image,new LayoutParams(ICON,ICON));
    text=new TextView(context);
    text.setTextColor(palette.ink);
    text.setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX,19);
    text.setTypeface(font);
    text.setGravity(Gravity.CENTER_HORIZONTAL);
    text.setMaxLines(2);
    text.setLineSpacing(0,.92f);
    text.setEllipsize(android.text.TextUtils.TruncateAt.END);
    LayoutParams under=new LayoutParams(-1,-2);under.topMargin=8;
    addView(text,under);
    setOnClickListener(v->{int index=index();if(editing||index<0)return;chosen.finished(index);});
    setOnLongClickListener(v->{
     int index=index();if(index<0)return false;
     if(!editing)setEditing(true);
     dragging=index;bind();
     startDrag(android.content.ClipData.newPlainText("app",keys.get(index)),new Lifted(this),null,0);
     return true;
    });
    // Reorder live: the held app takes the slot it is dragged over.
    setOnDragListener((v,e)->{
     if(e.getAction()==android.view.DragEvent.ACTION_DRAG_STARTED)return true;
     if(dragging<0)return false;
     if(e.getAction()==android.view.DragEvent.ACTION_DRAG_LOCATION){
      int[] mine=new int[2],grid=new int[2];getLocationOnScreen(mine);pager.getLocationOnScreen(grid);
      edge(e.getX()+mine[0]-grid[0]);
     }else if(e.getAction()==android.view.DragEvent.ACTION_DRAG_ENTERED&&position<order.size()){
      int from=order.indexOf(dragging);if(from!=position){move(order,from,position);render();}
     }else if(e.getAction()==android.view.DragEvent.ACTION_DRAG_ENDED)finishDrag();
     return true;
    });
   }
   int index(){return position<order.size()?order.get(position):-1;}
   void bind(){
    int index=index();
    setVisibility(index<0?GONE:VISIBLE);
    if(index<0)return;
    image.image=icons[index];image.invalidate();
    text.setText(labels.get(index));
    GradientDrawable pressed=new GradientDrawable();pressed.setColor(palette.pressed);pressed.setCornerRadius(palette.small);
    android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
    states.addState(new int[]{android.R.attr.state_pressed},pressed);
    if(editing){GradientDrawable outline=new GradientDrawable();outline.setCornerRadius(palette.small);outline.setStroke(1,palette.divider);states.addState(new int[0],outline);}
    setBackground(states);
    setAlpha(index==dragging?.25f:1f);
   }
  }
 }

 /** The held app, slightly enlarged, follows the finger while dragging. */
 static final class Lifted extends View.DragShadowBuilder {
  static final float SCALE=1.15f;
  Lifted(View v){super(v);}
  @Override public void onProvideShadowMetrics(android.graphics.Point size,android.graphics.Point touch){
   View v=getView();int w=Math.round(v.getWidth()*SCALE),h=Math.round(v.getHeight()*SCALE);
   size.set(w,h);touch.set(w/2,h/2);
  }
  @Override public void onDrawShadow(android.graphics.Canvas canvas){
   canvas.scale(SCALE,SCALE);getView().draw(canvas);
  }
 }






 static final class PleosIcon extends Drawable {
  enum Glyph{GEAR,SPLIT,BLOCKS,CODE,CAR,SOUND,BARS,TERMINAL,THERMO}
  static final Object[][] APPS={
   {"dev.neev.ccnc.settings",Glyph.GEAR,0xff8a93a3,0xff586172},
   {"kr.blackr.customsplit",Glyph.SPLIT,0xff3697d1,0xff0f699f},
   {"com.nemesis.manager",Glyph.BLOCKS,0xff8c7bff,0xff5a45e6},
   {"hmgapi.app",Glyph.CODE,0xff5cc0ff,0xff1f7fe6},
   {"dev.neevc5g.taximeter",Glyph.CAR,0xffffd54d,0xfff2a900},
   {"kr.blackr.drivesound",Glyph.SOUND,0xffff7ab8,0xffe33a8c},
   {"kr.neev.soundstage",Glyph.BARS,0xffffa24d,0xfff0661f},
   {"kr.blackr.wirelessadb",Glyph.TERMINAL,0xff7f97c9,0xff435a94},
   {"com.paytondev.precondition",Glyph.THERMO,0xff7ccdf2,0xff2f93c9},
  };
  /** Package part of a drawer key ("pkg" or "pkg/Activity"); null when the app has no Pleos icon. */
  static PleosIcon forKey(String key){
   if(key==null)return null;
   int slash=key.indexOf('/');String pkg=slash<0?key:key.substring(0,slash);
   for(Object[] app:APPS)if(app[0].equals(pkg))return new PleosIcon((Glyph)app[1],(Integer)app[2],(Integer)app[3]);
   return null;
  }
  final Glyph glyph;final int top,bottom;
  final android.graphics.Paint fill=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG),pen=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
  PleosIcon(Glyph g,int top,int bottom){glyph=g;this.top=top;this.bottom=bottom;
   pen.setColor(0xffffffff);pen.setStyle(android.graphics.Paint.Style.STROKE);pen.setStrokeCap(android.graphics.Paint.Cap.ROUND);pen.setStrokeJoin(android.graphics.Paint.Join.ROUND);}
  @Override public void draw(Canvas c){
   android.graphics.Rect b=getBounds();float w=b.width(),h=b.height();
   fill.setShader(new android.graphics.LinearGradient(0,b.top,0,b.bottom,top,bottom,android.graphics.Shader.TileMode.CLAMP));
   fill.setStyle(android.graphics.Paint.Style.FILL);
   c.drawRect(b,fill);
   fill.setShader(null);fill.setColor(0xffffffff);
   int save=c.save();
   // Glyphs are drawn on a 24-unit grid centred in the tile at 60% of its size.
   float unit=Math.min(w,h)*.6f/24f;
   c.translate(b.left+(w-24*unit)/2,b.top+(h-24*unit)/2);c.scale(unit,unit);
   pen.setStrokeWidth(2.2f);
   drawGlyph(c);
   c.restoreToCount(save);
  }
  private void drawGlyph(Canvas c){
   RectF r=new RectF();Path p=new Path();
   switch(glyph){
    case GEAR:
     c.drawCircle(12,12,6.2f,pen);c.drawCircle(12,12,2.2f,fill);
     for(int i=0;i<8;i++){double a=Math.PI*i/4;c.drawLine(12+(float)Math.cos(a)*8,12+(float)Math.sin(a)*8,12+(float)Math.cos(a)*10.2f,12+(float)Math.sin(a)*10.2f,pen);}
     break;
    case SPLIT:
     r.set(3,5,11,19);c.drawRoundRect(r,2,2,pen);r.set(13,5,21,19);c.drawRoundRect(r,2,2,fill);break;
    case BLOCKS:
     r.set(3,3,11,11);c.drawRoundRect(r,2,2,fill);r.set(13,3,21,11);c.drawRoundRect(r,2,2,fill);
     r.set(3,13,11,21);c.drawRoundRect(r,2,2,fill);r.set(14,14,20,20);c.drawRoundRect(r,1.5f,1.5f,pen);break;
    case CODE:
     p.moveTo(8,6);p.lineTo(2.5f,12);p.lineTo(8,18);p.moveTo(16,6);p.lineTo(21.5f,12);p.lineTo(16,18);p.moveTo(13.5f,4.5f);p.lineTo(10.5f,19.5f);c.drawPath(p,pen);break;
    case CAR:
     p.moveTo(5,11);p.lineTo(7.5f,6);p.lineTo(16.5f,6);p.lineTo(19,11);c.drawPath(p,pen);
     r.set(3,10,21,17);c.drawRoundRect(r,2.5f,2.5f,fill);
     r.set(5,16,9,20);c.drawRoundRect(r,1.2f,1.2f,fill);r.set(15,16,19,20);c.drawRoundRect(r,1.2f,1.2f,fill);
     fill.setColor(bottom);c.drawCircle(7,13.5f,1.4f,fill);c.drawCircle(17,13.5f,1.4f,fill);fill.setColor(0xffffffff);break;
    case SOUND:
     p.moveTo(3,9.5f);p.lineTo(7,9.5f);p.lineTo(12,5);p.lineTo(12,19);p.lineTo(7,14.5f);p.lineTo(3,14.5f);p.close();c.drawPath(p,fill);
     r.set(10,8,18,16);c.drawArc(r,-50,100,false,pen);r.set(9,4,23,20);c.drawArc(r,-50,100,false,pen);break;
    case BARS:
     float[][] bars={{4,10,18},{9.3f,5,18},{14.6f,8,18},{19.9f,13,18}};
     pen.setStrokeWidth(3);for(float[] bar:bars)c.drawLine(bar[0],bar[1],bar[0],bar[2],pen);
     pen.setStrokeWidth(2.2f);c.drawLine(2,21,22,21,pen);break;
    case TERMINAL:
     r.set(2.5f,4.5f,21.5f,19.5f);c.drawRoundRect(r,2.5f,2.5f,pen);
     p.moveTo(7,9.5f);p.lineTo(10,12);p.lineTo(7,14.5f);c.drawPath(p,pen);c.drawLine(12.5f,15,17,15,pen);break;
    case THERMO:
     r.set(9.5f,2.5f,14.5f,15.5f);c.drawRoundRect(r,2.5f,2.5f,pen);c.drawCircle(12,17.5f,4,fill);c.drawLine(12,8,12,16,pen);
     c.drawLine(17.5f,5,20,5,pen);c.drawLine(17.5f,8.5f,20,8.5f,pen);break;
   }
  }
  @Override public void setAlpha(int alpha){fill.setAlpha(alpha);pen.setAlpha(alpha);}
  @Override public void setColorFilter(android.graphics.ColorFilter filter){fill.setColorFilter(filter);pen.setColorFilter(filter);}
  @Override public int getOpacity(){return android.graphics.PixelFormat.OPAQUE;}
 }

 /**
  * The sheet's ground: rounded above only, flush with the lower edge. Painted once into a picture when the drawer is measured;
  * while the sheet moves nothing is painted anew, the finished list of pictures and lines is only shifted.
  */
 static final class Ground extends Drawable {
  private final Palette palette;private android.graphics.Bitmap picture;
  Ground(Palette p){palette=p;}
  @Override protected void onBoundsChange(android.graphics.Rect b){
   if(b.isEmpty()||picture!=null&&picture.getWidth()==b.width()&&picture.getHeight()==b.height())return;
   int w=b.width(),h=b.height();float r=palette.radius;
   picture=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
   Canvas c=new Canvas(picture);Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.DITHER_FLAG);
   p.setShader(new android.graphics.LinearGradient(0,0,0,h,palette.top,palette.bottom,android.graphics.Shader.TileMode.CLAMP));
   c.drawRoundRect(new RectF(0,0,w,h+r),r,r,p);
   p.setShader(null);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1);p.setColor(palette.stroke);
   c.drawRoundRect(new RectF(.5f,.5f,w-.5f,h+r),r,r,p);
  }
  @Override public void draw(Canvas c){if(picture!=null)c.drawBitmap(picture,getBounds().left,getBounds().top,null);}
  @Override public void setAlpha(int alpha){}
  @Override public void setColorFilter(android.graphics.ColorFilter filter){}
  @Override public int getOpacity(){return android.graphics.PixelFormat.TRANSLUCENT;}
 }

 static final class Picture extends View {
  android.graphics.Bitmap image;private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG);
  Picture(Context c){super(c);}
  @Override protected void onDraw(Canvas c){if(image!=null)c.drawBitmap(image,0,0,paint);}
 }

 /** Page dots: the current page is a short bar. */
 static final class Dots extends View {
  final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);final Palette palette;final int count;int current;
  Dots(Context c,Palette p,int n){super(c);palette=p;count=n;}
  void select(int page){current=page;invalidate();}
  @Override protected void onDraw(Canvas c){
   if(count<2)return;
   float y=getHeight()/2f,dot=6,bar=22,gap=8;
   float total=bar+(count-1)*(dot+gap),x=(getWidth()-total)/2f;
   for(int i=0;i<count;i++){
    float w=i==current?bar:dot;
    paint.setColor(i==current?palette.dotActive:palette.dot);
    c.drawRoundRect(new RectF(x,y-dot/2,x+w,y+dot/2),dot/2,dot/2,paint);
    x+=w+gap;
   }
  }
 }

 /** Horizontal pager without support libraries: swipe or fling to change pages. */
 static final class Pager extends FrameLayout {
  interface PageListener{void selected(int page);}
  final ArrayList<View> pages=new ArrayList<>();
  PageListener listener;
  int current;float downX,downY;boolean dragging;final int slop;
  Pager(Context c){super(c);slop=ViewConfiguration.get(c).getScaledTouchSlop();}
  void addPage(View page){page.setVisibility(pages.isEmpty()?VISIBLE:INVISIBLE);pages.add(page);addView(page,new LayoutParams(-1,-1));}
  @Override public boolean onInterceptTouchEvent(MotionEvent e){
   switch(e.getActionMasked()){
    case MotionEvent.ACTION_DOWN:downX=e.getX();downY=e.getY();dragging=false;break;
    case MotionEvent.ACTION_MOVE:
     float dx=e.getX()-downX,dy=e.getY()-downY;
     if(pages.size()>1&&Math.abs(dx)>slop&&Math.abs(dx)>Math.abs(dy)){dragging=true;getParent().requestDisallowInterceptTouchEvent(true);return true;}
     break;
   }
   return false;
  }
  // Pages move inside the pager only; the drawer's frame and glass background stay still.
  @Override public boolean onTouchEvent(MotionEvent e){
   if(!dragging&&e.getActionMasked()!=MotionEvent.ACTION_DOWN)return dragging;
   float dx=e.getX()-downX,w=getWidth();
   if(e.getActionMasked()==MotionEvent.ACTION_MOVE&&dragging){
    if((current==0&&dx>0)||(current==pages.size()-1&&dx<0))dx/=3;  // resist past the first and last page
    for(int i=0;i<pages.size();i++){
     View page=pages.get(i);int offset=i-current;
     if(Math.abs(offset)<=1){page.setVisibility(VISIBLE);page.setTranslationX(offset*w+dx);}
    }
   }
   if(e.getActionMasked()==MotionEvent.ACTION_UP||e.getActionMasked()==MotionEvent.ACTION_CANCEL){
    dragging=false;
    int target=Math.abs(dx)>w/8f?current+(dx<0?1:-1):current;
    if(target<0||target>=pages.size())target=current;
    settle(target);
   }
   return true;
  }
  /** Slide every page to its place for the given page, from wherever the finger left them. */
  void settle(int page){
   float w=getWidth();
   for(int i=0;i<pages.size();i++){
    final View v=pages.get(i);int offset=i-page;
    if(Math.abs(offset)>1&&v.getVisibility()!=VISIBLE)continue;
    v.setVisibility(VISIBLE);
    final boolean keep=offset==0;
    v.animate().translationX(offset*w).setDuration(200).withEndAction(()->{if(!keep){v.setVisibility(INVISIBLE);v.setTranslationX(0);}}).start();
   }
   boolean changed=page!=current;current=page;
   if(changed&&listener!=null)listener.selected(page);
  }
  void first(){
   if(current==0)return;
   for(int i=0;i<pages.size();i++){View v=pages.get(i);v.animate().cancel();v.setTranslationX(0);v.setVisibility(i==0?VISIBLE:INVISIBLE);}
   current=0;if(listener!=null)listener.selected(0);
  }
  void go(int page,final boolean forward){
   if(page<0||page>=pages.size()||page==current)return;
   float w=getWidth();
   View to=pages.get(page);to.setTranslationX(forward?w:-w);to.setVisibility(VISIBLE);
   settle(page);
  }
 }
 private AppSlotSheet(){}
}
