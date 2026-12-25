package org.polyfrost.polydium.client.perf

object LegacyQuadSort {
    @JvmStatic fun descendingKey(key: Float): Int {
        val bits = (key + 0.0F).toRawBits()
        return (bits xor ((bits shr 31) and Int.MAX_VALUE)).inv()
    }

    @JvmStatic fun order(keys: IntArray, length: Int): IntArray {
        val perm = IntArray(length)
        for (index in 0 until length) {
            perm[index] = index
        }
        QuadSort.sortSmall(perm, keys)
        return perm
    }
}
