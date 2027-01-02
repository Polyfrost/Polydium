package org.polyfrost.polydium.client.perf

import com.google.common.collect.EvictingQueue
import org.polyfrost.polydium.compat.GrowingEvictingQueue

import java.util.ArrayDeque
import java.util.NoSuchElementException
import java.util.Queue

class CyclingParticleIterator<P> private constructor(private val queue: Queue<P>) : MutableIterator<P> {
    private var remaining = queue.size
    private var current: P? = null

    override fun hasNext(): Boolean {
        this.requeue()
        return this.remaining > 0
    }

    override fun next(): P {
        this.requeue()
        if (this.remaining <= 0)
            throw NoSuchElementException()
        this.remaining--
        val next = this.queue.remove()
        this.current = next
        return next
    }

    override fun remove() {
        if (this.current == null)
            error("next() was not called since the last remove()")
        this.current = null
    }

    private fun requeue() {
        val current = this.current
        if (current != null) {
            this.queue.add(current)
            this.current = null
        }
    }

    companion object {

        @Suppress("UNCHECKED_CAST") // the instanceof checks guarantee a queue of the same particles
        @JvmStatic fun <P> of(particles: Iterable<P>): MutableIterator<P>? = if (particles is ArrayDeque<*> || particles is EvictingQueue<*> || particles is GrowingEvictingQueue<*>) CyclingParticleIterator(particles as Queue<P>) else null
    }
}
