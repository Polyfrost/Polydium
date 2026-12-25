package org.polyfrost.polydium.vulkan.glsl

import java.util.regex.Matcher
import java.util.regex.Pattern

object GlslDepthRemap {
    private val VERTEX_MAIN = Pattern.compile("\\bvoid\\s+main\\s*\\(\\s*(void)?\\s*\\)")

    @JvmStatic fun glToVulkanDepth(relaxed: String): String {
        val main = VERTEX_MAIN.matcher(relaxed)
        if (!main.find()) {
            return relaxed
        }
        return main.replaceAll("void polydium_glMain()") +
            "\nvoid main() {\n  polydium_glMain();\n  gl_Position.z = (gl_Position.z + gl_Position.w) * 0.5;\n}\n"
    }
}
