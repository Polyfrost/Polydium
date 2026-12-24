package org.polyfrost.polydium.compat;

import kotlin.Pair;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class OptiGuiIniTexture {
    private static final String KEY = "interaction.texture";

    private OptiGuiIniTexture() {
    }

    public static Iterable<Pair<String, String>> withDefault(Iterable<Pair<String, String>> selectors, Set<?> replaceableTextures) {
        if (replaceableTextures.size() != 1)
            return selectors;

        List<Pair<String, String>> result = new ArrayList<>();
        result.add(new Pair<>(KEY, replaceableTextures.iterator().next().toString()));
        for (Pair<String, String> selector : selectors) {
            if (KEY.equals(selector.getFirst()))
                return selectors;
            result.add(selector);
        }
        return result;
    }
}
