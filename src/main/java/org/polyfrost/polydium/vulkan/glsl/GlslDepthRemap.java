package org.polyfrost.polydium.vulkan.glsl;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GlslDepthRemap {
    private static final Pattern VERTEX_MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(void)?\\s*\\)");
    private static final Pattern VERSION_LINE = Pattern.compile("^[ \\t]*#[ \\t]*version\\b.*(\\r?\\n|$)", Pattern.MULTILINE);

    private GlslDepthRemap() {
    }

    public static String glToVulkanDepth(final String source) {
        if (!VERTEX_MAIN.matcher(source).find()) {
            return source;
        }
        Matcher version = VERSION_LINE.matcher(source);
        int at = version.find() ? version.end() : 0;
        String prefix = source.substring(0, at);
        if (!prefix.isEmpty() && !prefix.endsWith("\n")) {
            prefix += "\n";
        }
        return prefix + "#define main polydium_glMain\n" + source.substring(at)
            + "\n#undef main\nvoid main() {\n  polydium_glMain();\n  gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5;\n}\n";
    }
}
