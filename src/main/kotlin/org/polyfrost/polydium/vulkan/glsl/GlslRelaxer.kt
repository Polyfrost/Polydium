package org.polyfrost.polydium.vulkan.glsl

import org.polyfrost.polydium.client.GlslLines

import java.util.Arrays
import java.util.Collections
import java.util.function.Function
import java.util.regex.MatchResult
import java.util.regex.Matcher
import java.util.regex.Pattern

object GlslRelaxer {
    // A backslash before the newline continues a // comment onto the next line.
    private val COMMENT = Pattern.compile("/\\*[\\s\\S]*?\\*/|//(?:\\\\\\r?\\n|[^\\n])*")
    private val VERSION = Pattern.compile("^[ \\t]*#[ \\t]*version[ \\t]+(\\d+)(?:[ \\t]+(\\w+))?[ \\t]*\$", Pattern.MULTILINE)
    private val OPAQUE_TYPE = Pattern.compile("(?:[iu]?sampler|[iu]?image|[iu]?texture|atomic_uint|subpassInput)\\w*")

    // The trailing lookahead skips block members, which may legally repeat the block's uniform qualifier.
    private val LOOSE_UNIFORM = Pattern.compile(
        "(?:\\blayout\\s*\\([^)]*\\)\\s*)?\\buniform\\s+(?:(?:lowp|mediump|highp)\\s+)?(?!${OPAQUE_TYPE.pattern()}\\b)(\\w+)\\s+([^;{#]+);(?![^{}]*})"
    )
    private val OBJECT_MACRO = Pattern.compile("^[ \\t]*#[ \\t]*define[ \\t]+(\\w+)[ \\t]+(.*?)[ \\t]*\$", Pattern.MULTILINE)
    private val WORD = Pattern.compile("\\w+")
    private val INT_LITERAL = Pattern.compile("(0[xX][0-9a-fA-F]+|\\d+)[uU]?")
    private val DECLARATOR = Pattern.compile("\\s*(\\w+)\\s*(?:\\[\\s*([^]]*?)\\s*])?\\s*(?:=\\s*(.*?))?\\s*", Pattern.DOTALL)
    private val BUILTIN_TYPE = Pattern.compile("float|double|u?int|bool|[biud]?vec[234]|d?mat[234](?:x[234])?")
    private val BLOCK_LAYOUT = Pattern.compile("\\blayout\\s*\\(([^)#]*)\\)(?=\\s*(?:uniform|buffer)\\b)")
    private val PACKING = Pattern.compile("(?<=^|,)(\\s*)(?:shared|packed)(?=\\s*(?:,|\$))")
    private val SPLICE = Pattern.compile("\\\\[ \\t]*\\r?\\n")
    private val CONDITIONAL = Pattern.compile("^\\s*#\\s*(?:if|ifdef|ifndef|elif)\\b")
    private const val MARKER = "POLYDIUM_DEFINED_"
    private val EXTENSION_REQUIRE = Pattern.compile("(#[ \\t]*extension[ \\t]+\\w+[ \\t]*:[ \\t]*)require\\b")
    private val DRAW_PARAMETER = Pattern.compile("\\bgl_(?:BaseVertex|BaseInstance|DrawID)ARB\\b")
    private val VULKAN = Pattern.compile("\\bVULKAN\\b")
    private val LEGACY_BUILTINS = arrayOf(
        arrayOf("texture1D", " texture"),
        arrayOf("texture2D", " texture"),
        arrayOf("texture3D", " texture"),
        arrayOf("textureCube", " texture"),
        arrayOf("texture1DLod", " textureLod"),
        arrayOf("texture2DLod", " textureLod"),
        arrayOf("texture3DLod", " textureLod"),
        arrayOf("textureCubeLod", " textureLod"),
        arrayOf("texture2DProj", " textureProj"),
        arrayOf("texture2DProjLod", " textureProjLod"),
        arrayOf("shadow2D", "(s, c) vec4(texture(s, c))"),
        arrayOf("shadow2DProj", "(s, c) vec4(textureProj(s, c))"),
    )
    private val ALIASES: String
    private val ALIAS_BODIES: MutableMap<String, String> = HashMap()
    private val ALIAS_MACRO: Pattern
    private val ALIAS_UNDEF: Pattern
    private val ALIAS_FUNCTION: Pattern
    private val ALIAS_NAME: Pattern

    init {
        val defines = StringBuilder()
        val names = StringBuilder()
        for (alias in LEGACY_BUILTINS) {
            defines.append("#define ").append(alias[0]).append(alias[1]).append('\n')
            names.append(if (names.length == 0) "" else "|").append(alias[0])
            ALIAS_BODIES.put(alias[0], alias[1])
        }
        ALIASES = defines.toString()
        ALIAS_MACRO = Pattern.compile("#[ \\t]*define[ \\t]+($names)\\b")
        ALIAS_UNDEF = Pattern.compile("#[ \\t]*undef[ \\t]+($names)\\b")
        ALIAS_NAME = Pattern.compile("\\b($names)\\b")
        ALIAS_FUNCTION = Pattern.compile("\\b(?!return\\b|else\\b|do\\b)\\w+\\s+($names)\\s*\\(")
    }

    // shaderc always defines VULKAN, but shaders written for these Minecraft versions expect OpenGL
    @JvmStatic fun hideVulkan(source: String): String = VULKAN.matcher(source).replaceAll("polydium_VULKAN")

    @JvmStatic fun relax(initialSource: String): String {
        var source = initialSource
        source = GlslLines.joinContinuations(stripComments(source))
        val macros = HashMap<String, MutableList<String>>()
        val define = OBJECT_MACRO.matcher(SPLICE.matcher(source).replaceAll(""))
        while (define.find()) {
            macros.computeIfAbsent(define.group(1)) { _ -> ArrayList() }.add(define.group(2))
        }

        source = relaxVersion(source)
        source = replaceOutsideDirectives(source, LOOSE_UNIFORM) { m -> toGlobals(m.group(), m.group(1), m.group(2), macros) }
        source = replaceOutsideDirectives(source, BLOCK_LAYOUT) { m -> "layout(${PACKING.matcher(m.group(1)).replaceAll("\$1std140")})" }
        return EXTENSION_REQUIRE.matcher(source).replaceAll("\$1enable")
    }

    @JvmStatic private fun replaceOutsideDirectives(source: String, pattern: Pattern, replacer: Function<MatchResult, String>): String {
        return pattern.matcher(source).replaceAll { m ->
            var lineStart = source.lastIndexOf('\n', m.start() - 1) + 1
            while (lineStart > 0 && continues(source.substring(source.lastIndexOf('\n', lineStart - 2) + 1, lineStart - 1))) {
                lineStart = source.lastIndexOf('\n', lineStart - 2) + 1
            }
            val directive = source.substring(lineStart, m.start()).trim { it <= ' ' }.startsWith("#")
            Matcher.quoteReplacement(if (directive) m.group() else replacer.apply(m))
        }
    }

    @JvmStatic private fun continues(line: String): Boolean = line.trimEnd().endsWith("\\")

    // The aliases are always defined up front, so a directive that defines one of those names gets an #undef first
    // and a directive that undefines one restores the alias, matching GL where the name falls back to the builtin.
    // Conditionals test a marker instead of the name. The marker copies the shader's own definition, so #ifdef and
    // #if see only that and never the alias. A function with one of those names is renamed, since texture2D and
    // friends are type keywords in Vulkan GLSL.
    @JvmStatic private fun undefAliases(body: String, firstLine: Int, version: Int): String {
        val lines = body.split("\n")
        val out = ArrayList<String>()
        var i = 0
        var end: Int
        while (i < lines.size) {
            end = i
            while (end < lines.size - 1 && continues(lines[end])) {
                end++
            }

            var logical = lines.subList(i, end + 1).joinToString("\n")
            val joined = SPLICE.matcher(logical).replaceAll("")
            val before = ArrayList<String>()
            val after = ArrayList<String>()
            if (joined.trim { it <= ' ' }.startsWith("#")) {
                var m = ALIAS_MACRO.matcher(joined)
                if (m.find()) {
                    before.add("#undef ${m.group(1)}")
                    after.add("#define $MARKER${joined.substring(m.start(1))}")
                }
                m = ALIAS_UNDEF.matcher(joined)
                if (m.find()) {
                    after.add("#undef $MARKER${m.group(1)}")
                    after.add("#define ${m.group(1)}${ALIAS_BODIES[m.group(1)]}")
                }
                if (CONDITIONAL.matcher(joined).find()) {
                    logical = ALIAS_NAME.matcher(logical).replaceAll("$MARKER\$1")
                }
            } else {
                ALIAS_FUNCTION.matcher(joined).results().map { m -> m.group(1) }.distinct().forEach { name ->
                    before.add("#undef $name")
                    before.add("#define $name polydium_$name")
                }
            }

            if (!before.isEmpty()) {
                out.addAll(before)
                out.add("#line ${lineDirective(firstLine + i, version)}")
            }
            out.add(logical)
            if (!after.isEmpty() && end < lines.size - 1) {
                out.addAll(after)
                out.add("#line ${lineDirective(firstLine + end + 1, version)}")
            }
            i = end + 1
        }

        return java.lang.String.join("\n", out)
    }

    // Before GLSL 330, #line N numbers the following line N + 1.
    @JvmStatic private fun lineDirective(nextLine: Int, version: Int): Int = if (version >= 330) nextLine else nextLine - 1

    // The preprocessor sees a comment as one space, so a block comment's newlines move to the end of its line
    // instead of splitting a #define in two. Line count stays the same for everything after it.
    @JvmStatic private fun stripComments(source: String): String {
        val m = COMMENT.matcher(source)
        val out = StringBuilder()
        var last = 0
        var pending = 0
        while (m.find()) {
            pending = appendCode(out, source.substring(last, m.start()), pending)
            val comment = m.group()
            if (comment.startsWith("/*")) {
                out.append(' ')
                pending += comment.count { it == '\n' }
            } else {
                pending = appendCode(out, comment.replace(Regex("[^\\n]"), ""), pending)
            }
            last = m.end()
        }
        appendCode(out, source.substring(last), pending)
        return out.toString()
    }

    @JvmStatic private fun appendCode(out: StringBuilder, code: String, pending: Int): Int {
        val newline = code.indexOf('\n')
        if (pending == 0 || newline < 0) {
            out.append(code)
            return pending
        }
        out.append(code, 0, newline + 1).append("\n".repeat(pending)).append(code, newline + 1, code.length)
        return 0
    }

    @JvmStatic private fun relaxVersion(source: String): String {
        val m = VERSION.matcher(source)
        if (!m.find()) {
            return "#version 150\n$ALIASES#line 0\n${undefAliases(source, 1, 150)}"
        }

        // for Vulkan, shaderc only has the built-ins of GL_ARB_shader_draw_parameters from GLSL 440 on
        val version = Math.max(Integer.parseInt(m.group(1)), if (DRAW_PARAMETER.matcher(source).find()) 440 else 150)
        val profile = m.group(2)
        val line = "#version $version${if (profile == null || profile == "compatibility") "" else " $profile"}"
        val versionLine = source.substring(0, m.start()).count { it == '\n' } + 1
        return line + "\n" + ALIASES + "#line " + lineDirective(versionLine + 1, version) +
            undefAliases(source.substring(m.end()), versionLine, version)
    }

    @JvmStatic private fun toGlobals(original: String, type: String, declarators: String, macros: Map<String, List<String>>): String {
        val types = expand(type, macros)
        if (types.stream().anyMatch { t -> WORD.matcher(t).results().anyMatch { w -> OPAQUE_TYPE.matcher(w.group()).matches() } }) {
            return original
        }

        val out = StringBuilder()
        for (declarator in splitTopLevel(declarators)) {
            val m = DECLARATOR.matcher(declarator)
            if (!m.matches()) {
                return original
            }

            val name = m.group(1)
            val size = m.group(2)
            val value = if (m.group(3) != null) m.group(3) else zero(type, types, size, macros)
            out.append(type).append(' ').append(name)
            if (size != null) {
                out.append('[').append(size).append(']')
            }
            if (value != null) {
                out.append(" = ").append(value)
            }
            out.append(';')
        }

        return out.toString()
    }

    @JvmStatic private fun zero(type: String, types: List<String>, size: String?, macros: Map<String, List<String>>): String? {
        if (types.size != 1 || !BUILTIN_TYPE.matcher(types[0]).matches()) {
            return null
        }
        if (size == null) {
            return "$type(0)"
        }

        val sizes = expand(size, macros)
        val literal = INT_LITERAL.matcher(sizes[0])
        if (sizes.size != 1 || !literal.matches()) {
            return null
        }

        val count: Int
        try {
            count = Integer.decode(literal.group(1))
        } catch (e: NumberFormatException) {
            return null
        }
        return "$type[$size](${java.lang.String.join(", ", Collections.nCopies(count, "$type(0)"))})"
    }

    @JvmStatic private fun expand(token: String, macros: Map<String, List<String>>): List<String> {
        val out = ArrayList<String>()
        expand(token, macros, out, 0)
        return out
    }

    @JvmStatic private fun expand(token: String, macros: Map<String, List<String>>, out: MutableList<String>, depth: Int) {
        val values = macros[token]
        if (values == null || depth > 8) {
            out.add(token)
            return
        }
        for (value in values) {
            if (WORD.matcher(value).matches()) {
                expand(value, macros, out, depth + 1)
            } else {
                val words = ArrayList<String>()
                WORD.matcher(value).results().forEach { w -> expand(w.group(), macros, words, depth + 1) }
                out.add(java.lang.String.join(" ", words))
            }
        }
    }

    @JvmStatic private fun splitTopLevel(s: String): List<String> {
        val parts = ArrayList<String>()
        var depth = 0
        var start = 0
        for (i in 0 until s.length) {
            val c = s[i]
            if (c == '(' || c == '[') {
                depth++
            } else if (c == ')' || c == ']') {
                depth--
            } else if (c == ',' && depth == 0) {
                parts.add(s.substring(start, i))
                start = i + 1
            }
        }

        parts.add(s.substring(start))
        return parts
    }
}
