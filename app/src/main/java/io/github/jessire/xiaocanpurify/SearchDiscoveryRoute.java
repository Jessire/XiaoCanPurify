package io.github.jessire.xiaocanpurify;

import static io.github.jessire.xiaocanpurify.LayoutSettings.Item.HOME_SEARCH_DISCOVERY;

import io.github.libxposed.api.XposedInterface;

final class SearchDiscoveryRoute {
    private SearchDiscoveryRoute() {}

    static void install(XposedInterface xposed, ClassLoader cl) {
        if (!LayoutSettings.isVerifiedHost3212()) return;
        try {
            var links = Class.forName("com.realtech.common.entity.LinksBean", false, cl);
            var useLynx = links.getDeclaredMethod("getIfOpenSearchLynx");
            if (useLynx.getReturnType() != boolean.class) return;
            xposed.hook(useLynx).intercept(chain -> LayoutSettings.enabled(HOME_SEARCH_DISCOVERY)
                    ? Boolean.FALSE : chain.proceed());
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            MainHook.log("Search discovery route unavailable: " + e.getClass().getSimpleName());
        }
    }
}
