package org.polyfrost.polydium.client

import java.util.regex.Pattern

object VulkanGlslCompat {
    private val FRAG_DEPTH_REDECLARATION = Pattern.compile(
        "(?:\\b(?:layout\\s*\\([^)]*\\)|invariant|precise)\\s*)*\\bout\\s+(?:(?:invariant|precise|lowp|mediump|highp)\\s+)*float\\s+gl_FragDepth\\s*;"
    )
    private val DEPTH_RANGE_MEMBER = Pattern.compile("\\bgl_DepthRange\\s*\\.\\s*(near|far|diff)\\b")
    private val DEPTH_RANGE = Pattern.compile("\\bgl_DepthRange\\b")
    private const val DEPTH_RANGE_NAME = "polydium_DepthRange"
    private val DEPTH_RANGE_DECLARATION = """
        #ifndef POLYDIUM_DEPTH_RANGE
        #define POLYDIUM_DEPTH_RANGE
        struct polydium_DepthRangeParameters { float near; float far; float diff; };
        const polydium_DepthRangeParameters polydium_DepthRange = polydium_DepthRangeParameters(0.0, 1.0, 1.0);
        #endif
    """.trimIndent()

    @JvmStatic fun patch(initialSource: String): String {
        var source = initialSource
        if (source.contains("gl_FragDepth")) {
            source = FRAG_DEPTH_REDECLARATION.matcher(source).replaceAll { m -> if (m.group().contains("invariant")) "invariant gl_FragDepth;" else "" }
        }
        if (source.contains("gl_DepthRange")) {
            source = DEPTH_RANGE_MEMBER.matcher(source).replaceAll { m -> if (m.group(1) == "near") "0.0" else "1.0" }
            if (source.contains("gl_DepthRange")) {
                source = declareDepthRange(DEPTH_RANGE.matcher(source).replaceAll(DEPTH_RANGE_NAME))
            }
        }
        return source
    }

    private fun declareDepthRange(source: String): String {
        val lines = source.split("\n").toMutableList()
        val version = lines.indexOfFirst { directive(it) == "version" }
        var insertAt = version + 1
        var depth = 0
        var inComment = false
        for (i in version + 1 until lines.size) {
            val line = lines[i].trim()
            if (inComment) {
                inComment = !line.contains("*/")
            } else if (line.startsWith("/*")) {
                inComment = !line.contains("*/")
            } else if (line.startsWith("#")) {
                val name = directive(line)
                if (name.startsWith("if")) depth++ else if (name == "endif") depth--
            } else if (line.isNotEmpty() && !line.startsWith("//")) {
                break
            }
            if (depth == 0 && !inComment) insertAt = i + 1
        }
        lines.add(insertAt, DEPTH_RANGE_DECLARATION)
        return lines.joinToString("\n")
    }

    private fun directive(line: String): String {
        val trimmed = line.trim()
        if (!trimmed.startsWith("#")) return ""
        return trimmed.substring(1).trimStart().takeWhile(Char::isLetter)
    }
}
