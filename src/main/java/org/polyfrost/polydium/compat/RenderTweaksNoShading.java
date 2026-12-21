package org.polyfrost.polydium.compat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RenderTweaksNoShading {
    private static final Pattern MIX_LIGHT_SEPARATE = Pattern.compile("vec4\\s+minecraft_mix_light_separate\\s*\\(\\s*vec2\\s+\\w+\\s*,\\s*vec4\\s+(\\w+)\\s*\\)\\s*\\{");
    private static final String SENTINEL = "length(Light0_Direction) > 1000.0";

    private RenderTweaksNoShading() {
    }

    public static String patchLightInclude(String source) {
        if (source == null || source.contains(SENTINEL))
            return source;
        Matcher matcher = MIX_LIGHT_SEPARATE.matcher(source);
        if (!matcher.find())
            return source;
        return source.substring(0, matcher.end()) + "\n    if (" + SENTINEL + ") return " + matcher.group(1) + ";" + source.substring(matcher.end());
    }
}
