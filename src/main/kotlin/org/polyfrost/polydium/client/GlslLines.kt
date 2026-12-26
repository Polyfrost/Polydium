package org.polyfrost.polydium.client

import java.util.regex.Matcher
import java.util.regex.Pattern

object GlslLines {
    private val TOKEN = Pattern.compile("/\\*[\\s\\S]*?(?:\\*/|\\z)|//[^\\n]*|\\\\\\r?\\n|\\n")
    private val COMMENT_CONTINUATION = Pattern.compile("\\\\(\\r?\\n)")
    private val VERSION = Pattern.compile("(?:\\s++|/\\*[\\s\\S]*?\\*/|//[^\\n]*+)*+#[ \\t]*version[ \\t]+(\\d{1,9})")

    @JvmStatic fun joinContinuations(source: String): String {
        if (source.indexOf('\\') < 0) return source
        val version = VERSION.matcher(source)
        if (version.lookingAt() && Integer.parseInt(version.group(1)) >= 420) return source
        val m = TOKEN.matcher(source)
        val out = StringBuilder(source.length)
        var pending = 0
        while (m.find()) {
            val token = m.group()
            m.appendReplacement(out, "")
            if (token.startsWith("\\")) {
                pending++
            } else {
                out.append(if (token.startsWith("/*")) COMMENT_CONTINUATION.matcher(token).replaceAll("\$1") else token)
                if (token == "\n") {
                    out.append("\n".repeat(pending))
                    pending = 0
                }
            }
        }
        return m.appendTail(out).toString()
    }
}
