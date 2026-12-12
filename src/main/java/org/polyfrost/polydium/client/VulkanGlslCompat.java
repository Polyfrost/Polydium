package org.polyfrost.polydium.client;

import java.util.regex.Pattern;

public final class VulkanGlslCompat {
    private static final Pattern FRAG_DEPTH_REDECLARATION = Pattern.compile(
            "(?:\\blayout\\s*\\([^)]*\\)\\s*)?\\bout\\s+(?:(?:lowp|mediump|highp)\\s+)?float\\s+gl_FragDepth\\s*;"
    );
    private static final Pattern DEPTH_RANGE = Pattern.compile("\\bgl_DepthRange\\s*\\.\\s*(near|far|diff)\\b");

    private VulkanGlslCompat() {
    }

    public static String patch(String source) {
        if (source.contains("gl_FragDepth")) {
            source = FRAG_DEPTH_REDECLARATION.matcher(source).replaceAll("");
        }
        if (source.contains("gl_DepthRange")) {
            source = DEPTH_RANGE.matcher(source).replaceAll(m -> m.group(1).equals("near") ? "0.0" : "1.0");
        }
        return source;
    }
}
