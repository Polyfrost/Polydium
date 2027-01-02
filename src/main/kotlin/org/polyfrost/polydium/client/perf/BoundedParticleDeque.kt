package org.polyfrost.polydium.client.perf

import java.util.ArrayDeque

/**
 * Drops the oldest particle at [limit] like Guava's `EvictingQueue`, which allocates a slot for every particle up to its limit when it is created.
 */
class BoundedParticleDeque<P : Any>(private val limit: Int) : ArrayDeque<P>(minOf(limit, START_SIZE)) {
    // ArrayDeque's add, offer and addAll all end up here
    override fun addLast(particle: P) {
        if (size >= limit)
            pollFirst()
        super.addLast(particle)
    }

    fun remainingCapacity(): Int = limit - size

    companion object {
        const val START_SIZE = 16384
    }
}
