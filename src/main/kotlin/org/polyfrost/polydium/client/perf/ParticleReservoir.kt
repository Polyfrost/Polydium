package org.polyfrost.polydium.client.perf

import com.google.common.collect.EvictingQueue

import java.util.Queue
import java.util.concurrent.ThreadLocalRandom

object ParticleReservoir {
    @JvmStatic fun accepts(particles: Queue<*>): Boolean {
        if (particles !is EvictingQueue<*>) {
            return true
        }
        val free = particles.remainingCapacity()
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
