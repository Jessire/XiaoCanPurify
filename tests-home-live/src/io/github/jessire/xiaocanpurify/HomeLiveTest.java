package io.github.jessire.xiaocanpurify;

import static io.github.jessire.xiaocanpurify.LayoutSettings.Item.*;

import android.graphics.drawable.ColorDrawable;
import android.view.View;
import android.view.ViewGroup;
import com.realtech.data.placement.content.PlacementSearchWord;
import com.realtech.promotion.widget.AutoScrollTextView;
import com.realtech.promotion.widget.HomeAppBarLayoutView;
import io.github.libxposed.api.XposedInterface;
import java.lang.reflect.Executable;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.function.Consumer;

public final class HomeLiveTest {
    private static final Map<Executable, XposedInterface.Hooker> HOOKS = new HashMap<>();

    public static void main(String[] args) {
        XposedInterface xposed = (XposedInterface) Proxy.newProxyInstance(HomeLiveTest.class.getClassLoader(),
                new Class<?>[]{XposedInterface.class}, (p, m, a) -> {
                    if (!m.getName().equals("hook")) throw new AssertionError(m);
                    return (XposedInterface.HookBuilder) Proxy.newProxyInstance(HomeLiveTest.class.getClassLoader(),
                            new Class<?>[]{XposedInterface.HookBuilder.class}, (q, n, v) -> {
                                if (!n.getName().equals("intercept")) throw new AssertionError(n);
                                HOOKS.put((Executable) a[0], (XposedInterface.Hooker) v[0]);
                                return null;
                            });
                });
        HomePagePurifier.install(xposed, HomeLiveTest.class.getClassLoader());
        visibility();
        headerGeometry();
        searchHint();
        searchBanner();
        brandCoupons();
        discountStores();
        attachment();
        System.out.println("HomeLiveTest OK");
    }

    private static void visibility() {
        for (var item : List.of(HOME_MENUS, HOME_ORDER, HOME_BOTTOM, HOME_FAB)) {
            View target = new View(), unrelated = new View();
            HomeLiveViews.track(target, item);
            LayoutSettings.toggle(item, true);
            check(target.getVisibility() == View.GONE && unrelated.getVisibility() == View.VISIBLE, "scoped mask");
            target.setVisibility(View.GONE); // host writes the very value already shown
            LayoutSettings.toggle(item, false);
            check(target.getVisibility() == View.GONE, "must not resurrect host-hidden content");
            LayoutSettings.toggle(item, true);
            target.setVisibility(View.INVISIBLE);
            check(target.getVisibility() == View.GONE, "recycled host write stays masked");
            LayoutSettings.toggle(item, false);
            check(target.getVisibility() == View.INVISIBLE, "preserve latest host intent");
        }
    }

    private static void headerGeometry() {
        View header = new View();
        header.setMinimumHeight(48);
        HomeLiveViews.track(header, HomePagePurifier::collapseWholeHeader, true, true);
        for (var item : List.of(HOME_TOP, HOME_MENUS, HOME_ORDER, HOME_SEARCH_BANNER, HOME_SEARCH_HINT)) {
            LayoutSettings.toggle(item, true);
        }
        check(header.getVisibility() == View.GONE && header.getLayoutParams().height == 0
                && header.getMinimumHeight() == 0, "legacy joint collapse");
        ViewGroup list = new ViewGroup();
        list.setPadding(2, 22, 3, 4);
        HomeLiveViews.pinPadding(list, 9);
        HomeLiveViews.pinPadding(list, 11);
        list.setPadding(6, 11, 7, 8);
        LayoutSettings.toggle(HOME_MENUS, false);
        check(header.getVisibility() == View.VISIBLE && header.getLayoutParams().height == -2
                && header.getMinimumHeight() == 48, "header dimensions restored");
        check(list.getPaddingTop() == 22 && list.getPaddingLeft() == 6 && list.getPaddingRight() == 7
                && list.getPaddingBottom() == 8 && !list.getClipToPadding(), "restore module-owned edges only");
        View detached = new View();
        HomeLiveViews.track(detached, HOME_MENUS);
        detached.attach(false);
        LayoutSettings.toggle(HOME_MENUS, true);
        check(detached.getVisibility() == View.VISIBLE, "save skips detached views");
        detached.attach(true);
        check(detached.getVisibility() == View.GONE, "reattach applies latest rules");
        LayoutSettings.toggle(HOME_MENUS, false);
        LayoutSettings.toggle(HOME_SEARCH_HINT, false);
    }

    private static void searchHint() {
        AutoScrollTextView widget = new AutoScrollTextView();
        widget.setTextList(List.of(new PlacementSearchWord("initial", null)));
        check(widget.binds == 1 && widget.currentTextView.getText().equals("initial"), "ordinary bind");
        widget.isAnimating = true;
        widget.nextTextView.setText("old animation");
        LayoutSettings.toggle(HOME_SEARCH_HINT, true);
        check(widget.binds == 2 && widget.currentTextView.getText().equals("搜索商家或套餐")
                && widget.nextTextView.getText().equals("搜索商家或套餐"), "hide both animated faces");
        List<PlacementSearchWord> latest = new ArrayList<>(List.of(new PlacementSearchWord("latest", "#123456")));
        widget.setTextList(latest);
        latest.clear();
        widget.attach(false);
        LayoutSettings.toggle(HOME_SEARCH_HINT, false);
        check(widget.binds == 3, "do not bind detached view");
        widget.attach(true);
        check(widget.binds == 4 && widget.currentTextView.getText().equals("latest")
                && widget.nextTextView.getText().equals("latest"), "restore latest local list on attach");
        LayoutSettings.toggle(HOME_SEARCH_HINT, false);
        check(widget.binds == 4, "unrelated save must not replay bind");
        AutoScrollTextView empty = new AutoScrollTextView();
        empty.currentTextView.setText("host default");
        HomeLiveSearchHint.track(empty);
        LayoutSettings.toggle(HOME_SEARCH_HINT, true);
        LayoutSettings.toggle(HOME_SEARCH_HINT, false);
        check(empty.currentTextView.getText().equals("host default"), "empty bind must not retain placeholder");
    }

    private static void searchBanner() {
        LayoutSettings.toggle(HOME_SEARCH_BANNER, false);
        HomeAppBarLayoutView bar = new HomeAppBarLayoutView();
        var binding = bar.getSearchBinding();
        bar.updateTitleView();
        bar.updateSearchRightImgList(List.of("host data"));
        check(binding.bannerSearchRight.getVisibility() == View.VISIBLE, "host initial banner");
        LayoutSettings.toggle(HOME_SEARCH_BANNER, true);
        check(binding.bannerSearchRight.getVisibility() == View.GONE
                && ((ColorDrawable) binding.tvSearch.getBackground()).color == 1, "hide only banner, preserve search button contrast");
        LayoutSettings.toggle(HOME_SEARCH_BANNER, false);
        check(binding.bannerSearchRight.getVisibility() == View.VISIBLE && bar.updates == 1
                && ((ColorDrawable) binding.tvSearch.getBackground()).color == 1, "restore without SDK or title rebind");
        LayoutSettings.toggle(HOME_SEARCH_BANNER, true);
        bar.updateTitleView();
        bar.updateSearchRightImgList(List.of("would preload"));
        LayoutSettings.toggle(HOME_SEARCH_BANNER, false);
        check(bar.updates == 1 && bar.renders == 1 && binding.bannerSearchRight.getVisibility() == View.GONE
                && ((ColorDrawable) binding.tvSearch.getBackground()).color == 2, "no replay, stale creative stays hidden");
        bar.renderSearchRightBanner();
        check(bar.renders == 1 && binding.bannerSearchRight.getVisibility() == View.GONE, "an in-flight renderer cannot restore stale data");
        bar.updateSearchRightImgList(List.of("natural new data"));
        check(bar.updates == 2 && binding.bannerSearchRight.getVisibility() == View.VISIBLE, "restore at normal producer bind");
    }

    public enum FeedType { normal, bigBrand, bigBrandV3, collect }
    public record Promotion(boolean exclusive, boolean newExclusive) {
        public boolean isBigBrand() { return exclusive; }
        public boolean isBigBrandNew() { return newExclusive; }
    }

    public record Feed(FeedType type, Promotion promotion, List<Promotion> list) {
        public FeedType getType() { return type; }
        public Promotion getPromotion() { return promotion; }
        public List<Promotion> getList() { return list; }

        public static Feed copy$default(Feed original, FeedType type, Object promotion, Object mt, Object elm,
                List<Promotion> list, Object p6, Object p7, Object p8, Object p9, Object p10, Object p11,
                Object p12, Object p13, Object p14, boolean p15, Object p16, Object p17, boolean p18,
                Object p19, Object p20, boolean p21, Object p22, int mask, Object marker) {
            check(mask == ((1 << 22) - 1 - (1 << 4)), "only copy the list");
            return new Feed(original.type, original.promotion, list);
        }
    }

    private static void brandCoupons() {
        var regular = new Promotion(false, false);
        var exclusive = new Promotion(true, false);
        var newExclusive = new Promotion(false, true);
        var normal = new Feed(FeedType.normal, regular, null);
        check(HomeBrandCoupons.filter(normal) == normal, "ordinary promotion preserved");
        check(HomeBrandCoupons.filter(new Feed(FeedType.bigBrandV3, regular, null)) == null, "brand insert removed");
        check(HomeBrandCoupons.filter(new Feed(FeedType.normal, newExclusive, null)) == null, "new exclusive removed");
        var mixed = new Feed(FeedType.collect, null, List.of(exclusive, regular));
        var shown = (Feed) HomeBrandCoupons.filter(mixed);
        check(shown != mixed && shown.list.equals(List.of(regular)) && mixed.list.size() == 2,
                "mixed store keeps ordinary activity without touching host data");
        check(HomeBrandCoupons.filter(new Feed(FeedType.collect, null, List.of(exclusive, newExclusive))) == null,
                "all-exclusive group removed");
    }

    public enum MtKind { meituan, meituanCollect }
    public record Deal(Long ratio) {
        public Long getRatio() { return ratio; }
    }
    public record Poi(Long ratio, List<Deal> plans) {
        public Long getRatio() { return ratio; }
        public List<Deal> getPlanActivityInfoList() { return plans; }

        public static Poi copy$default(Poi original, Object a1, Object a2, Object a3, Object a4,
                Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11,
                Object a12, Object a13, int a14, Object a15, Object a16, Object a17, Object a18,
                Object a19, Object a20, Object a21, Object a22, Object a23, Object a24, Object a25,
                List<Deal> plans, Object a27, Object a28, Object a29, Object a30, boolean a31,
                int a32, int mask, Object marker) {
            check(mask == ~(1 << 25), "only replace the POI plan list");
            return new Poi(original.ratio(), plans);
        }
    }
    public record MtFeed(MtKind kind, Poi poi, List<Deal> rows) {
        MtFeed(MtKind kind, Poi poi) { this(kind, poi, null); }
        public MtKind getType() { return kind; }
        public Poi getMtPromotion() { return poi; }
        public List<Deal> getMtList() { return rows; }

        public static MtFeed copy$default(MtFeed original, MtKind kind, Object promotion, Poi poi,
                Object elm, Object normal, List<Deal> rows, Object a7, Object a8, Object a9,
                Object a10, Object a11, Object a12, Object a13, Object a14, boolean a15,
                Object a16, Object a17, boolean a18, Object a19, Object a20, boolean a21,
                Object a22, int mask, Object marker) {
            check(mask == (~(1 << 2) & ~(1 << 5)), "preserve unrelated feed fields");
            return new MtFeed(original.kind(), poi, rows);
        }
    }

    private static void discountStores() {
        var normal = new Deal(null);
        var group = List.of(new Deal(2100L), normal, new Deal(1800L));
        var original = new MtFeed(MtKind.meituanCollect, new Poi(null, group), group);
        var shown = (MtFeed) HomeDiscountStores.filter(original);
        check(shown != original && shown.poi().plans().equals(List.of(normal))
                && shown.rows().equals(List.of(normal)) && original.poi().plans().size() == 3,
                "mixed card preserves regular activity, click positions and original data");
        check(HomeDiscountStores.filter(new MtFeed(MtKind.meituanCollect,
                new Poi(null, List.of(new Deal(2100L), new Deal(1800L))))) == null, "discount-only group removed");
        for (long ratio : new long[]{1, 1800, 2100, 3000, 9999})
            check(HomeDiscountStores.filter(new MtFeed(MtKind.meituan, new Poi(ratio, null))) == null, "discount removed");
        for (Long ratio : java.util.Arrays.asList(null, -1L, 0L, 10000L)) {
            var ordinary = new MtFeed(MtKind.meituan, new Poi(ratio, null));
            check(HomeDiscountStores.filter(ordinary) == ordinary, "regular activity retained");
        }
    }

    private static void attachment() {
        View root = new View();
        Object binding = new Object();
        int[] calls = {0};
        HomeLiveLayoutWatch.attach(root, binding, b -> calls[0]++);
        check(root.getViewTreeObserver().listeners.size() == 1, "layout watcher attached");
        root.attach(false);
        check(root.getViewTreeObserver().listeners.isEmpty(), "detached tree released");
        root.attach(true);
        check(calls[0] == 2 && root.getViewTreeObserver().listeners.size() == 1, "one watcher on reattach");
    }

    public static void invokeNoArgs(Object receiver, String name, Runnable body) {
        invoke(receiver, name, null, null, ignored -> body.run());
    }

    public static void invoke(Object receiver, String name, Class<?> argType, Object value, Consumer<Object> body) {
        try {
            Method method = (name.equals("setVisibility") ? View.class : receiver.getClass()).getMethod(name, argType == null ? new Class<?>[0] : new Class<?>[]{argType});
            XposedInterface.Hooker hook = HOOKS.get(method);
            if (hook == null) { body.accept(value); return; }
            hook.intercept(new XposedInterface.Chain() {
                public Executable getExecutable() { return method; }
                public Object getThisObject() { return receiver; }
                public List<Object> getArgs() { return value == null ? List.of() : List.of(value); }
                public Object getArg(int index) { return value; }
                public Object proceed() { body.accept(value); return null; }
                public Object proceed(Object[] args) { body.accept(args[0]); return null; }
                public Object proceedWith(Object o) { throw new AssertionError(); }
                public Object proceedWith(Object o, Object[] a) { throw new AssertionError(); }
            });
        } catch (Throwable t) { throw new AssertionError(t); }
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
