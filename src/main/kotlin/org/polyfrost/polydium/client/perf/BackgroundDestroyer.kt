package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.Destroyable
import com.mojang.renderpearl.backend.vulkan.DestructionQueue
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTexture
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView
//?} else {
/*import org.polyfrost.polydium.vulkan.Destroyable
import org.polyfrost.polydium.vulkan.DestructionQueue
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer
import org.polyfrost.polydium.vulkan.VulkanGpuTexture
import org.polyfrost.polydium.vulkan.VulkanGpuTextureView
*///?}

import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class BackgroundDestroyer(private val vanilla: DestructionQueue.Destroyer<Destroyable>) : DestructionQueue.Destroyer<Destroyable> {
    private var batch: MutableList<Destroyable>? = null

    override fun begin(count: Int) {
        if (pending.isCompletedExceptionally) {
            pending.join()
        }
        this.vanilla.begin(count)
    }

    override fun destroy(destroyable: Destroyable) {
        if (destroyable is VulkanGpuBuffer.Direct || destroyable is VulkanGpuTexture || destroyable is VulkanGpuTextureView) {
            val batch = this.batch ?: ArrayList<Destroyable>().also { this.batch = it }
            batch.add(destroyable)
            return
        }
        this.vanilla.destroy(destroyable)
    }

    override fun end() {
        this.vanilla.end()
        val destroyables = this.batch
        if (destroyables != null) {
            this.batch = null
            val vanilla = this.vanilla
            pending = pending.thenRunAsync({ destroyables.forEach(vanilla::destroy) }, EXECUTOR)
        }
    }

    companion object {
        private val EXECUTOR = Executors.newSingleThreadExecutor { task ->
            val thread = Thread(task, "Polydium GPU destroyer")
            thread.setDaemon(true)
            thread
        }

        @Volatile private var pending: CompletableFuture<Void?> = CompletableFuture.completedFuture(null)

        @JvmStatic fun drain() {
            pending.join()
        }
    }
}
//?}
