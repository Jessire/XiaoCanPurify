package android.widget;

public class TextView extends android.view.View {
    private CharSequence text = "";
    public CharSequence getText() { return text; }
    public void setText(CharSequence value) { text = value; }
    public void setTextColor(int color) {}
}
