/* SPDX-License-Identifier: AGPL-3.0-only | Copyright (c) 2026 neev-c5g | https://github.com/neev-c5g/new-gen-theme-for-5w (NOTICE.md) */ package kr.blackr.split.hook;

import android.graphics.Color;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import kr.blackr.split.core.NaviLook;
import kr.blackr.split.core.RightMove;

/** Reversible opaque cover in the existing stock panel window. */
public final class StockPanelCover {
    public interface Listener { void close(); }
    private ViewGroup parent;
    private Cover cover;
    void reserveRight(int pixels){reserveRight(pixels,0);}
    /** start: when the card begins to make room (RightMove); 0: it stands there at once. */
    void reserveRight(int pixels,long start){
        if(cover==null || parent==null)return;
        reserved=pixels;
        // Over the ccNC map our cover takes the whole panel, see-through beside the card, also under the climate bar.
        ViewGroup.LayoutParams params=cover.getLayoutParams();
        int width=pixels==0||map?ViewGroup.LayoutParams.MATCH_PARENT:Math.max(1,parent.getWidth()-pixels);
        if(params.width!=width){params.width=width;cover.setLayoutParams(params);}
        cover.stand(map?NaviLook.card(pixels>0):null,start);
    }
    private boolean rounded = true;
    public void setRounded(boolean value) {
        rounded = value;
        if (cover != null) cover.setRounded(value);
    }
    /** Over the ccNC map: the card has the one place and size of all cards there (NaviLook.card). Everywhere else its margins count. */
    private boolean map;
    private int reserved;
    void setMap(boolean value) {
        if (map == value) return;
        map = value;
        reserveRight(reserved);
    }
    /** How far the card still stands right (or left, below 0) of its place while it moves. */
    int off(long now) {return cover==null?0:cover.off(now);}
    /** Where our card takes touches, on the screen; null: there is none over the ccNC map, the stock window is as it always was. */
    int[] touch() {return map && attached() && cover.getVisibility()==View.VISIBLE?cover.box():null;}
    private View windowRoot;
    private final android.graphics.drawable.Drawable seam = new android.graphics.drawable.Drawable() {
        private final android.graphics.Paint clear = new android.graphics.Paint();
        private final int[] windowPosition = new int[2], panelPosition = new int[2];
        { clear.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR)); }
        @Override public void draw(android.graphics.Canvas canvas) {
            if (parent == null || cover == null || cover.getVisibility() != View.VISIBLE) return;
            windowRoot.getLocationOnScreen(windowPosition);
            parent.getLocationOnScreen(panelPosition);
            int width = panelPosition[0] - windowPosition[0];
            if (width != 4 || windowRoot.getWidth() - parent.getWidth() != width) return;
            int top = Math.max(0, panelPosition[1] - windowPosition[1]);
            canvas.drawRect(0, top, width, Math.min(windowRoot.getHeight(), top + parent.getHeight()), clear);
        }
        public void setAlpha(int alpha) {}
        public void setColorFilter(android.graphics.ColorFilter filter) {}
        public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    };
    private void showSeamMask() {
        if (windowRoot != null) {
            seam.setBounds(0, 0, windowRoot.getWidth(), windowRoot.getHeight());
            windowRoot.getOverlay().add(seam);
        }
    }
    private void hideSeamMask() {
        if (windowRoot != null) windowRoot.getOverlay().remove(seam);
    }
    private android.widget.Button restoreButton;

    /** Must be called on the window's UI thread; content must not already have a parent. */
    public boolean attach(ViewGroup root, View content, Listener listener) {
        if (parent != null || root == null || content == null || listener == null
                || content.getParent() != null || root.getWidth() <= 0 || root.getHeight() <= 0) return false;
        for (int i = 0; i < root.getChildCount(); i++) {
            if (root.getChildAt(i) instanceof Cover) return false;
        }
        Cover next = new Cover(root, listener);
        next.setRounded(rounded);next.stand(map?NaviLook.card(false):null,0);
        try {
            reserved=0;next.addView(content, new FrameLayout.LayoutParams(-1, -1));
            root.addView(next, new ViewGroup.LayoutParams(-1, -1));
            parent = root;
            cover = next;
            windowRoot = root.getRootView();
            showSeamMask();
            return true;
        } catch (RuntimeException e) {
            hideSeamMask(); windowRoot = null; parent = null; cover = null;
            if (next.getParent() == root) root.removeView(next);
            if (content.getParent() == next) next.removeView(content);
            return false;
        }
    }

    static android.widget.Button switchButton(android.content.Context context, boolean light, String label){
        android.widget.Button button=new android.widget.Button(context){
            final android.graphics.Paint ink=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            final android.graphics.Path arrows=new android.graphics.Path();
            @Override protected void onDraw(android.graphics.Canvas canvas){
                float scale=Math.min(getWidth()/60f,getHeight()/56f)*31f/28f;
                int save=canvas.save();
                canvas.translate(getWidth()/2f-14*scale,getHeight()/2f-14*scale);
                canvas.scale(scale,scale);
                ink.setColor(getCurrentTextColor());ink.setStyle(android.graphics.Paint.Style.STROKE);
                ink.setStrokeWidth(2.1f);ink.setStrokeCap(android.graphics.Paint.Cap.ROUND);
                ink.setStrokeJoin(android.graphics.Paint.Join.ROUND);
                arrows.reset();arrows.moveTo(4,9);arrows.lineTo(23,9);
                arrows.moveTo(18,4);arrows.lineTo(23,9);arrows.lineTo(18,14);
                arrows.moveTo(24,19);arrows.lineTo(5,19);
                arrows.moveTo(10,14);arrows.lineTo(5,19);arrows.lineTo(10,24);
                canvas.drawPath(arrows,ink);canvas.restoreToCount(save);
            }
        };
        button.setContentDescription(label);
        button.setTextColor(UiColors.buttonText(light));
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();
        for(boolean pressed:new boolean[]{true,false}){
            android.graphics.drawable.GradientDrawable bg=new android.graphics.drawable.GradientDrawable();
            bg.setCornerRadius(UiColors.widgetPleos()?14:10);bg.setStroke(1,UiColors.buttonEdge(light));
            bg.setColor(UiColors.button(light,pressed));
            states.addState(pressed?new int[]{android.R.attr.state_pressed}:new int[]{},bg);
        }
        button.setBackground(states);
        return button;
    }

    /** Exposes stock children while keeping a small explicit return control. */
    public boolean showStock() {
        if(!attached()||restoreButton!=null)return false;
        final ViewGroup root=parent; final Cover owned=cover;
        boolean light=UiColors.light(root.getResources());
        android.widget.Button button=switchButton(root.getContext(),light,"커스텀 화면으로 전환");
        FrameLayout.LayoutParams params=new FrameLayout.LayoutParams(60,56,android.view.Gravity.TOP|android.view.Gravity.RIGHT);
        params.setMargins(0,26,28,0);
        try {
            root.addView(button,params);restoreButton=button;owned.setVisibility(View.GONE);hideSeamMask();
            button.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showCustom();}});
            return true;
        } catch(RuntimeException e){ if(button.getParent()==root)root.removeView(button);restoreButton=null;owned.setVisibility(View.VISIBLE);return false; }
    }
    public void showCustom(){
        android.widget.Button button=restoreButton;restoreButton=null;
        if(button!=null && button.getParent() instanceof ViewGroup)((ViewGroup)button.getParent()).removeView(button);
        if(cover!=null && cover.getVisibility()!=View.VISIBLE){cover.setVisibility(View.VISIBLE);showSeamMask();}
    }
    public void setWarmerDimmed(boolean dimmed) {
        if (cover != null && cover.warmerDimmed != dimmed) {
            cover.warmerDimmed = dimmed;
            cover.invalidate();
        }
    }
    public boolean showingStock(){return restoreButton!=null;}
    public boolean attached() {
        return parent != null && cover != null && cover.getParent() == parent;
    }

    /** The card on the screen, {left,top,right,bottom}; null while it is not to be seen. */
    int[] box() {
        return attached() && cover.getVisibility()==View.VISIBLE ? cover.box() : null;
    }

    /** Removes only our views, preserving all stock children and their state. */
    public void release() {
        showCustom();
        hideSeamMask(); windowRoot = null;
        ViewGroup old = parent;
        Cover view = cover;
        parent = null;
        cover = null;
        if (view != null) {
            view.cancelGesture();
            if (old != null && view.getParent() == old) { old.requestDisallowInterceptTouchEvent(false); old.removeView(view); }
            view.removeAllViews();
        }
    }

    static final int INSET_X=24, INSET_Y=22, SQUARE_X=12, SQUARE_Y=10;
    private static final class Cover extends FrameLayout {
        private final Listener listener;
        private float startX, startY;
        private int pointer = -1;
        private boolean closing;
        private boolean warmerDimmed;
        Cover(ViewGroup root, Listener listener) {
            super(root.getContext());
            this.listener = listener;
            setBackgroundColor(Color.TRANSPARENT);
            clearEdge.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
            setClickable(true);
        }
        private final android.graphics.Path outline = new android.graphics.Path();




        static final int INSET_X=StockPanelCover.INSET_X, INSET_Y=StockPanelCover.INSET_Y, SQUARE_X=StockPanelCover.SQUARE_X, SQUARE_Y=StockPanelCover.SQUARE_Y;
        private boolean rounded;
        /** On the screen, where the panel's content begins at 1280; null: the margins count. */
        private int[] place;
        private int from;private long start;
        void stand(int[] next,long at) {
            if (java.util.Arrays.equals(next,place)) return;
            long now=android.os.SystemClock.uptimeMillis();
            from = at==0 || next==null || place==null ? 0 : off(now)+place[0]-next[0];
            start = from==0 ? 0 : at;
            place = next;
            place();
        }
        int off(long now) {return RightMove.off(from,start,now);}
        /** {left, top, right, bottom} of the card in this view of that size. */
        private int[] edges(int w,int h) {
            if (place!=null && w>=place[2]-1280 && h>=place[3]) return new int[]{place[0]-1280,place[1],place[2]-1280,place[3]};
            int x = rounded ? INSET_X : SQUARE_X, y = rounded ? INSET_Y : SQUARE_Y;
            return new int[]{x,y,w-x,h-y};
        }
        private void place() {
            int w=getWidth(),h=getHeight();
            int[] e=edges(w,h);
            setPadding(e[0],e[1],w-e[2],h-e[3]);
            updateOutline(w,h);
            invalidate();
        }
        /** The card's place does not go by the window's size: the margins around it do, and have to be known before the children are measured. */
        @Override protected void onMeasure(int widthSpec,int heightSpec) {
            int w=MeasureSpec.getSize(widthSpec),h=MeasureSpec.getSize(heightSpec);
            if (w>0 && h>0) {
                int[] e=edges(w,h);
                if (getPaddingLeft()!=e[0] || getPaddingTop()!=e[1] || getPaddingRight()!=w-e[2] || getPaddingBottom()!=h-e[3]) setPadding(e[0],e[1],w-e[2],h-e[3]);
            }
            super.onMeasure(widthSpec,heightSpec);
        }
        private final android.graphics.Path outside=new android.graphics.Path();
        private final android.graphics.Paint clearEdge=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
        void setRounded(boolean value) {
            if (rounded == value) return;
            rounded = value;
            place();
        }
        @Override protected void onSizeChanged(int w, int h, int oldWidth, int oldHeight) {
            super.onSizeChanged(w,h,oldWidth,oldHeight);
            updateOutline(w,h);
        }
        private void updateOutline(int w,int h) {
            outline.reset();
            int[] e=edges(w,h);
            if (e[2]-e[0]>0 && e[3]-e[1]>0) {
                int corner=UiColors.widgetCorner(place!=null);
                if (rounded) outline.addRoundRect(new android.graphics.RectF(e[0],e[1],e[2],e[3]), corner, corner, android.graphics.Path.Direction.CW);
                else outline.addRect(e[0],e[1],e[2],e[3],android.graphics.Path.Direction.CW);
            } else {
                outline.addRect(0,0,w,h,android.graphics.Path.Direction.CW);
            }
            outside.reset();
            outside.setFillType(android.graphics.Path.FillType.EVEN_ODD);
            // Wider than the view: while the card moves, all of this is drawn as far aside as the card stands from its place.
            outside.addRect(-2*NaviLook.STRIP,0,w+2*NaviLook.STRIP,h,android.graphics.Path.Direction.CW);
            outside.addPath(outline);
        }
        /** The panel's content begins at 1280 of the screen. While the card moves: where it will stand. */
        int[] box() {
            int w = getWidth(), h = getHeight();
            int[] e=edges(w,h);
            return e[2]-e[0]>200 && e[3]-e[1]>200 ? new int[]{1280+e[0],e[1],1280+e[2],e[3]} : null;
        }
        @Override public void draw(android.graphics.Canvas canvas) {
            int save=canvas.save();
            if (from!=0) {
                long now=android.os.SystemClock.uptimeMillis();
                canvas.translate(off(now),0);
                if (RightMove.over(start,now)) {from=0;start=0;} else postInvalidateOnAnimation();
            }
            canvas.drawPath(outside,clearEdge);
            canvas.clipPath(outline);
            super.draw(canvas);
            if (warmerDimmed) canvas.drawColor(0x99000000);
            canvas.restoreToCount(save);
        }
        void cancelGesture() { pointer = -1; closing = false; }
        @Override public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            ViewParent parent = getParent();
            // The stock sliding container may otherwise take MOVE before this overlay sees it.
            if (action == MotionEvent.ACTION_DOWN && parent != null) parent.requestDisallowInterceptTouchEvent(true);
            boolean handled = super.dispatchTouchEvent(event);
            if ((action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) && parent != null)
                parent.requestDisallowInterceptTouchEvent(false);
            return handled;
        }
        static final boolean SWIPE_CLOSES = false;
        @Override public boolean onInterceptTouchEvent(MotionEvent event) {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    pointer = event.getPointerId(0); startX = event.getX(); startY = event.getY(); closing = false;
                    return false;
                case MotionEvent.ACTION_POINTER_DOWN:
                case MotionEvent.ACTION_CANCEL:
                    cancelGesture(); return false;
                case MotionEvent.ACTION_MOVE:
                    int index = event.findPointerIndex(pointer);
                    if (index < 0) return false;
                    float dx = event.getX(index) - startX, dy = event.getY(index) - startY;

                    if (SWIPE_CLOSES && dx >= 48 && dx > Math.abs(dy) * 1.5f) { closing = true; return true; }
                    return false;
                case MotionEvent.ACTION_UP:
                    cancelGesture(); return false;
                default: return false;
            }
        }
        @Override public boolean onTouchEvent(MotionEvent event) {
            if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                pointer = event.getPointerId(0); startX = event.getX(); startY = event.getY(); closing = false;
                return true;
            }
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE && !closing) {
                int index = event.findPointerIndex(pointer);
                if (index >= 0) {
                    float dx = event.getX(index) - startX, dy = event.getY(index) - startY;
                    closing = SWIPE_CLOSES && dx >= 48 && dx > Math.abs(dy) * 1.5f;
                }
            } else if (event.getActionMasked() == MotionEvent.ACTION_UP) {
                boolean close = closing;
                cancelGesture();
                if (close) listener.close();
            } else if (event.getActionMasked() == MotionEvent.ACTION_POINTER_DOWN
                    || event.getActionMasked() == MotionEvent.ACTION_CANCEL) cancelGesture();
            return true;
        }
        @Override protected void onDetachedFromWindow() {
            ViewParent parent = getParent();
            if (parent != null) parent.requestDisallowInterceptTouchEvent(false);
            cancelGesture(); super.onDetachedFromWindow();
        }
    }
}
