package android.view;

public class ViewGroup extends View {
    public static class LayoutParams {
        public int width, height;
        public LayoutParams(int w, int h) { width=w; height=h; }
    }
    public static class MarginLayoutParams extends LayoutParams {
        public MarginLayoutParams(int w, int h) { super(w, h); }
    }
    private boolean clip;
    public int getChildCount() { return 0; }
    public View getChildAt(int i) { throw new AssertionError(i); }
    public boolean getClipToPadding() { return clip; }
    public void setClipToPadding(boolean value) { clip = value; }
}
