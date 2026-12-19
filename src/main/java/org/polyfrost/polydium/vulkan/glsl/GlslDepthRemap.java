package org.polyfrost.polydium.vulkan.glsl;

import java.util.regex.Pattern;

public final class GlslDepthRemap {
    private static final Pattern VERTEX_MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(void)?\\s*\\)");

    private GlslDepthRemap() {
    }

    public static String glToVulkanDepth(final String relaxed) {
        if (!VERTEX_MAIN.matcher(relaxed).find()) {
            return relaxed;
        }
        int at = relaxed.indexOf('\n') + 1;
        return relaxed.substring(0, at) + "#define main polydium_glMain\n" + relaxed.substring(at)
            + "\n#undef main\nvoid main() {\n  polydium_glMain();\n  gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5;\n}\n";
    }
}
