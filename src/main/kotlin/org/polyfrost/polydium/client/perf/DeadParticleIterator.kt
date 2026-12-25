package org.polyfrost.polydium.client.perf

import net.minecraft.client.particle.Particle

import java.util.ArrayDeque
import java.util.NoSuchElementException

class DeadParticleIterator<P> private constructor(private val dead: List<P>) : MutableIterator<P> {
    private var next = 0

    override fun hasNext(): Boolean = this.next < this.dead.size

    override fun next(): P {
        if (this.next >= this.dead.size)
            throw NoSuchElementException()
        return this.dead[this.next++]
    }

    override fun remove() {
    }

    companion object {
        @JvmStatic fun <P> of(particles: Iterable<P>): Iterator<P>? {
            if (particles !is ArrayDeque<P>)
                return null
            val dead = ArrayList<P>()
            particles.removeIf { p -> p is Particle && !p.isAlive && dead.add(p) }
            return DeadParticleIterator(dead)
        }
    }
}
