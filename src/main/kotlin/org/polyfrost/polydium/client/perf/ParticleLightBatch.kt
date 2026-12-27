package org.polyfrost.polydium.client.perf

import net.minecraft.client.Minecraft
import net.minecraft.client.multiplayer.ClientLevel
import net.minecraft.client.particle.Particle
import org.polyfrost.polydium.mixin.client.perf.lambdynlights.ParticleLightSourceInvoker

import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.ForkJoinWorkerThread
import java.util.concurrent.atomic.AtomicBoolean

object ParticleLightBatch {
    private const val SLOTS = 128

    private val slots = Array(SLOTS) { ArrayList<Particle>() }

    private val overflow = ConcurrentLinkedQueue<Particle>()
    private val overflowScheduled = AtomicBoolean()

    @Volatile private var pending = false

    @JvmStatic fun defer(particle: Particle): Boolean {
        val worker = Thread.currentThread() as? ForkJoinWorkerThread
        if (worker != null && worker.poolIndex < SLOTS && isTickPool(worker.pool)) {
            slots[worker.poolIndex].add(particle)
            pending = true
            return true
        }

        val mc = Minecraft.getInstance()
        if (mc.isSameThread)
            return false

        overflow.add(particle)
        pending = true
        if (!overflowScheduled.getAndSet(true))
            mc.execute { drainOverflow() }
        return true
    }

    @JvmStatic private fun isTickPool(pool: ForkJoinPool): Boolean {
        //? if >= 1.21.10 {
        return ParticleTickOverlap.isTickPool(pool)
        //?} else {
        /*return pool === ForkJoinPool.commonPool()
        *///?}
    }

    @JvmStatic fun ticksSettled(): Boolean {
        //? if >= 1.21.10 {
        return !ParticleTickOverlap.pending()
        //?} else {
        /*return true
        *///?}
    }

    @JvmStatic fun drain() {
        if (!pending)
            return

        pending = false
        val level = Minecraft.getInstance().level

        for (slot in slots) {
            val size = slot.size

            if (size == 0)
                continue

            for (i in 0 until size)
                tick(slot[i], level)

            slot.clear()
        }

        drainOverflow()
    }

    @JvmStatic fun drainOverflow() {
        overflowScheduled.set(false)
        val level = Minecraft.getInstance().level
        while (true)
            tick(overflow.poll() ?: break, level)
    }

    @JvmStatic private fun tick(particle: Particle, level: ClientLevel?) {
        if (particle.level === level)
            ParticleLightSourceInvoker.`polydium$doTickParticle`(particle)
    }
}
