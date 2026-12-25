package org.polyfrost.polydium.compat

import net.minecraft.world.level.chunk.DataLayer

object BobbyLightTaint {
    @JvmStatic fun applyDelta(original: DataLayer, delta: Int): DataLayer {
        if (original.isDefinitelyHomogenous)
            return DataLayer(clamp(original.get(0, 0, 0) + delta))

        val lookup = ByteArray(256)
        for (i in 0 until 256)
            lookup[i] = ((clamp((i shr 4) + delta) shl 4) or clamp((i and 15) + delta)).toByte()

        val source = original.data
        val result = ByteArray(source.size)
        for (i in source.indices)
            result[i] = lookup[source[i].toInt() and 0xFF]
        return DataLayer(result)
    }

    private fun clamp(light: Int): Int = Math.min(Math.max(light, 0), 15)
}
