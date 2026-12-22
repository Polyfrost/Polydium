package org.polyfrost.polydium.client.perf

//? if >= 1.21.10 {
import com.mojang.blaze3d.systems.RenderSystem
import net.minecraft.client.Camera
import net.minecraft.client.particle.QuadParticleGroup
import net.minecraft.client.particle.SingleQuadParticle
import net.minecraft.client.renderer.culling.Frustum
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.QuadParticleRenderState
//?} else {
/*import net.minecraft.client.renderer.state.QuadParticleRenderState
*///?}
import org.polyfrost.polydium.compat.IrisParticleIds
import org.polyfrost.polydium.compat.Mods
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin
import org.slf4j.LoggerFactory

import java.util.AbstractQueue
import java.util.Arrays
import java.util.concurrent.ForkJoinPool
import java.util.concurrent.ForkJoinWorkerThread

/**
 * Splits a particle group's extraction into slices for worker threads, then joins their render states in slice order.
 */
object ParticleParallelExtract {
    private const val MIN_PER_TASK = 1024
    private const val CHUNK = 512
    private const val MAX_CHUNKS = 32

    @JvmField val WORKERS: Int = Math.max(0, Math.min(Runtime.getRuntime().availableProcessors() - 2, 6))
    private var pool: ForkJoinPool? = null

    /**
     * Slices to cut this many particles into, the render thread's own included; below 2 extraction stays on the render thread.
     */
    @JvmStatic fun tasks(particles: Int): Int = Math.min(particles / MIN_PER_TASK, WORKERS + 1)

    @JvmStatic fun chunks(particles: Int): Int = Math.max(2, Math.min(particles / CHUNK, MAX_CHUNKS))

    private const val JOINS = "org.polyfrost.polydium.mixin.client.perf.MixinParticleExtractJoin"

    // Overlap needs none of the join mixins switched off (-Dpolydium.disable) or standing down. AsyncParticles handles failures inside
    // the extraction call, so no worker may still be running after it.
    private val MAY_OVERLAP = !Mods.loaded("asyncparticles") && arrayOf(JOINS, "${JOINS}Engine", "${JOINS}Group")
        .none { PolydiumMixinPlugin.isDisabled(it) || PolydiumMixinPlugin.standsDown(it) }

    // A job whose workers may still be extracting. Render thread only.
    private var pending: Job? = null

    // The submit, dispatch, tick, level change and clear joins each have to be seen running on the render thread before
    // any job is left running. All but the submit join are optional injections, so a missing one only keeps overlap off.
    // Entering a world runs the level change and clear joins, before there are particles to extract.
    private val SEEN = ParticleExtractJoins()

    /**
     * Whether a job may be left running past extraction: only once every join is known to be in place.
     */
    @JvmStatic fun mayOverlap(): Boolean {
        //? if >= 26.1 && < 26.2 {
        /*// Here a shader pack makes Iris cull the terrain again before the submit, and the workers ask Sodium what is visible
        if (IrisShaders.packInUse())
            return false
        *///?}
        return MAY_OVERLAP && SEEN.allSeen()
    }

    @JvmStatic fun leavePending(job: Job) {
        pending = job
    }

    /**
     * Called where the particles' render state is about to be read, or the particles are about to change: finishes and
     * appends a job left running. Like [finishPending], a call from another thread does nothing and doesn't count.
     */
    @JvmStatic fun joining(join: ParticleExtractJoins.Join) {
        if (RenderSystem.isOnRenderThread()) {
            SEEN.seen(join)
            finishPending()
        }
    }

    /**
     * Like [joining], where the level changes: its particles go away, so a job that failed must not stop that. One
     * can still be left here after a frame ran out of memory, when the game disconnects without another level frame.
     */
    @JvmStatic fun joiningToDrop(join: ParticleExtractJoins.Join) {
        try {
            joining(join)
        } catch (t: Throwable) {
            LoggerFactory.getLogger("polydium/perf").warn("Dropped a failed particle extraction at a level change", t)
        }
    }

    /**
     * Called before the engine extracts each group. A group from outside the game might read what a running job reads or
     * writes, so the job is finished first; vanilla's other groups (item pickups, the elder guardian) build states of their own.
     */
    @JvmStatic fun dispatching(group: Any) {
        if (RenderSystem.isOnRenderThread()) {
            SEEN.seen(ParticleExtractJoins.Join.DISPATCH)
        }
        if (pending != null && !VANILLA.get(group.javaClass)) {
            finishPending()
        }
    }

    /**
     * Finishes a job left running, if any. Only the render thread owns it; a call from elsewhere does nothing.
     */
    @JvmStatic fun finishPending() {
        val job = pending
        if (job != null && RenderSystem.isOnRenderThread()) {
            pending = null
            job.finish()
        }
    }

    /**
     * Extracts shadow groups into their own states, then appends those to the real group's state in slice order.
     */
    class Job(
        private val shadows: Array<QuadParticleGroup>,
        private val states: Array<QuadParticleRenderState>,
        private val chunks: Int,
        private val into: QuadParticleRenderState,
        private val frustum: Frustum,
        private val camera: Camera,
        private val partialTick: Float,
        private val snapshot: Array<Any?>,
        private val snapshotSize: Int,
    ) : ParticleExtractJob(chunks) {
        override fun extract(chunk: Int) {
            this.shadows[chunk].extractRenderState(this.frustum, this.camera, this.partialTick)
        }

        override fun append(chunk: Int) {
            ParticleParallelExtract.append(this.states[chunk], this.into)
        }

        override fun discard() {
            this.into.clear()
        }

        override fun cleanup() {
            for (t in 0 until this.chunks) {
                this.shadows[t].particles.clear()
                this.states[t].clear()
            }
            Arrays.fill(this.snapshot, 0, this.snapshotSize, null) // don't keep dead particles reachable
        }
    }

    /**
     * A shadow group's particles as a range of the real group's particles, copied once into an array: handing each shadow
     * its share costs one bulk copy instead of an add per particle. Read-only; clear empties it.
     */
    class Slice<E : Any> : AbstractQueue<E>() {
        private var items = NONE
        private var from = 0
        private var to = 0

        fun set(items: Array<Any?>, from: Int, to: Int) {
            this.items = items
            this.from = from
            this.to = to
        }

        override fun iterator(): MutableIterator<E> = SliceIterator(this.items, this.from, this.to)

        override val size: Int
            get() = this.to - this.from

        override fun clear() {
            this.items = NONE
            this.from = 0
            this.to = 0
        }

        override fun offer(e: E): Boolean = throw UnsupportedOperationException()

        override fun poll(): E = throw UnsupportedOperationException()

        override fun peek(): E? = if (this.from < this.to) this.items[this.from].uncheckedCast<E>() else null
    }

    @JvmField internal val NONE = arrayOfNulls<Any>(0)

    private class SliceIterator<E : Any>(private val items: Array<Any?>, private var at: Int, private val end: Int) : MutableIterator<E> {
        override fun hasNext(): Boolean = this.at < this.end

        override fun next(): E {
            if (this.at >= this.end) throw NoSuchElementException()
            return this.items[this.at++].uncheckedCast()
        }

        override fun remove() = throw UnsupportedOperationException()
    }

    /**
     * Whether every particle is a vanilla class. A mod's particle may override extract or the methods it calls with code
     * that shares scratch state or needs the render thread, so groups holding one stay on the render thread.
     */
    @JvmStatic fun vanillaOnly(particles: Iterable<Any>): Boolean {
        var last: Class<*>? = null
        for (particle in particles) {
            val type = particle.javaClass
            if (type !== last) {
                if (!VANILLA.get(type))
                    return false
                last = type
            }
        }
        return true
    }

    private val VANILLA: ClassValue<Boolean> = object : ClassValue<Boolean>() {
        override fun computeValue(type: Class<*>): Boolean = type.name.startsWith("net.minecraft.")
    }

    @JvmStatic fun pool(): ForkJoinPool {
        var p: ForkJoinPool? = pool
        if (p == null)
            {
                p = ForkJoinPool(WORKERS, ::Worker, null, false)
                pool = p
            }
        return p
    }

    class Worker internal constructor(pool: ForkJoinPool) : ForkJoinWorkerThread(null, pool, true) {
        @JvmField var irisParticleId = 0

        init {
            name = "Polydium Particle Extract $poolIndex"
        }
    }

    /**
     * Appends every particle of `from` to `into`, layer by layer. Only each layer's first particle goes through
     * `add`; the rest are copied in bulk, so a mod hooking `QuadParticleRenderState.add` sees one call per
     * layer and slice.
     */
    @JvmStatic fun append(from: QuadParticleRenderState, into: QuadParticleRenderState) {
        val intoLayers = into.particles
        var added = 0
        for (layer in from.particles.entries) {
            val src = layer.value
            val n = src.currentParticleIndex
            if (n == 0)
                continue
            val f = src.floatValues
            val i = src.intValues
            // The first particle goes through add(), which creates the layer's storage the vanilla way.
            into.add(layer.key, f[0], f[1], f[2], f[3], f[4], f[5], f[6], f[7], f[8], f[9], f[10], f[11], i[0], i[1])
            val dst = intoLayers[layer.key] ?: throw IllegalStateException("add() did not create the layer's storage")
            val at = dst.currentParticleIndex
            val total = at + n - 1
            while (total > dst.capacity)
                dst.grow()
            System.arraycopy(f, 12, dst.floatValues, at * 12, (n - 1) * 12)
            System.arraycopy(i, 2, dst.intValues, at * 2, (n - 1) * 2)
            IrisParticleIds.copy(src, dst, at - 1, n)
            dst.currentParticleIndex = total
            added += n - 1
        }
        into.particleCount += added
    }
}
//?}
