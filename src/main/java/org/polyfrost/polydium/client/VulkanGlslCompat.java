package org.polyfrost.polydium.client;

import java.util.regex.Pattern;

public final class VulkanGlslCompat {
    private static final Pattern FRAG_DEPTH_REDECLARATION = Pattern.compile(
            "(?:\\b(?:layout\\s*\\([^)]*\\)|invariant|precise)\\s*)*\\bout\\s+(?:(?:invariant|precise|lowp|mediump|highp)\\s+)*float\\s+gl_FragDepth\\s*;"
    );
    private static final Pattern DEPTH_RANGE_MEMBER = Pattern.compile("\\bgl_DepthRange\\s*\\.\\s*(near|far|diff)\\b");
    private static final Pattern DEPTH_RANGE = Pattern.compile("\\bgl_DepthRange\\b");
    private static final String DEPTH_RANGE_NAME = "polydium_DepthRange";
    private static final String DEPTH_RANGE_DECLARATION = """
            #ifndef POLYDIUM_DEPTH_RANGE
            #define POLYDIUM_DEPTH_RANGE
            struct polydium_DepthRangeParameters { float near; float far; float diff; };
            const polydium_DepthRangeParameters polydium_DepthRange = polydium_DepthRangeParameters(0.0, 1.0, 1.0);
            #endif
            """;

    private VulkanGlslCompat() {
    }

    public static String patch(String source) {
        if (source.contains("gl_FragDepth")) {
            source = FRAG_DEPTH_REDECLARATION.matcher(source).replaceAll(m -> m.group().contains("invariant") ? "invariant gl_FragDepth;" : "");
        }
        if (source.contains("gl_DepthRange")) {
            source = DEPTH_RANGE_MEMBER.matcher(source).replaceAll(m -> m.group(1).equals("near") ? "0.0" : "1.0");
            if (source.contains("gl_DepthRange")) {
                source = declareDepthRange(DEPTH_RANGE.matcher(source).replaceAll(DEPTH_RANGE_NAME));
            }
        }
        return source;
    }

    private static String declareDepthRange(String source) {
        String[] lines = source.split("\n", -1);
        int version = -1;
        for (int i = 0; i < lines.length; i++) {
            if (directive(lines[i]).equals("version")) {
                version = i;
                break;
            }
        }
        int insertAt = version + 1;
        int depth = 0;
        boolean inComment = false;
        for (int i = version + 1; i < lines.length; i++) {
            String line = lines[i].trim();
            if (inComment) {
                inComment = !line.contains("*/");
            } else if (line.startsWith("/*")) {
                inComment = !line.contains("*/");
            } else if (line.startsWith("#")) {
                String name = directive(line);
                if (name.startsWith("if")) {
                    depth++;
                } else if (name.equals("endif")) {
                    depth--;
                }
            } else if (!line.isEmpty() && !line.startsWith("//")) {
                break;
            }
            if (depth == 0 && !inComment) {
                insertAt = i + 1;
            }
        }
        StringBuilder out = new StringBuilder(source.length() + DEPTH_RANGE_DECLARATION.length());
        for (int i = 0; i < lines.length; i++) {
            if (i == insertAt) {
                out.append(DEPTH_RANGE_DECLARATION);
            }
            out.append(lines[i]);
            if (i < lines.length - 1) {
                out.append('\n');
            }
        }
        if (insertAt >= lines.length) {
            out.append('\n').append(DEPTH_RANGE_DECLARATION);
        }
        return out.toString();
    }

    private static String directive(String line) {
        String trimmed = line.trim();
        if (!trimmed.startsWith("#")) {
            return "";
        }
        int start = 1;
        while (start < trimmed.length() && Character.isWhitespace(trimmed.charAt(start))) {
            start++;
        }
        int end = start;
        while (end < trimmed.length() && Character.isLetter(trimmed.charAt(end))) {
            end++;
        }
        return trimmed.substring(start, end);
    }
}
