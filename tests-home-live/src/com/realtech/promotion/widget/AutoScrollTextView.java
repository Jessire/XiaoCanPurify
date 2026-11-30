package com.realtech.promotion.widget;

import android.view.View;
import android.widget.TextView;
import com.realtech.data.placement.content.PlacementSearchWord;
import io.github.jessire.xiaocanpurify.HomeLiveTest;
import java.util.List;

public final class AutoScrollTextView extends View {
    public final TextView currentTextView = new TextView(), nextTextView = new TextView();
    public boolean isAnimating;
    public int binds;
    public void setTextList(List<PlacementSearchWord> words) {
        HomeLiveTest.invoke(this, "setTextList", List.class, words, a -> {
            binds++;
            List<?> list = (List<?>) a;
            if (!list.isEmpty()) currentTextView.setText(((PlacementSearchWord) list.get(0)).word());
        });
    }
}
