package org.polyfrost.polydium.vulkan.checkpoints

import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanQueue
import java.nio.IntBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.NVDeviceDiagnosticCheckpoints
import org.lwjgl.vulkan.VkCheckpointData2NV
//? if < 26.1
/*import org.lwjgl.vulkan.VkCheckpointDataNV*/
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkCheckpointData2NV.Buffer

class NvidiaCheckpointExtension : CheckpointExtension {
    private val storages: MutableList<NvidiaCheckpointStorage> = ArrayList()

    override fun createStorage(device: VulkanDevice, queue: VulkanQueue, maxFramesInFlight: Int): CheckpointExtension.CheckpointStorage {
        val storage = NvidiaCheckpointStorage(queue, maxFramesInFlight)
        this.storages.add(storage)
        return storage
    }

    override fun retrieveCheckpoints(isDeviceLost: Boolean): List<CheckpointExtension.QueueCheckpoints> {
        if (!isDeviceLost) {
            return listOf()
        } else {
            val result = ArrayList<CheckpointExtension.QueueCheckpoints>(this.storages.size)

            for (storage in this.storages) {
                result.add(storage.retrieveCheckpoints())
            }

            return result
        }
    }

    override fun close() {
    }

    private class NvidiaCheckpointStorage(queue: VulkanQueue, maxFramesInFlight: Int) : AbstractCheckpointStorage(queue, maxFramesInFlight) {
        override fun recordCheckpoint(commandBuffer: VkCommandBuffer, id: Int) {
            NVDeviceDiagnosticCheckpoints.vkCmdSetCheckpointNV(commandBuffer, id.toLong())
        }

        fun retrieveCheckpoints(): CheckpointExtension.QueueCheckpoints {
            val stageCheckpoints = ArrayList<CheckpointExtension.StageCheckpoint>()
            val stack = MemoryStack.stackPush()

            try {
                val count = stack.callocInt(1)
                //? if >= 26.1 {
                NVDeviceDiagnosticCheckpoints.vkGetQueueCheckpointData2NV(this.queue, count, null)
                val data = VkCheckpointData2NV.calloc(count.get(0), stack)

                for (i in 0 until count.get(0)) {
                    (data.get(i)).`sType$Default`()
                }

                NVDeviceDiagnosticCheckpoints.vkGetQueueCheckpointData2NV(this.queue, count, data)

                while (data.remaining() > 0) {
                    val checkpointData = data.get()
                    val checkpoint = this.findCheckpoint(checkpointData.pCheckpointMarker().toInt())
                    if (checkpoint != null) {
                        stageCheckpoints.add(CheckpointExtension.StageCheckpoint(checkpointData.stage(), checkpoint.type, checkpoint.label))
                    }
                }
                //?} else {
                /*NVDeviceDiagnosticCheckpoints.vkGetQueueCheckpointDataNV(this.queue, count, null)
                val data = VkCheckpointDataNV.calloc(count.get(0), stack)

                for (i in 0 until count.get(0)) {
                  (data.get(i)).`sType$Default`()
                }

                NVDeviceDiagnosticCheckpoints.vkGetQueueCheckpointDataNV(this.queue, count, data)

                while (data.remaining() > 0) {
                  val checkpointData = data.get()
                  val checkpoint = this.findCheckpoint(checkpointData.pCheckpointMarker().toInt())
                  if (checkpoint != null) {
                    stageCheckpoints.add(CheckpointExtension.StageCheckpoint(checkpointData.stage().toLong(), checkpoint.type, checkpoint.label))
                  }
                }
                *///?}
            } finally {
                stack.close()
            }

            return CheckpointExtension.QueueCheckpoints(this.queue.address(), stageCheckpoints)
        }
    }
}
