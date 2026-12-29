package org.polyfrost.polydium.vulkan.checkpoints

import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanQueue
import java.util.function.Supplier
import org.lwjgl.vulkan.VkCommandBuffer

interface CheckpointExtension : AutoCloseable {
    fun createStorage(device: VulkanDevice, queue: VulkanQueue, maxFramesInFlight: Int): CheckpointStorage

    fun retrieveCheckpoints(isDeviceLost: Boolean): List<QueueCheckpoints>

    override fun close()

    interface CheckpointStorage {
        fun rotate()

        fun recordCheckpoint(commandBuffer: VkCommandBuffer, type: CheckpointType, label: Supplier<String>)
    }

    enum class CheckpointType {
        BEGIN_RENDER_PASS,
        END_RENDER_PASS
    }

    @JvmRecord data class QueueCheckpoints(val queue: Long, val checkpoints: List<StageCheckpoint>)

    @JvmRecord data class StageCheckpoint(val stage: Long, val type: CheckpointType, val label: String)
}
