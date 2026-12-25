package org.polyfrost.polydium.client.perf

import java.util.Arrays
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil

object NearestPlaneOrder {
    const val STRIDE = 20
    private const val VERTICES_PER_QUAD = 4
    private const val QUAD_SIZE = STRIDE * VERTICES_PER_QUAD
    private const val AXES = 3
    private const val STEPS_PER_PLANE = 32

    private val ORDER = ThreadLocal.withInitial { Array(1) { LongArray(0) } }
    private val DESTINATIONS = ThreadLocal.withInitial { Array(1) { IntArray(0) } }

    @JvmStatic fun sort(base: Long, quads: Int, facing: Int) {
        if (quads < 2)
            return

        val orderHolder = ORDER.get()
        val destinationHolder = DESTINATIONS.get()

        if (orderHolder[0].size < quads) {
            orderHolder[0] = LongArray(quads)
            destinationHolder[0] = IntArray(quads)
        }

        val order = orderHolder[0]
        val destinations = destinationHolder[0]
        val axis = facing % AXES
        val positive = facing < AXES
        var sorted = true

        for (quad in 0 until quads) {
            val first = base + quad.toLong() * QUAD_SIZE
            var plane = Int.MAX_VALUE

            for (vertex in 0 until VERTICES_PER_QUAD) {
                val value = coordinate(first + vertex.toLong() * STRIDE, axis)
                plane = Math.min(plane, if (positive) value else -value)
            }

            order[quad] = ((-Math.floorDiv(plane + STEPS_PER_PLANE / 2, STEPS_PER_PLANE)).toLong() shl 32) or quad.toLong()
            sorted = sorted and (quad == 0 || order[quad - 1] < order[quad])
        }

        if (sorted)
            return

        Arrays.sort(order, 0, quads)

        for (position in 0 until quads)
            destinations[order[position].toInt()] = position

        permute(base, QUAD_SIZE, destinations, quads)
    }

    @JvmStatic internal fun coordinate(vertex: Long, axis: Int): Int {
        val shift = axis * 10
        return (((MemoryUtil.memGetInt(vertex) ushr shift) and 0x3FF) shl 10) or ((MemoryUtil.memGetInt(vertex + 4) ushr shift) and 0x3FF)
    }

    @JvmStatic private fun permute(base: Long, quadSize: Int, destinations: IntArray, count: Int) {
        val stack = MemoryStack.stackPush()
        try {
            var carried = stack.nmalloc(quadSize)
            var displaced = stack.nmalloc(quadSize)

            for (start in 0 until count) {
                if (destinations[start] == start)
                    continue

                MemoryUtil.memCopy(base + start.toLong() * quadSize, carried, quadSize.toLong())

                var current = start

                do {
                    val target = destinations[current]
                    val address = base + target.toLong() * quadSize

                    destinations[current] = current

                    if (target != start)
                        MemoryUtil.memCopy(address, displaced, quadSize.toLong())

                    MemoryUtil.memCopy(carried, address, quadSize.toLong())

                    val swap = carried

                    carried = displaced
                    displaced = swap
                    current = target
                } while (current != start)
            }
        } finally {
            stack.close()
        }
    }
}
