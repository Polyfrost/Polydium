package org.polyfrost.polydium.client.perf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Sodium Extra's animation settings by sprite name, for one map lookup in place of its scan over every list. */
public final class AnimationFilter {
    private AnimationFilter() {
    }

    /**
     * Turns Sodium Extra's {@code Map<Supplier<Boolean>, List<Identifier>>} around into name -> setting. The first list
     * holding a name wins, as in Sodium Extra's scan. Null when the map doesn't have that shape (then its own code runs).
     */
    @SuppressWarnings("unchecked")
    public static Map<Object, Supplier<Boolean>> invert(Object lists) {
        if (!(lists instanceof Map<?, ?> map))
            return null;
        Map<Object, Supplier<Boolean>> bySprite = new HashMap<>();
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!(entry.getKey() instanceof Supplier<?> setting) || !(entry.getValue() instanceof List<?> names))
                return null;
            for (Object name : names)
                bySprite.putIfAbsent(name, (Supplier<Boolean>) setting);
        }
        return bySprite;
    }

    /** What Sodium Extra's shouldAnimate returns for a non-null name: the setting of the list holding it, else true. */
    public static boolean shouldAnimate(Map<Object, Supplier<Boolean>> bySprite, Object name) {
        Supplier<Boolean> setting = bySprite.get(name);
        return setting == null || setting.get();
    }
}
