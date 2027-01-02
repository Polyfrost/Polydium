package org.polyfrost.polydium.client.perf

import com.google.common.collect.EvictingQueue
import org.polyfrost.polydium.compat.GrowingEvictingQueue

import java.util.Queue
import java.util.concurrent.ThreadLocalRandom

object ParticleReservoir {
    @JvmStatic fun accepts(particles: Queue<*>): Boolean {
        val free = when (particles) {
            is EvictingQueue<*> -> particles.remainingCapacity()
            is GrowingEvictingQueue<*> -> particles.remainingCapacity()
            else -> return true
        }
        if (free == 0) {
            return false
        }
        val band = (particles.size + free) / 4
        if (free >= band) {
            return true
        }
        val fraction = free / band.toFloat()
        return ThreadLocalRandom.current().nextFloat() < fraction * fraction
    }
}
