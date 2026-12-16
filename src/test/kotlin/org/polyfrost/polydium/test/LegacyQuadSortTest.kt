package org.polyfrost.polydium.test

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Test
import org.polyfrost.polydium.client.perf.LegacyQuadSort
import java.util.Random

class LegacyQuadSortTest {
    private fun sodiumMergeSort(keys: FloatArray): IntArray {
        val perm = IntArray(keys.size) { it }
        mergeSort(perm, keys, 0, perm.size, null)
        return perm
    }

    private fun fcmpg(a: Float, b: Float): Int = if (a < b) -1 else if (a == b) 0 else 1

    private fun mergeSort(a: IntArray, keys: FloatArray, from: Int, to: Int, source: IntArray?) {
        val length = to - from
        if (length < 16) {
            insertionSort(a, from, to, keys)
            return
        }
        val src = source ?: a.clone()
        val mid = (from + to) ushr 1
        mergeSort(src, keys, from, mid, a)
        mergeSort(src, keys, mid, to, a)
        if (fcmpg(keys[src[mid]], keys[src[mid - 1]]) <= 0) {
            System.arraycopy(src, from, a, from, length)
            return
        }
        var i = from
        var p = from
        var q = mid
        while (i < to) {
            if (q >= to || p < mid && fcmpg(keys[src[q]], keys[src[p]]) <= 0) a[i] = src[p++] else a[i] = src[q++]
            i++
        }
    }

    private fun insertionSort(a: IntArray, from: Int, to: Int, keys: FloatArray) {
        var i = from
        while (++i < to) {
            val value = a[i]
            var j = i
            var previous = a[j - 1]
            while (fcmpg(keys[previous], keys[value]) < 0) {
                a[j] = previous
                if (from == j - 1) {
                    j--
                    break
                }
                previous = a[--j - 1]
            }
            a[j] = value
        }
    }

    private fun legacyOrder(keys: FloatArray): IntArray =
        LegacyQuadSort.order(IntArray(keys.size) { LegacyQuadSort.descendingKey(keys[it]) }, keys.size)

    @Test
    fun `matches Sodium 0_6_13 merge sort order`() {
        val random = Random(7L)
        for (length in intArrayOf(0, 1, 2, 15, 16, 17, 80, 81, 300, 5000)) {
            repeat(20) {
                val keys = FloatArray(length) {
                    when (random.nextInt(6)) {
                        0 -> 0.0F
                        1 -> -0.0F
                        2 -> random.nextInt(4).toFloat()
                        else -> random.nextFloat() * 1000.0F
                    }
                }
                assertArrayEquals(sodiumMergeSort(keys), legacyOrder(keys), "length $length")
            }
        }
    }

    @Test
    fun `farthest comes first`() {
        assertArrayEquals(intArrayOf(1, 2, 0, 3), legacyOrder(floatArrayOf(1.0F, 9.0F, 4.0F, 1.0F)))
    }
}
