package org.polyfrost.polydium.client.perf

import java.util.ArrayDeque
import java.util.Arrays

object SodiumCullTreePool {
    private const val TREE_LONGS = 4096
    private const val MAX_POOLED = 64
    private val COLLECTING = ThreadLocal<ArrayList<LongArray>>()
    private val FREE = ArrayDeque<LongArray>()

    fun interface Owner {
        fun `polydium$treeArrays`(): ArrayList<LongArray>
    }

    @JvmStatic fun begin(owned: ArrayList<LongArray>) {
        COLLECTING.set(owned)
    }

    @JvmStatic fun end() {
        COLLECTING.remove()
    }

    @JvmStatic fun collecting(): Boolean = COLLECTING.get() != null

    @JvmStatic fun take(): LongArray {
        var array: LongArray? = synchronized(FREE) { FREE.pollLast() }
        if (array == null) {
            array = LongArray(TREE_LONGS)
        } else {
            Arrays.fill(array, 0L)
        }
        COLLECTING.get().add(array)
        return array
    }

    @JvmStatic fun release(arrays: ArrayList<LongArray>) {
        synchronized(FREE) {
            var i = 0
            val n = Math.min(arrays.size, MAX_POOLED - FREE.size)
            while (i < n) {
                FREE.addLast(arrays[i])
                i++
            }
        }
        arrays.clear()
    }
}
