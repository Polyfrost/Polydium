package org.polyfrost.polydium.client.perf

//? if >= 1.21.1 {
import net.minecraft.world.level.material.MapColor

object MapColorTable {
    private val COLORS = IntArray(256)

    init {
        for (packedId in 0 until 256) {
            COLORS[packedId] = MapColor.getColorFromPackedId(packedId)
        }
    }

    @JvmStatic fun get(packedId: Int): Int = COLORS[packedId and 0xFF]
}
//?}
