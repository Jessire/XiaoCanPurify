package android.view;

import android.content.res.Resources;
import android.graphics.drawable.Drawable;
import java.util.ArrayList;
import java.util.List;
import io.github.jessire.xiaocanpurify.HomeLiveTest;

public class View {
    public static final int NO_ID = -1, VISIBLE = 0, INVISIBLE = 4, GONE = 8, SYSTEM_UI_FLAG_LIGHT_STATUS_BAR = 8192;
    private final List<OnAttachStateChangeListener> listeners = new ArrayList<>();
    private final ViewTreeObserver tree = new ViewTreeObserver();
    private int visibility, minimum, left, top, right, bottom;
    private boolean attached = true;
    private Drawable background;
    private ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(-1, -2);
    public interface OnAttachStateChangeListener {
        void onViewAttachedToWindow(View view);
        void onViewDetachedFromWindow(View view);
    }
    public void addOnAttachStateChangeListener(OnAttachStateChangeListener listener) { listeners.add(listener); }
    public void attach(boolean next) {
        attached = next;
        for (OnAttachStateChangeListener listener : listeners) {
            if (next) listener.onViewAttachedToWindow(this); else listener.onViewDetachedFromWindow(this);
        }
    }
    public boolean isAttachedToWindow() { return attached; }
    public ViewTreeObserver getViewTreeObserver() { return tree; }
    public int getVisibility() { return visibility; }
    public void setVisibility(int value) { HomeLiveTest.invoke(this, "setVisibility", int.class, value, a -> visibility = (int) a); }
    public ViewGroup.LayoutParams getLayoutParams() { return params; }
    public void setLayoutParams(ViewGroup.LayoutParams value) { params = value; }
    public int getMinimumHeight() { return minimum; }
    public void setMinimumHeight(int value) { minimum = value; }
    public void setPadding(int l, int t, int r, int b) { left=l; top=t; right=r; bottom=b; }
    public void setPaddingRelative(int s, int t, int e, int b) { setPadding(s,t,e,b); }
    public int getPaddingLeft() { return left; }
    public int getPaddingTop() { return top; }
    public int getPaddingRight() { return right; }
    public int getPaddingBottom() { return bottom; }
    public int getPaddingStart() { return left; }
    public int getPaddingEnd() { return right; }
    public boolean isPaddingRelative() { return false; }
    public void requestLayout() {}
    public Drawable getBackground() { return background; }
    public void setBackground(Drawable value) { background = value; }
    public void setBackgroundColor(int color) { background = new android.graphics.drawable.ColorDrawable(color); }
    public void setBackgroundTintList(android.content.res.ColorStateList tint) {}
    public int getSystemUiVisibility() { return 0; }
    public void setSystemUiVisibility(int flags) {}
    public int getId() { return NO_ID; }
    public Resources getResources() { return null; }
    public Object getParent() { return null; }
    public boolean canScrollVertically(int d) { return false; }
    public int getHeight() { return 0; }
    public void getLocationInWindow(int[] location) {}
}
