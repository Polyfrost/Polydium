package org.polyfrost.polydium.client.perf

import java.util.Arrays

object QuadSort {
    private const val RADIX_THRESHOLD = 80

    private val PREVIOUS = ArrayList<IntArray>()
    private var frame = -1L
    private var next = 0
    private var slot = 0
    private var sharedKeys = IntArray(0)
    private const val MAX_SCRATCH = 4096
    private val SCRATCH = ThreadLocal.withInitial { LongArray(64) }

    @JvmStatic fun sortSmall(perm: IntArray, keys: IntArray) {
        val length = perm.size
        val packed = scratch(length)
        for (i in 0 until length) {
            val index = perm[i]
            packed[i] = (keys[index].toLong() shl 32) or (index.toLong() and 0xFFFFFFFFL)
        }
        Arrays.sort(packed, 0, length)
        for (i in 0 until length) {
            perm[i] = packed[i].toInt()
        }
    }

    @JvmStatic private fun scratch(length: Int): LongArray {
        if (length > MAX_SCRATCH) {
            return LongArray(length)
        }
        var packed = SCRATCH.get()
        if (packed.size < length) {
            packed = LongArray(Math.min(MAX_SCRATCH, Math.max(length, packed.size shl 1)))
            SCRATCH.set(packed)
        }
        return packed
    }

    @JvmStatic fun reuse(currentFrame: Long, perm: IntArray, keys: IntArray): Boolean {
        val length = perm.size
        val order = if (keys.size == length) reuseShared(currentFrame, keys, length) else advance(currentFrame)
        if (order == null) {
            return false
        }
        System.arraycopy(order, 0, perm, 0, length)
        return true
    }

    @JvmStatic fun keys(length: Int): IntArray {
        if (sharedKeys.size < length) {
            sharedKeys = IntArray(length)
        }
        return sharedKeys
    }

    @JvmStatic fun reuseShared(currentFrame: Long, keys: IntArray, length: Int): IntArray? {
        advance(currentFrame)
        if (slot >= PREVIOUS.size) {
            return null
        }
        val order = PREVIOUS[slot]
        if (order.size != length) {
            return null
        }
        val signed = length <= RADIX_THRESHOLD
        for (i in 1 until length) {
            val before = order[i - 1]
            val after = order[i]
            val a = keys[before]
            val b = keys[after]
            val comparison = if (signed) Integer.compare(a, b) else Integer.compareUnsigned(a, b)
            if (comparison > 0 || (comparison == 0 && before > after)) {
                return null
            }
        }
        return order
    }

    @JvmStatic private fun advance(currentFrame: Long): IntArray? {
        if (currentFrame != frame) {
            frame = currentFrame
            next = 0
        }
        slot = next++
        return null
    }

    @JvmStatic fun rememberOwned(perm: IntArray) {
        if (slot < PREVIOUS.size) {
            PREVIOUS.set(slot, perm)
        } else if (slot == PREVIOUS.size) {
            PREVIOUS.add(perm)
        }
    }

    @JvmStatic fun remember(perm: IntArray) {
        if (slot < PREVIOUS.size) {
            val order = PREVIOUS[slot]
            if (order.size == perm.size) {
                System.arraycopy(perm, 0, order, 0, perm.size)
            } else {
                PREVIOUS.set(slot, perm.clone())
            }
        } else if (slot == PREVIOUS.size) {
            PREVIOUS.add(perm.clone())
        }
    }
}
