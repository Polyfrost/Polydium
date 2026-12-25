package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType
//?}

import java.util.Collections
import java.util.Comparator
import java.util.function.Predicate

object BatchOrder {
    //? if >= 26.4 {
    // RenderType keeps its pipeline private; the provider returns the same cached instance for a null stage.
    @JvmField val BY_PIPELINE: Comparator<Any> = Comparator.comparingInt { entry -> System.identityHashCode(entry.uncheckedCast<Map.Entry<*, *>>().key.uncheckedCast<RenderType>().state.pipelineProvider.apply(null)) }
    //?} else if >= 1.21.10 {
    /*@JvmField val BY_PIPELINE: Comparator<Any> = Comparator.comparingInt { entry -> System.identityHashCode(entry.uncheckedCast<Map.Entry<*, *>>().key.uncheckedCast<RenderType>().pipeline()) }
    *///?}

    //? if >= 26.2 {
    @JvmField val OPAQUE: Predicate<Any> =
        Predicate { entry ->
            val type = entry.uncheckedCast<Map.Entry<*, *>>().key
            type is RenderType && !type.hasBlending()
        }
    //?}

    @JvmStatic fun <T> sortRuns(items: MutableList<T>, sortable: Predicate<in T>, order: Comparator<in T>) {
        val size = items.size
        var start = 0
        while (start < size) {
            if (!sortable.test(items[start]))
                { start++; continue }

            var end = start + 1
            while (end < size && sortable.test(items[end]))
                end++

            if (end - start > 1)
                Collections.sort(items.subList(start, end), order)

            start = end
            start++
        }
    }
}
