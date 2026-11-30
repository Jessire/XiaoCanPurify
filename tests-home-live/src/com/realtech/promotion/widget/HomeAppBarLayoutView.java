package com.realtech.promotion.widget;

import android.graphics.drawable.ColorDrawable;
import android.view.View;
import io.github.jessire.xiaocanpurify.HomeLiveTest;
import java.util.List;

public final class HomeAppBarLayoutView extends View {
    public static final class SearchBinding {
        public final View bannerSearchRight = new View(), ivSearchRight = new View(), tvSearch = new View();
    }
    private final SearchBinding binding = new SearchBinding();
    public int updates, renders, titles;
    public HomeAppBarLayoutView() {
        binding.bannerSearchRight.setVisibility(GONE);
        binding.ivSearchRight.setVisibility(GONE);
    }
    public SearchBinding getSearchBinding() { return binding; }
    public void updateSearchRightImgList(List<?> placements) {
        HomeLiveTest.invoke(this, "updateSearchRightImgList", List.class, placements, a -> {
            updates++;
            if (!((List<?>) a).isEmpty()) renderSearchRightBanner();
            else binding.bannerSearchRight.setVisibility(GONE);
        });
    }
    public void renderSearchRightBanner() {
        HomeLiveTest.invokeNoArgs(this, "renderSearchRightBanner", () -> {
            renders++;
            binding.bannerSearchRight.setVisibility(VISIBLE);
        });
    }
    public void updateTitleView() {
        HomeLiveTest.invokeNoArgs(this, "updateTitleView", () -> {
            titles++;
            binding.tvSearch.setBackground(new ColorDrawable(titles));
        });
    }
}
