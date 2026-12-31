package org.polyfrost.polydium.client.perf

import java.util.concurrent.ConcurrentHashMap

object CutoutTypeCache {
    private val TYPES = ConcurrentHashMap<Any, Any>()
    private var generation = FontGeneration.get()

    @JvmStatic fun get(texture: Any): Any? {
        val current = FontGeneration.get()
        if (current != generation) {
            generation = current
            TYPES.clear()
        }
        return TYPES[texture]
    }

    @JvmStatic fun put(texture: Any, type: Any) {
        TYPES.put(texture, type)
    }

    @JvmStatic fun clear() {
        TYPES.clear()
    }
}
