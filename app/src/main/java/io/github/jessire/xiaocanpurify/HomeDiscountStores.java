package io.github.jessire.xiaocanpurify;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

final class HomeDiscountStores {
    private HomeDiscountStores() {}

    static Object filter(Object feed) {
        Object poi = get(feed, "getMtPromotion");
        if (poi == null) return feed;
        Object type = get(feed, "getType");
        if (!(type instanceof Enum<?> kind)) return feed;
        if ("meituan".equals(kind.name())) return hasDiscount(poi) ? null : feed;
        if (!"meituanCollect".equals(kind.name())) return feed;

        Object plans = get(poi, "getPlanActivityInfoList");
        if (!(plans instanceof List<?> list) || list.isEmpty()) return feed;
        List<?> remaining = withoutDiscounts(list);
        if (remaining == list) return feed;
        if (remaining.isEmpty()) return null;

        // The grouped card reads its children and click positions from the POI copy.
        Object displayPoi = copy(poi, 35, 26, remaining, 0, null);
        if (displayPoi == null) return feed;
        Object mtList = get(feed, "getMtList");
        List<?> displayList = mtList instanceof List<?> rows ? withoutDiscounts(rows) : null;
        int size = 25;
        Object shown = copy(feed, size, 3, displayPoi, displayList != mtList ? 6 : 0, displayList);
        return shown != null ? shown : feed;
    }

    static boolean isDiscountRatio(Object value) {
        // Same bounds as PromotionLabelView.formatTrafficExpBMtDiscount.
        return value instanceof Long ratio && ratio > 0 && ratio < 10000;
    }

    static List<?> withoutDiscounts(List<?> list) {
        List<Object> remaining = new ArrayList<>(list.size());
        for (Object activity : list) if (!hasDiscount(activity)) remaining.add(activity);
        return remaining.size() == list.size() ? list : remaining;
    }

    private static boolean hasDiscount(Object value) { return isDiscountRatio(get(value, "getRatio")); }

    private static Object copy(Object original, int count, int index, Object replacement,
                               int second, Object secondValue) {
        Class<?> owner = original.getClass();
        for (Method method : owner.getDeclaredMethods()) {
            if (!"copy$default".equals(method.getName()) || !Modifier.isStatic(method.getModifiers())
                    || method.getParameterCount() != count || method.getReturnType() != owner) continue;
            Class<?>[] types = method.getParameterTypes();
            int mask = count - 2;
            if (types[0] != owner || types[mask] != int.class || types[mask + 1] != Object.class
                    || !types[index].isInstance(replacement)
                    || (second != 0 && !types[second].isInstance(secondValue))) continue;
            Object[] args = new Object[count];
            args[0] = original;
            for (int i = 1; i < mask; i++) {
                if (types[i] == boolean.class) args[i] = false;
                else if (types[i] == int.class) args[i] = 0;
            }
            args[index] = replacement;
            if (second != 0) args[second] = secondValue;
            args[mask] = ~(1 << (index - 1)) & (second == 0 ? -1 : ~(1 << (second - 1)));
            try { return method.invoke(null, args); }
            catch (ReflectiveOperationException | RuntimeException ignored) { return null; }
        }
        return null;
    }

    private static Object get(Object value, String getter) {
        if (value == null) return null;
        try { return value.getClass().getMethod(getter).invoke(value); }
        catch (ReflectiveOperationException | RuntimeException ignored) { return null; }
    }
}
