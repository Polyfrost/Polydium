package org.polyfrost.polydium.compat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class RenderTweaksNoShading {
    private static final Pattern MIX_LIGHT_SEPARATE = Pattern.compile("vec4\\s+minecraft_mix_light_separate\\s*\\(\\s*vec2\\s+\\w+\\s*,\\s*vec4\\s+(\\w+)\\s*\\)\\s*\\{");
    private static final String SENTINEL = "length(Light0_Direction) > 1000.0";
    private static final String IRIS_MIX_LIGHT = "vec4 minecraft_mix_light(vec3 lightDir0, vec3 lightDir1, vec3 normal, vec4 color) {";

    private RenderTweaksNoShading() {
    }

    public static String patchLightInclude(String source) {
        if (source == null || source.contains(SENTINEL))
            return source;
        Matcher matcher = MIX_LIGHT_SEPARATE.matcher(source);
        if (!matcher.find() || !source.substring(0, matcher.start()).contains("Light0_Direction;"))
            return source;
        return source.substring(0, matcher.end()) + " if (" + SENTINEL + ") return " + matcher.group(1) + ";" + source.substring(matcher.end());
    }

    public static String patchIrisFallback(String source) {
        return source.replace(IRIS_MIX_LIGHT, IRIS_MIX_LIGHT + " if (" + SENTINEL + ") return color;");
    }
}
