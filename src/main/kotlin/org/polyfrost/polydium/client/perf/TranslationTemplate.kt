package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import java.util.concurrent.ConcurrentHashMap
import java.util.function.Function
import java.util.regex.Matcher
import java.util.regex.Pattern

object TranslationTemplate {
    @JvmField val PERCENT = Any()

    private const val MAX_ENTRIES = 4096
    private val INVALID = arrayOf<Any>()
    private val FORMAT_PATTERN = Pattern.compile("%(?:(\\d+)\\$)?([A-Za-z%]|\$)")
    private val CACHE = ConcurrentHashMap<String, Array<Any>>()

    @JvmStatic fun parts(template: String, percent: Any, literal: Function<String, Any>): Array<Any>? {
        var parts: Array<Any>? = CACHE[template]
        if (parts == null) {
            parts = parse(template)
            if (parts == null) {
                parts = INVALID
            } else {
                for (i in parts.indices) {
                    if (parts[i] === PERCENT) {
                        parts[i] = percent
                    } else {
                        val text = parts[i] as? String
                        if (text != null) {
                            parts[i] = literal.apply(text)
                        }
                    }
                }
            }
            if (CACHE.size >= MAX_ENTRIES) {
                CACHE.clear()
            }
            CACHE.put(template, parts)
        }
        return if (parts === INVALID) null else parts
    }

    @JvmStatic fun parse(template: String): Array<Any>? {
        val parts = ArrayList<Any>()
        val matcher = FORMAT_PATTERN.matcher(template)
        var nextArgument = 0
        var current = 0

        while (matcher.find(current)) {
            val start = matcher.start()
            val end = matcher.end()
            if (start > current) {
                val prefix = template.substring(current, start)
                if (prefix.indexOf('%') != -1) {
                    return null
                }
                parts.add(prefix)
            }

            val type = matcher.group(2)
            if ("%" == type && end - start == 2) {
                parts.add(PERCENT)
            } else if ("s" == type) {
                val explicitIndex = matcher.group(1)
                if (explicitIndex == null) {
                    parts.add(nextArgument++)
                } else {
                    try {
                        parts.add(Integer.parseInt(explicitIndex) - 1)
                    } catch (e: NumberFormatException) {
                        return null
                    }
                }
            } else {
                return null
            }
            current = end
        }

        if (current < template.length) {
            val tail = template.substring(current)
            if (tail.indexOf('%') != -1) {
                return null
            }
            parts.add(tail)
        }
        return parts.toArray()
    }
}
//?}
