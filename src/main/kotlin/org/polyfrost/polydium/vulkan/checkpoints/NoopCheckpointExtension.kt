package org.polyfrost.polydium.vulkan.checkpoints

import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanQueue
import java.util.function.Supplier
import org.lwjgl.vulkan.VkCommandBuffer

class NoopCheckpointExtension : CheckpointExtension {
    override fun createStorage(device: VulkanDevice, queue: VulkanQueue, maxFramesInFlight: Int): CheckpointExtension.CheckpointStorage = NoopCheckpointStorage.INSTANCE

    override fun retrieveCheckpoints(isDeviceLost: Boolean): List<CheckpointExtension.QueueCheckpoints> = listOf()

    override fun close() {
    }

    private class NoopCheckpointStorage : CheckpointExtension.CheckpointStorage {
        override fun rotate() {
        }

        override fun recordCheckpoint(commandBuffer: VkCommandBuffer, type: CheckpointExtension.CheckpointType, label: Supplier<String>) {
        }

        companion object {
            @JvmField val INSTANCE = NoopCheckpointStorage()
        }
    }

    companion object {
        @JvmField val INSTANCE = NoopCheckpointExtension()
    }
}
