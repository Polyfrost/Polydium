package org.polyfrost.polydium.client

import java.util.regex.Matcher
import java.util.regex.Pattern

object VulkanGlslCompat {
    private val FRAG_DEPTH_REDECLARATION = Pattern.compile(
        "(?:\\b(?:layout\\s*\\([^)]*\\)|invariant|precise)\\s*)*\\bout\\s+(?:(?:invariant|precise|lowp|mediump|highp)\\s+)*float\\s+gl_FragDepth\\s*;"
    )
    private val DEPTH_RANGE_MEMBER = Pattern.compile("\\bgl_DepthRange\\s*\\.\\s*(near|far|diff)\\b")

    @JvmStatic fun patch(initialSource: String): String {
        var source = initialSource
        if (source.contains("gl_FragDepth")) {
            source = guardFragDepth(source)
        }
        if (source.contains("gl_DepthRange")) {
            source = DEPTH_RANGE_MEMBER.matcher(source).replaceAll { m -> if (m.group(1) == "near") "0.0" else "1.0" }
        }
        return source
    }

    private fun guardFragDepth(source: String): String = FRAG_DEPTH_REDECLARATION.matcher(source).replaceAll { m ->
        val before = source.substring(source.lastIndexOf('\n', m.start() - 1) + 1, m.start())
        val redeclaration = m.group()
        val fallback = if (redeclaration.contains("invariant")) "#else\ninvariant gl_FragDepth;\n" else ""
        Matcher.quoteReplacement(
            if (before.contains("//") || before.trimStart().startsWith("#")) redeclaration
            else "\n#if __VERSION__ >= 420\n$redeclaration\n$fallback#endif\n"
        )
    }
}
