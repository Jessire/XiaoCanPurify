package android.view;

import java.util.ArrayList;
import java.util.List;

public final class ViewTreeObserver {
    public interface OnGlobalLayoutListener { void onGlobalLayout(); }
    public final List<OnGlobalLayoutListener> listeners = new ArrayList<>();
    public boolean isAlive() { return true; }
    public void addOnGlobalLayoutListener(OnGlobalLayoutListener listener) { listeners.add(listener); }
    public void removeOnGlobalLayoutListener(OnGlobalLayoutListener listener) { listeners.remove(listener); }
}
