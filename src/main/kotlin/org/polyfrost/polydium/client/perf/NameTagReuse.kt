package org.polyfrost.polydium.client.perf

import net.minecraft.client.gui.Font
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.ComponentContents
import net.minecraft.network.chat.MutableComponent
import net.minecraft.network.chat.contents.PlainTextContents
import net.minecraft.network.chat.contents.TranslatableContents

import java.util.IdentityHashMap

interface NameTagMemo {
    fun `polydium$reuseNameTag`(nameTag: Component?): Component? {
        throw UnsupportedOperationException()
    }

    fun `polydium$reuseScoreText`(scoreText: Component?): Component? {
        throw UnsupportedOperationException()
    }
}

object NameTagReuse {
    const val NO_WIDTH = Int.MIN_VALUE
    private const val LIMIT = 4096
    private const val UNUSED_FRAMES = 200L

    private val WIDTHS = IdentityHashMap<MutableComponent, Width>()
    private var generation = 0
    private var lastEviction = 0L

    @JvmStatic fun matches(remembered: Component?, fresh: Component?): Boolean = remembered != null && remembered.equals(fresh)

    @JvmStatic fun remembered(fresh: Component?): Component? = if (fresh != null && isStatic(fresh)) snapshot(fresh) else null

    @JvmStatic private fun snapshot(component: Component): MutableComponent {
        var contents = component.contents
        val translatable = contents as? TranslatableContents
        if (translatable != null) {
            val args = translatable.args.clone()
            for (i in args.indices) {
                val nested = args[i] as? Component
                if (nested != null) {
                    args[i] = snapshot(nested)
                }
            }
            contents = TranslatableContents(translatable.key, translatable.fallback, args)
        }
        val copy = MutableComponent.create(contents).setStyle(component.style)
        for (sibling in component.siblings) {
            copy.append(snapshot(sibling))
        }
        return copy
    }

    @JvmStatic fun isStatic(component: Component): Boolean {
        val contents = component.contents
        if (contents is TranslatableContents) {
            for (argument in contents.args) {
                if (argument is Component && !isStatic(argument)) {
                    return false
                }
            }
        } else if (contents !is PlainTextContents) {
            return false
        }
        for (sibling in component.siblings) {
            if (!isStatic(sibling)) {
                return false
            }
        }
        return true
    }

    @JvmStatic fun width(font: Font, component: MutableComponent): Int {
        val frame = PerfClock.frame
        val current = FontGeneration.get()
        if (current != generation) {
            WIDTHS.clear()
            generation = current
        }
        if (frame - lastEviction >= UNUSED_FRAMES) {
            lastEviction = frame
            WIDTHS.values.removeIf { width -> frame - width.frame > UNUSED_FRAMES }
        }
        val cached = WIDTHS[component]
        if (cached == null || cached.font !== font) {
            return NO_WIDTH
        }
        cached.frame = frame
        return cached.width
    }

    @JvmStatic fun putWidth(font: Font, component: MutableComponent, width: Int) {
        if (WIDTHS.size >= LIMIT) {
            WIDTHS.clear()
        }
        WIDTHS.put(component, Width(font, width, PerfClock.frame))
    }

    private class Width(@JvmField val font: Font, @JvmField val width: Int, @JvmField var frame: Long)
}
