package org.polyfrost.polydium.vulkan.checkpoints

import org.polyfrost.polydium.vulkan.compat.VkMappedView
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer
import org.polyfrost.polydium.vulkan.VulkanQueue
import org.lwjgl.vulkan.AMDBufferMarker
import org.lwjgl.vulkan.VkCommandBuffer

class AmdCheckpointExtension : CheckpointExtension {
    private val storages: MutableList<AmdCheckpointStorage> = ArrayList()

    override fun createStorage(device: VulkanDevice, queue: VulkanQueue, maxFramesInFlight: Int): CheckpointExtension.CheckpointStorage {
        val storage = AmdCheckpointStorage(device, queue, maxFramesInFlight)
        this.storages.add(storage)
        return storage
    }

    override fun retrieveCheckpoints(isDeviceLost: Boolean): List<CheckpointExtension.QueueCheckpoints> {
        val result = ArrayList<CheckpointExtension.QueueCheckpoints>(this.storages.size)

        for (storage in this.storages) {
            result.add(storage.retrieveCheckpoints())
        }

        return result
    }

    override fun close() {
        for (storage in this.storages) {
            storage.close()
        }
    }

    private class AmdCheckpointStorage(device: VulkanDevice, queue: VulkanQueue, maxFramesInFlight: Int) : AbstractCheckpointStorage(queue, maxFramesInFlight), AutoCloseable {
        private val buffer: VulkanGpuBuffer
        private val mappedView: VkMappedView

        init {
            this.buffer = device.createBuffer({ "Internal marker storage" }, 9, (AmdCheckpointExtension.STAGES.size * 4).toLong())
            this.mappedView = this.buffer.map(0L, this.buffer.size(), true, false)
        }

        override fun recordCheckpoint(commandBuffer: VkCommandBuffer, id: Int) {
            for (i in AmdCheckpointExtension.STAGES.indices) {
                //? if >= 26.1 {
                AMDBufferMarker.vkCmdWriteBufferMarker2AMD(commandBuffer, AmdCheckpointExtension.STAGES[i], this.buffer.vkBuffer(), (i * 4).toLong(), id)
                //?} else {
                /*AMDBufferMarker.vkCmdWriteBufferMarkerAMD(commandBuffer, AmdCheckpointExtension.STAGES[i].toInt(), this.buffer.vkBuffer(), (i * 4).toLong(), id)
                *///?}
            }
        }

        fun retrieveCheckpoints(): CheckpointExtension.QueueCheckpoints {
            val stageCheckpoints = ArrayList<CheckpointExtension.StageCheckpoint>()

            for (i in AmdCheckpointExtension.STAGES.indices) {
                val checkpoint = this.findCheckpoint(this.mappedView.data().getInt(i * 4))
                if (checkpoint != null) {
                    stageCheckpoints.add(CheckpointExtension.StageCheckpoint(AmdCheckpointExtension.STAGES[i], checkpoint.type, checkpoint.label))
                }
            }

            return CheckpointExtension.QueueCheckpoints(this.queue.address(), stageCheckpoints)
        }

        override fun close() {
            this.mappedView.close()
            this.buffer.close()
        }
    }

    companion object {
        @JvmField internal val STAGES = longArrayOf(1L, 8192L)
    }
}
