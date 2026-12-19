package org.polyfrost.polydium.client.perf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class AnimationFilter {
    private AnimationFilter() {
    }

    @SuppressWarnings("unchecked") // the settings come from another mod's untyped map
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

    public static boolean shouldAnimate(Map<Object, Supplier<Boolean>> bySprite, Object name) {
        Supplier<Boolean> setting = bySprite.get(name);
        return setting == null || setting.get();
    }
}
