package org.polyfrost.polydium.vulkan.glsl;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GlslDepthRemap {
    private static final Pattern VERTEX_MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(void)?\\s*\\)");

    private GlslDepthRemap() {
    }

    public static String glToVulkanDepth(final String relaxed) {
        Matcher main = VERTEX_MAIN.matcher(relaxed);
        if (!main.find()) {
            return relaxed;
        }
        return main.replaceAll("void polydium_glMain()")
            + "\nvoid main() {\n  polydium_glMain();\n  gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5;\n}\n";
    }
}
