package io.github.jessire.xiaocanpurify;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;

import com.therouter.router.Navigator;

import java.lang.reflect.Proxy;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import io.github.jessire.xiaocanpurify.LayoutSettings.Item;
import io.github.libxposed.api.XposedInterface;

public final class HotSettingsTest {
    private static final EnumSet<Item> COLD = EnumSet.of(Item.NAV_EXTRA, Item.MAIN_FLOAT,
            Item.HOME_DISCOUNT_STORES, Item.HOME_SEARCH_DISCOVERY,
            Item.HOME_THEME, Item.HOME_TOP, Item.HOME_FEED, Item.HOME_BRAND_COUPON, Item.HOME_SECOND,
            Item.ORDER_AD, Item.ORDER_VOUCHER_NATIVE_AD, Item.DETAIL_AD);
    private static final EnumSet<Item> HOT = EnumSet.complementOf(COLD);

    public static void main(String[] args) throws Throwable {
        allSwitchesInOneProcess();
        coldFieldCompatibility();
        commitsAndRestart();
        navigationSnapshot();
        bottomBarTabs();
        hostVersions();
        System.out.println("HotSettingsTest passed");
    }

    private static void allSwitchesInOneProcess() throws Exception {
        Host host = new Host(2985);
        LayoutSettings.initialize(host);
        var baseline = LayoutSettings.read(host);
        check(!baseline.get(Item.NAV_HIDE_ORDER), "order remains visible by default");
        for (Item item : Item.values()) {
            boolean hot = HOT.contains(item);
            check(LayoutSettings.isHot(item) == hot, "classification: " + item);
            boolean initial = baseline.get(item);
            var changed = new EnumMap<>(baseline);
            changed.put(item, !initial);
            check(LayoutSettings.save(host, changed), "commit changed " + item);
            check(LayoutSettings.read(host).get(item) != initial, "persisted change " + item);
            check(LayoutSettings.enabled(item) == (hot ? !initial : initial), "runtime change " + item);
            check(LayoutSettings.coldEnabled(item) == initial, "startup state preserved " + item);
            check(LayoutSettings.needsRestart(changed) != hot, "restart check " + item);
            check(LayoutSettings.save(host, baseline), "restore baseline " + item);
            check(LayoutSettings.enabled(item) == initial, "restored runtime " + item);
            check(!LayoutSettings.needsRestart(baseline), "restart cleared " + item);
        }
        System.out.printf("PASS: all %d saved switches (%d hot, %d cold)%n",
                Item.values().length, HOT.size(), COLD.size());
        reset();
    }

    private static void coldFieldCompatibility() throws Exception {
        var active = LayoutSettings.class.getDeclaredField("active");
        var verified = LayoutSettings.class.getDeclaredField("verifiedHost3212");
        active.setAccessible(true);
        verified.setAccessible(true);
        check(LayoutSettings.enabled(Item.NAV_EXTRA), "cold default before initialization");
        check(!LayoutSettings.orderVoucherNativeAdEnabled(), "voucher fails open before initialization");
        checkRules(false, false, false, false);
        try {
            active.set(null, EnumSet.allOf(Item.class));
            checkRules(false, false, false, false);
            verified.setBoolean(null, true);
            checkRules(true, true, true, true);
            active.set(null, EnumSet.noneOf(Item.class));
            checkRules(false, false, false, false);
        } finally {
            active.set(null, null);
            verified.setBoolean(null, false);
        }
    }

    private static void commitsAndRestart() throws Exception {
        Host wrongVersion = new Host(2986);
        LayoutSettings.initialize(wrongVersion);
        check(LayoutSettings.save(wrongVersion, LayoutSettings.read(wrongVersion)), "unverified host saves");
        checkRules(false, false, false, false);
        reset();

        Host host = new Host(2985);
        // Exercise save before lifecycle initialization. The baseline must come from storage.
        EnumMap<Item, Boolean> baseline = LayoutSettings.read(host);
        EnumMap<Item, Boolean> hotOnly = new EnumMap<>(baseline);
        HOT.forEach(item -> hotOnly.put(item, false));
        host.duringCommit = () -> checkRules(true, true, true, true);
        check(LayoutSettings.save(host, hotOnly), "first save");
        checkRules(false, false, false, false);
        check(!LayoutSettings.needsRestart(hotOnly), "hot-only save doesn't require restart");
        check(!LayoutSettings.enabled(Item.HOME_FREE_ORDER_POPUP), "enabled reads the live value");

        var failed = new EnumMap<>(baseline);
        failed.put(Item.NAV_EXTRA, false);
        host.commitResult = false;
        host.duringCommit = () -> checkRules(false, false, false, false);
        check(!LayoutSettings.save(host, failed), "commit false is returned");
        check(LayoutSettings.read(host).equals(failed), "fake prefs model a changed cache on failed disk write");
        checkRules(false, false, false, false);
        check(LayoutSettings.enabled(Item.NAV_EXTRA), "failed write cannot affect cold runtime");

        host.commitResult = true;
        var mixed = new EnumMap<>(hotOnly);
        mixed.put(Item.NAV_EXTRA, false);
        mixed.put(Item.ORDER_VOUCHER_NATIVE_AD, false);
        mixed.put(Item.DETAIL_FOOD_DETECTIVE_WEB_EXIT, true);
        mixed.put(Item.HOME_FREE_ORDER_POPUP, true);
        check(LayoutSettings.save(host, mixed), "mixed save");
        checkRules(false, false, true, true);
        check(LayoutSettings.enabled(Item.NAV_EXTRA) && LayoutSettings.orderVoucherNativeAdEnabled(),
                "cold runtime unchanged");
        var saved = LayoutSettings.read(host);
        check(LayoutSettings.needsRestart(saved), "reopened saved values still have pending cold rules");
        var draft = new EnumMap<>(saved);
        draft.put(Item.NAV_EXTRA, true);
        check(LayoutSettings.needsRestart(draft), "one pending cold rule still needs a restart");
        draft.put(Item.ORDER_VOUCHER_NATIVE_AD, true);
        check(!LayoutSettings.needsRestart(draft), "reverting cold draft to baseline clears notice");
        check(LayoutSettings.needsRestart(saved), "cancelling draft restores saved pending cold state");
        reset();
        LayoutSettings.initialize(host);
        check(!LayoutSettings.enabled(Item.NAV_EXTRA) && !LayoutSettings.orderVoucherNativeAdEnabled(),
                "cold rules apply on restart");
        check(!LayoutSettings.needsRestart(saved), "saved cold changes now applied");
        checkRules(false, false, true, true);
        reset();
    }

    private static void navigationSnapshot() throws Throwable {
        Host host = new Host(2985);
        LayoutSettings.initialize(host);
        var pageOnly = LayoutSettings.read(host);
        pageOnly.put(Item.DETAIL_FOOD_DETECTIVE_AUTO_JUMP, false);
        check(LayoutSettings.save(host, pageOnly), "page-only save");
        var autoOnly = new EnumMap<>(pageOnly);
        autoOnly.put(Item.ORDER_FOOD_DETECTIVE_PAGE, false);
        autoOnly.put(Item.DETAIL_FOOD_DETECTIVE_AUTO_JUMP, true);
        Runnable switchRules = () -> check(LayoutSettings.save(host, autoOnly), "auto-only save");

        XposedInterface.Hooker[] hook = { null };
        FoodDetectiveAutoJump.install(proxy(XposedInterface.class, (p, m, a) -> {
            check(m.getName().equals("hook"), "navigation registration");
            return proxy(XposedInterface.HookBuilder.class, (bp, bm, ba) -> {
                check(bm.getName().equals("intercept"), "interceptor registration");
                hook[0] = (XposedInterface.Hooker) ba[0];
                return null;
            });
        }), HotSettingsTest.class.getClassLoader());
        check(hook[0] != null, "production navigation hook installed");
        var old = LayoutSettings.hotRules();
        check(!proceeds(hook[0], switchRules), "in-flight navigation keeps its original selection");
        check(old.blockTaskPage && !old.blockAutoJump, "previous snapshot is immutable");
        checkRules(false, true, true, true);
        check(proceeds(hook[0], () -> {}), "next manual navigation sees new snapshot");
    }

    private static boolean proceeds(XposedInterface.Hooker hook, Runnable midCall) throws Throwable {
        boolean[] proceeded = { false };
        Object[] args = { new Navigator("/web", "https://gw.hzaiguojiang.com/static/act/singleActivity.html#/new-recommend"),
                null, null, 3, null };
        hook.intercept(proxy(XposedInterface.Chain.class, (p, m, a) -> {
            switch (m.getName()) {
                case "getArg":
                    int index = (int) a[0];
                    if (index == 1) midCall.run();
                    return args[index];
                case "proceed":
                    proceeded[0] = true;
                    return null;
                default: throw new AssertionError(m.getName());
            }
        }));
        return proceeded[0];
    }

    private static <T> T proxy(Class<T> type, java.lang.reflect.InvocationHandler handler) {
        return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, handler));
    }

    private static void bottomBarTabs() throws Exception {
        Host host = new Host(2985);
        LayoutSettings.initialize(host);
        var defaults = LayoutSettings.read(host);
        check(defaults.get(Item.NAV_HIDE_VIP) && defaults.get(Item.NAV_HIDE_TASK),
                "vip and benefit hidden by default");
        check(!defaults.get(Item.NAV_HIDE_HOME) && !defaults.get(Item.NAV_HIDE_ORDER),
                "home and order visible by default");
        check(LayoutSettings.tabHidden(Item.NAV_HIDE_VIP)
                && LayoutSettings.tabHidden(Item.NAV_HIDE_TASK), "default hides vip and benefit");
        check(!LayoutSettings.tabHidden(Item.NAV_HIDE_HOME), "home shown by default");

        var all = new EnumMap<>(defaults);
        all.put(Item.NAV_HIDE_HOME, true);
        all.put(Item.NAV_HIDE_ORDER, true);
        all.put(Item.NAV_HIDE_VIP, true);
        all.put(Item.NAV_HIDE_TASK, true);
        check(LayoutSettings.save(host, all), "save all tab rules");
        check(LayoutSettings.tabHidden(Item.NAV_HIDE_ORDER), "order hides on demand");
        check(!LayoutSettings.tabHidden(Item.NAV_HIDE_HOME),
                "home is kept when order, vip and benefit are all hidden");

        var homeOnly = new EnumMap<>(defaults);
        homeOnly.put(Item.NAV_HIDE_HOME, true);
        homeOnly.put(Item.NAV_HIDE_ORDER, false);
        homeOnly.put(Item.NAV_HIDE_VIP, false);
        homeOnly.put(Item.NAV_HIDE_TASK, false);
        check(LayoutSettings.save(host, homeOnly), "save home-only rule");
        check(LayoutSettings.tabHidden(Item.NAV_HIDE_HOME), "home hides while others stay");
        check(!LayoutSettings.tabHidden(Item.NAV_HIDE_VIP), "vip can be restored");

        check(LayoutSettings.save(host, defaults), "restore tab defaults");
        System.out.println("PASS: bottom bar tabs are four independent hot switches");
        reset();
    }

    private static void hostVersions() {
        check(HostVersions.isSupported("3.21.2", 2985), "3.21.2 supported");
        check(HostVersions.isSupported("3.23.0", 3070), "3.23.0 supported");
        check(!HostVersions.isSupported("3.23.0", 2985), "mismatched code rejected");
        check(!HostVersions.isSupported("3.21.2", 3070), "mismatched name rejected");
        check(!HostVersions.isSupported("3.24.0", 3100), "unverified host rejected");
        System.out.println("PASS: verified host versions");
    }

    private static void checkRules(boolean page, boolean auto, boolean webExit, boolean popup) {
        check(LayoutSettings.foodDetectivePageEnabled() == page, "task page rule");
        check(LayoutSettings.foodDetectiveAutoJumpEnabled() == auto, "auto jump rule");
        check(LayoutSettings.foodDetectiveWebExitEnabled() == webExit, "web exit rule");
        check(LayoutSettings.homeFreeOrderPopupEnabled() == popup, "free-order popup rule");
    }

    private static void reset() throws Exception {
        for (String field : new String[]{"active", "liveRules", "verifiedHost3212"}) {
            var f = LayoutSettings.class.getDeclaredField(field);
            f.setAccessible(true);
            f.set(null, field.equals("verifiedHost3212") ? Boolean.FALSE : null);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static final class Host extends Context {
        final int versionCode;
        final Map<String, Boolean> stored = new HashMap<>();
        boolean commitResult = true;
        Runnable duringCommit = () -> {};

        Host(int versionCode) { this.versionCode = versionCode; }
        @Override public String getPackageName() { return MainHook.TARGET_PACKAGE; }
        @Override public PackageManager getPackageManager() {
            return new PackageManager() {
                @Override public PackageInfo getPackageInfo(String name, int flags) {
                    PackageInfo info = new PackageInfo();
                    info.versionName = "3.21.2";
                    info.versionCode = versionCode;
                    return info;
                }
            };
        }
        @Override public SharedPreferences getSharedPreferences(String name, int mode) {
            return new SharedPreferences() {
                @Override public boolean getBoolean(String key, boolean fallback) {
                    return stored.getOrDefault(key, fallback);
                }
                @Override public Editor edit() {
                    return new Editor() {
                        final Map<String, Boolean> pending = new HashMap<>();
                        @Override public Editor putBoolean(String key, boolean value) {
                            pending.put(key, value);
                            return this;
                        }
                        @Override public boolean commit() {
                            stored.putAll(pending);
                            duringCommit.run();
                            return commitResult;
                        }
                    };
                }
            };
        }
    }
}
