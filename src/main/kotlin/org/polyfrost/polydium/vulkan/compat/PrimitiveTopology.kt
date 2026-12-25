package org.polyfrost.polydium.vulkan.compat

enum class PrimitiveTopology(@JvmField val primitiveLength: Int, @JvmField val primitiveStride: Int, @JvmField val connectedPrimitives: Boolean) {
    LINES(2, 2, false),
    DEBUG_LINES(2, 2, false),
    DEBUG_LINE_STRIP(2, 1, true),
    POINTS(1, 1, false),
    TRIANGLES(3, 3, false),
    TRIANGLE_STRIP(3, 1, true),
    TRIANGLE_FAN(3, 1, true),
    QUADS(4, 4, false);

    fun indexCount(vertexCount: Int): Int {
        return when (this) {
            PrimitiveTopology.LINES, PrimitiveTopology.QUADS -> vertexCount / 4 * 6
            PrimitiveTopology.DEBUG_LINES, PrimitiveTopology.DEBUG_LINE_STRIP, PrimitiveTopology.POINTS, PrimitiveTopology.TRIANGLES, PrimitiveTopology.TRIANGLE_STRIP, PrimitiveTopology.TRIANGLE_FAN -> vertexCount
        }
    }
}
