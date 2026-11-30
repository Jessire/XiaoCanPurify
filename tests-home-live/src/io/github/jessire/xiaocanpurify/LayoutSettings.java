package io.github.jessire.xiaocanpurify;

import java.util.EnumSet;

final class LayoutSettings {
    enum Item {
        HOME_THEME, HOME_SEARCH_HINT, HOME_SEARCH_BANNER, HOME_TOP, HOME_MENUS,
        HOME_FEED, HOME_DISCOUNT_STORES, HOME_BRAND_COUPON, HOME_ORDER, HOME_FAB, HOME_BOTTOM, HOME_SECOND
    }
    static boolean verified = true;
    static final EnumSet<Item> values = EnumSet.noneOf(Item.class);
    private static Runnable listener;
    static void addLiveListener(Runnable value) { listener = value; }
    static boolean enabled(Item item) { return values.contains(item); }
    static boolean isVerifiedHost3212() { return verified; }
    static void toggle(Item item, boolean value) {
        if (value) values.add(item); else values.remove(item);
        listener.run();
    }
}
