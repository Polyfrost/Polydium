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

import com.mojang.blaze3d.systems.RenderSystem
import org.lwjgl.system.Platform
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Frees Vulkan textures and direct buffers on a background thread, except around window mode and swapchain changes on
 * Intel on Windows.
 *
 * Polydium presents a frame before its destruction queue rotates, so the render targets a resize retires are freed
 * while the first presents on the new swapchain run. On Intel on Windows that vmaDestroyImage may never return, even
 * with no other driver call running, and the next window mode change then hangs too. So there, a change first finishes
 * the handed-off present and the pending frees. The next frames, one per destruction queue slot, run in vanilla order
 * until the retired render targets are gone: frees inline on the render thread, then the present.
 */
class BackgroundDestroyer(depth: Int, private val vanilla: DestructionQueue.Destroyer<Destroyable>) : DestructionQueue.Destroyer<Destroyable> {
    private var batch: MutableList<Destroyable>? = null

    init {
        queueDepth = depth
    }

    override fun begin(count: Int) {
        if (pending.isCompletedExceptionally) {
            pending.join()
        }
        this.vanilla.begin(count)
    }

    override fun destroy(destroyable: Destroyable) {
        if (vanillaFrames == 0 && (destroyable is VulkanGpuBuffer.Direct || destroyable is VulkanGpuTexture || destroyable is VulkanGpuTextureView)) {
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

        private var queueDepth = 0
        private var vanillaFrames = 0
        private var vanillaOrderAroundChanges: Boolean? = null

        @JvmStatic fun drain() {
            pending.join()
        }

        /** Render thread, before a window mode change, before a surface is configured, and on every minimized frame. */
        @JvmStatic fun windowChanging() {
            if (!vanillaOrderAroundChanges())
                return
            PresentThread.await()
            drain()
            vanillaFrames = queueDepth
        }

        private fun vanillaOrderAroundChanges(): Boolean {
            vanillaOrderAroundChanges?.let { return it }
            val device = RenderSystem.tryGetDevice() ?: return false
            //? if >= 26.2 {
            val vendor = device.deviceInfo.vendorName()
            //?} else
            /*val vendor = device.vendor*/
            return (Platform.get() == Platform.WINDOWS && SodiumGlIndirect.isIntel(vendor)).also { vanillaOrderAroundChanges = it }
        }

        /** True while the frame must free inline and present after its submit, like vanilla. */
        @JvmStatic fun isVanillaFrame(): Boolean = vanillaFrames > 0

        @JvmStatic fun frameSubmitted() {
            if (vanillaFrames > 0) {
                vanillaFrames--
            }
        }
    }
}
//?}
