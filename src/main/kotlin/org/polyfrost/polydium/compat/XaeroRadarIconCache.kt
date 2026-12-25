package org.polyfrost.polydium.compat

import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap
import org.polyfrost.polydium.client.PolydiumToggles

class XaeroRadarIconCache {
    private val icons = Int2ObjectOpenHashMap<Any>()
    private var refreshAt = 0L

    fun get(entityId: Int): Any? {
        if (!PolydiumToggles.xaeroRadarIconCache) return null
        val now = System.nanoTime()
        if (now - refreshAt >= 0) {
            icons.clear()
            refreshAt = now + REFRESH_NANOS
        }
        return icons[entityId]
    }

    fun put(entityId: Int, icon: Any?) {
        if (icon != null && PolydiumToggles.xaeroRadarIconCache) icons.put(entityId, icon)
    }

    fun clear() {
        icons.clear()
    }

    companion object {
        private const val REFRESH_NANOS = 1_000_000_000L
    }
}
