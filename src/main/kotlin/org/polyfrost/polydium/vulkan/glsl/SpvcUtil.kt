package org.polyfrost.polydium.vulkan.glsl

internal object SpvcUtil {
    @JvmStatic fun imageDimensionToString(dimension: Int): String {
        return when (dimension) {
            0 -> "1D"
            1 -> "2D"
            2 -> "3D"
            3 -> "Cube"
            4 -> "Rect"
            5 -> "Buffer"
            6 -> "SubpassData"
            else -> "0x${Integer.toHexString(dimension)}"
        }
    }
}
