package org.polyfrost.polydium.client.perf

import java.util.Arrays

class SodiumRegionPassCache {
    private var mapA: Map<*, *>? = null
    private var mapB: Map<*, *>? = null
    private val slotsA = arrayOfNulls<Any>(PASSES)
    private val slotsB = arrayOfNulls<Any>(PASSES)

    fun slotsFor(map: Map<*, *>): Array<Any?> {
        if (map === this.mapA) {
            return this.slotsA
        }
        if (map === this.mapB) {
            return this.slotsB
        }
        if (this.mapA == null) {
            this.mapA = map
            return this.slotsA
        }
        if (this.mapB == null) {
            this.mapB = map
            return this.slotsB
        }
        this.clear()
        this.mapA = map
        return this.slotsA
    }

    fun clear() {
        this.mapA = null
        this.mapB = null
        Arrays.fill(this.slotsA, null)
        Arrays.fill(this.slotsB, null)
    }

    companion object {
        const val PASSES = 3
    }
}
