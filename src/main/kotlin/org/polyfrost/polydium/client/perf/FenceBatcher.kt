package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.commands.GpuFence
import com.mojang.blaze3d.systems.RenderSystem
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import java.util.function.Supplier
import org.lwjgl.opengl.GL11

object FenceBatcher {
    @JvmField internal var factory: Supplier<GpuFence> = Supplier { RenderSystem.getDevice().createCommandEncoder().createFence() }
    @JvmField internal var glFlush: Runnable = Runnable { GL11.glFlush() }

    private val owners = ReferenceOpenHashSet<Any>()
    private var pending: Batch? = null
    @JvmField internal var epoch = 0

    @JvmStatic fun defer(owner: Any): GpuFence {
        if (!owners.add(owner)) {
            flush()
            owners.add(owner)
        }
        val batch = pending ?: Batch().also { pending = it }
        batch.refs++
        return Handle(batch)
    }

    @JvmStatic fun swapped() {
        epoch++
    }

    @JvmStatic fun flush() {
        owners.clear()
        val batch = pending
        if (batch == null) {
            return
        }
        pending = null
        if (batch.refs > 0) {
            batch.fence = factory.get()
            batch.epoch = epoch
        }
    }

    private class Batch {
        @JvmField var fence: GpuFence? = null
        @JvmField var refs = 0
        @JvmField var epoch = 0
        @JvmField var signaled = false
    }

    private class Handle(private var batch: Batch?) : GpuFence {
        override fun awaitCompletion(timeout: Long): Boolean {
            val b = batch ?: throw IllegalStateException("The fence is closed")
            if (b.signaled) {
                return true
            }
            if (b.fence == null) {
                flush()
            }
            if (b.epoch == epoch) {
                // the fence is still queued, and drivers like Intel's and Apple's never signal it before a flush
                glFlush.run()
                epoch++
            }
            b.signaled = b.fence?.awaitCompletion(timeout) == true
        return b.signaled
        }

        override fun close() {
            val b = batch
            if (b == null) {
                return
            }
            batch = null
            if (--b.refs == 0) {
                b.fence?.close()
            }
        }
    }
}
*///?}
