package org.polyfrost.polydium.client.perf

//? if sodium {
import net.caffeinemc.mods.sodium.client.world.PalettedContainerROExtension
import net.caffeinemc.mods.sodium.client.world.cloned.ChunkRenderContext
import net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSection
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.state.BlockState
import net.minecraft.world.level.chunk.PalettedContainerRO

import java.util.Arrays
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReferenceArray

object SectionStates {
    private val LIMIT = Math.max(0, Integer.getInteger("polydium.sharedStates", 1024))

    @JvmField val CACHE_SIZE: Int = Math.max(64, Integer.getInteger("polydium.sectionCache", 2048))

    private val KEPT = AtomicReferenceArray<Shared>(Math.max(1, LIMIT))
    private val NEXT = AtomicInteger()

    @JvmField internal val POOL = ConcurrentLinkedQueue<Array<BlockState?>>()

    interface Access {
        fun `polydium$states`(): Shared?

        fun `polydium$states`(states: Shared)
    }

    class Shared internal constructor(@JvmField internal val states: Array<BlockState?>) : AtomicInteger(1) {
        @Volatile private var retired = false

        override fun toByte(): Byte = this.get().toByte()

        override fun toShort(): Short = this.get().toShort()

        internal fun acquire(): Boolean {
            var refs = this.get()
            while (refs >= 0) {
                if (this.compareAndSet(refs, refs + 1)) {
                    if (!this.retired) {
                        return true
                    }
                    this.release()
                    return false
                }
                refs = this.get()
            }
            return false
        }

        fun release() {
            if (this.decrementAndGet() == 0 && this.retired) {
                this.reclaim()
            }
        }

        internal fun retire() {
            this.retired = true
            this.reclaim()
        }

        private fun reclaim() {
            if (this.compareAndSet(0, -1)) {
                POOL.offer(this.states)
            }
        }
    }

    private object Air {
        @JvmField val STATES: Array<BlockState?> = arrayOfNulls<BlockState>(4096)

        init {
            Arrays.fill(STATES, Blocks.AIR.defaultBlockState())
        }
    }

    @JvmStatic fun shared(section: ClonedChunkSection, context: ChunkRenderContext, held: Array<Shared?>, index: Int): Array<BlockState?>? {
        val data = section.blockData
        if (data == null) {
            return Air.STATES
        }
        if (LIMIT == 0 || section !is Access) {
            return null
        }

        var shared = section.`polydium$states`()
        if (shared != null && shared.acquire()) {
            held[index] = shared
            return shared.states
        }
        if (!section.position.equals(context.origin)) {
            return null
        }

        var states: Array<BlockState?>? = POOL.poll()
        if (states == null) {
            states = arrayOfNulls<BlockState>(4096)
        }
        PalettedContainerROExtension.of(data).`sodium$unpack`(states)
        shared = Shared(states)
        section.`polydium$states`(shared)
        val evicted = KEPT.getAndSet(Math.floorMod(NEXT.getAndIncrement(), KEPT.length()), shared)
        evicted?.retire()
        held[index] = shared
        return states
    }

    @JvmStatic fun release(held: Array<Shared?>) {
        for (i in held.indices) {
            val shared = held[i]
            if (shared != null) {
                held[i] = null
                shared.release()
            }
        }
    }
}
//?}
