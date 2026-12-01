package org.polyfrost.polydium.client;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class GlslLines {
    private static final Pattern TOKEN = Pattern.compile("/\\*[\\s\\S]*?(?:\\*/|\\z)|//[^\\n]*|\\\\\\r?\\n|\\n");
    private static final Pattern COMMENT_CONTINUATION = Pattern.compile("\\\\(\\r?\\n)");
    private static final Pattern VERSION = Pattern.compile("(?:\\s++|/\\*[\\s\\S]*?\\*/|//[^\\n]*+)*+#[ \\t]*version[ \\t]+(\\d{1,9})");

    private GlslLines() {
    }

    public static String joinContinuations(final String source) {
        if (source.indexOf('\\') < 0) return source;
        Matcher version = VERSION.matcher(source);
        if (version.lookingAt() && Integer.parseInt(version.group(1)) >= 420) return source;
        Matcher m = TOKEN.matcher(source);
        StringBuilder out = new StringBuilder(source.length());
        int pending = 0;
        while (m.find()) {
            String token = m.group();
            m.appendReplacement(out, "");
            if (token.startsWith("\\")) {
                pending++;
            } else {
                out.append(token.startsWith("/*") ? COMMENT_CONTINUATION.matcher(token).replaceAll("$1") : token);
                if (token.equals("\n")) {
                    out.append("\n".repeat(pending));
                    pending = 0;
                }
            }
        }
        return m.appendTail(out).toString();
    }
}
