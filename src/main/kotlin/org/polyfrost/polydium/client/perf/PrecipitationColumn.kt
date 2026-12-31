package org.polyfrost.polydium.client.perf

class PrecipitationColumn {
    private var biome: Any? = null
    private var seaLevel = 0
    private var low = UNKNOWN
    private var warm = UNKNOWN
    private var warmTop = Int.MIN_VALUE
    private var cold = UNKNOWN
    private var coldBottom = Int.MAX_VALUE

    fun get(biome: Any, seaLevel: Int, y: Int): Int {
        if (this.biome !== biome || this.seaLevel != seaLevel) {
            return UNKNOWN
        }
        if (y <= seaLevel + SNOW_LEVEL_OFFSET) {
            return this.low
        }
        if (y <= this.warmTop) {
            return this.warm
        }
        return if (y >= this.coldBottom) this.cold else UNKNOWN
    }

    fun put(biome: Any, seaLevel: Int, y: Int, value: Int, snow: Boolean) {
        if (this.biome !== biome || this.seaLevel != seaLevel) {
            this.biome = biome
            this.seaLevel = seaLevel
            this.warm = UNKNOWN.also { this.cold = it }
            this.low = this.warm
            this.warmTop = Int.MIN_VALUE
            this.coldBottom = Int.MAX_VALUE
        }
        if (y <= seaLevel + SNOW_LEVEL_OFFSET) {
            this.low = value
        } else if (snow) {
            this.cold = value
            this.coldBottom = Math.min(this.coldBottom, y)
        } else {
            this.warm = value
            this.warmTop = Math.max(this.warmTop, y)
        }
    }

    companion object {
        const val UNKNOWN = -1
        private const val SNOW_LEVEL_OFFSET = 17
    }
}

object PrecipitationColumns {
    @JvmStatic fun key(x: Int, z: Int): Long = (x.toLong() shl 32) or (z.toLong() and 0xFFFFFFFFL)

    @JvmStatic fun quart(block: Int): Int = (block - 2) shr 2

    @JvmStatic fun section(quartY: Int, minQuartY: Int, sections: Int): Int = Math.max(0, Math.min(quartY - minQuartY, sections * 4 - 1)) shr 2
}
