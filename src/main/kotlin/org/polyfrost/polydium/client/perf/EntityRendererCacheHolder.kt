package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation

interface EntityRendererCacheHolder {
    fun `polydium$getRendererCache`(): Entry? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setRendererCache`(entry: Entry?) {
        throw UnsupportedOperationException()
    }

    @JvmRecord data class Entry(val source: Map<*, *>, val renderer: Any)
}

object EntityRendererCache {
    @JvmStatic fun lookup(owner: Any, source: Map<*, *>, key: Any, original: Operation<Any>): Any {
        val holder = owner.uncheckedCast<EntityRendererCacheHolder>()
        val entry = holder.`polydium$getRendererCache`()
        if (entry != null && entry.source === source) {
            return entry.renderer
        }
        val renderer = original.call(source, key)
        if (renderer != null) {
            holder.`polydium$setRendererCache`(EntityRendererCacheHolder.Entry(source, renderer))
        }
        return renderer
    }
}
//?}
