package android.graphics.drawable;

public class ColorDrawable extends Drawable {
    public final int color;
    public ColorDrawable(int value) { color = value; }
    public int getColor() { return color; }
}
