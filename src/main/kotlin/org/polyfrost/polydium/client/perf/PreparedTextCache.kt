package org.polyfrost.polydium.client.perf

//? if >= 1.21.10
import net.minecraft.network.chat.FontDescription
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import net.minecraft.util.FormattedCharSequence
import org.polyfrost.polydium.compat.FontrastCompat

import com.google.common.collect.ImmutableList

import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.util.Arrays
import java.util.Objects

interface PreparedTextCacheAccess {
    fun `polydium$enablePreparedTextCache`() {
        throw UnsupportedOperationException()
    }
}

// Geometry-cache idea ported from Argentum (TextBatcher), with permission from rdh.
class PreparedTextCache<V>(private val limit: Int) {
    class Key internal constructor(@JvmField internal val chars: IntArray, @JvmField internal val styles: Array<Any?>) {
        @JvmField internal var length = 0

        @JvmField internal var x = 0

        @JvmField internal var y = 0

        @JvmField internal var color = 0

        @JvmField internal var background = 0

        @JvmField internal var flags = 0

        @JvmField internal var hash = 0

        fun length(): Int = this.length

        fun position(index: Int): Int = this.chars[2 * index]

        fun codePoint(index: Int): Int = this.chars[2 * index + 1]

        fun style(index: Int): Any = this.styles[index].uncheckedCast()

        override fun hashCode(): Int = this.hash

        override fun equals(other: Any?): Boolean {
            if (other !is Key || this.hash != other.hash || this.length != other.length || this.x != other.x || this.y != other.y
                || this.color != other.color || this.background != other.background || this.flags != other.flags) {
                return false
            }
            var i = 0
            val end = 2 * this.length
            while (i < end) {
                if (this.chars[i] != other.chars[i]) {
                    return false
                }
                i++
            }
            var previous: Any? = null
            var previousOther: Any? = null
            for (i in 0 until this.length) {
                val style = this.styles[i]
                val otherStyle = other.styles[i]
                if (style === otherStyle || (style === previous && otherStyle === previousOther)) {
                    continue
                }
                if (!PreparedTextStyles.sameStyle(style.uncheckedCast<Style>(), otherStyle.uncheckedCast<Style>())) {
                    return false
                }
                previous = style
                previousOther = otherStyle
            }
            return true
        }
    }

    private class Seen {
        @JvmField var text: Any? = null

        @JvmField var x = 0

        @JvmField var y = 0
        private var color = 0
        private var background = 0
        private var flags = 0
        private var hash = 0

        fun set(text: Any, x: Int, y: Int, color: Int, background: Int, flags: Int): Seen {
            this.text = text
            this.x = x
            this.y = y
            this.color = color
            this.background = background
            this.flags = flags
            this.hash = 31 * (31 * (31 * (31 * (31 * text.hashCode() + x) + y) + color) + background) + flags
            return this
        }

        override fun hashCode(): Int = this.hash

        override fun equals(other: Any?): Boolean {
            return other is Seen && this.hash == other.hash && this.x == other.x && this.y == other.y && this.color == other.color
                && this.background == other.background && this.flags == other.flags && this.text == other.text
        }
    }

    private class Slot<T>(@JvmField var value: T, @JvmField var frame: Long)

    private val entries: LinkedHashMap<Key, Slot<V>> = lru(limit)
    private val seen: LinkedHashMap<Seen, Slot<Any?>> = lru(limit)
    private var frame = -1L
    private var entriesUsed = 0
    private var seenUsed = 0
    private var pending: Slot<Any?>? = null
    private val scratch = Key(IntArray(2 * MAX_LENGTH), arrayOfNulls<Any>(MAX_LENGTH))
    private val seenScratch = Seen()
    private var generation = 0
    private var runHash = 0
    private var lastStyle: Style? = null

    @Suppress("UNCHECKED_CAST") // slots hold values of type V stored as Object
    fun seen(text: Any, x: Float, y: Float, color: Int, background: Int, flags: Int): V? {
        this.pending = null
        if (!mayHit(text)) {
            return null
        }
        val key = this.seenScratch.set(text, x.toBits(), y.toBits(), color, background, flags)
        val slot = this.seen[key]
        key.text = null
        if (slot == null) {
            if (this.seenUsed < this.limit) {
                this.seenUsed++
                this.seen.put(Seen().set(text, key.x, key.y, color, background, flags), Slot<Any?>(SEEN, this.frame))
            }
            return null
        }
        if (slot.frame != this.frame) {
            slot.frame = this.frame
            this.seenUsed++
        }
        val value = slot.value
        if (value === SEEN) {
            slot.value = MUTABLE
            if (immutable(text)) {
                this.pending = slot
            }
        } else if (value !== MUTABLE) {
            return value as V
        }
        return null
    }

    fun remember(value: V): V {
        val pending = this.pending
        if (pending != null) {
            pending.value = value
            this.pending = null
        }
        return value
    }

    fun begin(generation: Int) {
        if (generation != this.generation) {
            this.entries.clear()
            this.seen.clear()
            this.generation = generation
        }
        // Once a frame has touched every slot, more inserts only evict text the next frame needs, so every lookup
        // would miss and still pay for the insert. Past that point keep what's cached and let the rest go uncached.
        if (PerfClock.frame != this.frame) {
            this.frame = PerfClock.frame
            this.entriesUsed = 0
            this.seenUsed = 0
        }
        this.scratch.length = 0
        this.runHash = 0
        this.lastStyle = null
    }

    fun add(position: Int, style: Style, codePoint: Int): Boolean {
        val key = this.scratch
        val length = key.length
        if (length == MAX_LENGTH) {
            return false
        }
        key.chars[2 * length] = position
        key.chars[2 * length + 1] = codePoint
        key.styles[length] = style
        key.length = length + 1
        val lastStyle = this.lastStyle
        if (lastStyle == null || !PreparedTextStyles.renderEquals(style, lastStyle)) {
            this.runHash = 31 * this.runHash + PreparedTextStyles.renderHash(style)
        }
        this.lastStyle = style
        this.runHash = 31 * (31 * this.runHash + position) + codePoint
        return true
    }

    fun get(x: Float, y: Float, color: Int, background: Int, flags: Int): V? {
        val key = this.scratch
        key.x = x.toBits()
        key.y = y.toBits()
        key.color = color
        key.background = background
        key.flags = flags
        key.hash = 31 * (31 * (31 * (31 * (31 * this.runHash + key.x) + key.y) + color) + background) + flags
        val slot = this.entries[key]
        if (slot == null) {
            return null
        }
        if (slot.frame != this.frame) {
            slot.frame = this.frame
            this.entriesUsed++
        }
        return slot.value
    }

    fun miss(): Key {
        val scratch = this.scratch
        val key = Key(Arrays.copyOf(scratch.chars, 2 * scratch.length), Arrays.copyOf(scratch.styles, scratch.length))
        key.length = scratch.length
        key.x = scratch.x
        key.y = scratch.y
        key.color = scratch.color
        key.background = scratch.background
        key.flags = scratch.flags
        key.hash = scratch.hash
        return key
    }

    fun put(key: Key, value: V) {
        if (this.entriesUsed < this.limit) {
            this.entriesUsed++
            this.entries.put(key, Slot(value, this.frame))
        }
    }

    private fun <K, T> lru(limit: Int): LinkedHashMap<K, T> {
        return object : LinkedHashMap<K, T>(64, 0.75F, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, T>): Boolean = this.size > limit
        }
    }

    private fun mayHit(text: Any): Boolean = text !is FormattedCharSequence || CAPTURED.get(text.javaClass) != null

    private fun immutable(value: Any?): Boolean {
        if (value is String || value is Style || value is Int) {
            return true
        }
        if (value is ImmutableList<*>) {
            for (element in value) {
                if (!immutable(element)) {
                    return false
                }
            }
            return true
        }
        if (value !is FormattedCharSequence) {
            return false
        }
        val captured = CAPTURED.get(value.javaClass)
        if (captured == null) {
            return false
        }
        try {
            for (field in captured) {
                if (!Modifier.isStatic(field.modifiers) && !immutable(field.get(value))) {
                    return false
                }
            }
            return true
        } catch (ignored: Throwable) {
            return false
        }
    }

    companion object {
        @JvmField val LIMIT: Int = Integer.getInteger("polydium.preparedTextCache", 8192)
        private const val MAX_LENGTH = 256
        private val SEEN = Any()
        private val MUTABLE = Any()

        private val CAPTURED: ClassValue<Array<Field>?> = object : ClassValue<Array<Field>?>() {
            override fun computeValue(type: Class<*>): Array<Field>? {
                if (type.nestHost !== FormattedCharSequence::class.java) {
                    return null
                }
                try {
                    val fields = type.declaredFields
                    for (field in fields) {
                        field.setAccessible(true)
                    }
                    return fields
                } catch (ignored: Throwable) {
                    return null
                }
            }
        }
    }
}

object PreparedTextStyles {
    @JvmStatic fun cacheable(style: Style): Boolean {
        return !style.isObfuscated && !FontrastCompat.forcesObfuscation()/*? if >= 1.21.10 {*/ && style.font is FontDescription.Resource/*?}*/
    }

    @JvmStatic fun renderHash(style: Style): Int {
        val color = style.color
        val colorHash = if (color == null) -1 else color.value
        //? if >= 1.21.4 {
        val shadow = style.shadowColor
        val hash = 31 * colorHash + (if (shadow == null) 0 else shadow)
        //?} else
        //val hash = colorHash
        val flags = ((((if (style.isBold) 1 else 0) or (if (style.isItalic) 2 else 0)) or (if (style.isUnderlined) 4 else 0)) or
            (if (style.isStrikethrough) 8 else 0)) or (if (style.isObfuscated) 16 else 0)
        return 31 * (31 * hash + flags) + style.font.hashCode()
    }

    @JvmStatic fun renderEquals(a: Style, b: Style): Boolean {
        if (a === b) {
            return true
        }
        val colorA = a.color
        val colorB = b.color
        if (colorA !== colorB && (colorA == null || colorB == null || colorA.value != colorB.value)) {
            return false
        }
        //? if >= 1.21.4 {
        if (a.shadowColor != b.shadowColor) {
            return false
        }
        //?}
        return a.isBold == b.isBold && a.isItalic == b.isItalic && a.isUnderlined == b.isUnderlined
            && a.isStrikethrough == b.isStrikethrough && a.isObfuscated == b.isObfuscated
            && a.font.equals(b.font)
    }

    @JvmStatic internal fun sameStyle(a: Style, b: Style): Boolean = renderEquals(a, b) && a.equals(b)
}
