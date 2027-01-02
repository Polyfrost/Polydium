package org.polyfrost.polydium.compat

import com.google.common.collect.ForwardingQueue

import java.util.ArrayDeque
import java.util.Queue

/** Drops the oldest element once full, like Guava's `EvictingQueue`, but grows on demand instead of allocating [maxSize] slots up front. */
class GrowingEvictingQueue<E : Any>(private val maxSize: Int) : ForwardingQueue<E>() {
    private val delegate = ArrayDeque<E>(minOf(maxSize, INITIAL_CAPACITY))

    override fun delegate(): Queue<E> = this.delegate

    fun remainingCapacity(): Int = this.maxSize - this.delegate.size

    override fun offer(element: E): Boolean = this.add(element)

    override fun add(element: E): Boolean {
        if (this.maxSize == 0) return true
        if (this.delegate.size >= this.maxSize) this.delegate.remove()
        return this.delegate.add(element)
    }

    override fun addAll(elements: Collection<E>): Boolean = this.standardAddAll(elements)

    companion object {
        /** Minecraft's own particle limit, which is also the size of its queues. */
        const val INITIAL_CAPACITY = 16384
    }
}
