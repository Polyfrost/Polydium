package org.polyfrost.polydium.vulkan.checkpoints

import org.polyfrost.polydium.vulkan.VulkanQueue
import java.util.function.Supplier
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkQueue

internal abstract class AbstractCheckpointStorage protected constructor(queue: VulkanQueue, private val maxFramesInFlight: Int) : CheckpointExtension.CheckpointStorage {
    @JvmField protected val queue: VkQueue = queue.vkQueue
    private var frame = 0
    private val checkpointsByFrame = Array(maxFramesInFlight) { Frame(ArrayList()) }
    private var nextCheckpointId = 0

    override fun rotate() {
        this.frame = (this.frame + 1) % this.maxFramesInFlight
        this.checkpointsByFrame[this.frame].checkpoints.clear()
    }

    override fun recordCheckpoint(commandBuffer: VkCommandBuffer, type: CheckpointExtension.CheckpointType, label: Supplier<String>) {
        val id = this.nextCheckpointId++
        this.checkpointsByFrame[this.frame].checkpoints.add(Checkpoint(id, label.get(), type))
        this.recordCheckpoint(commandBuffer, id)
    }

    protected abstract fun recordCheckpoint(commandBuffer: VkCommandBuffer, id: Int)

    protected fun findCheckpoint(id: Int): Checkpoint? {
        for (frame in this.checkpointsByFrame) {
            for (checkpoint in frame.checkpoints) {
                if (checkpoint.id == id) {
                    return checkpoint
                }
            }
        }

        return null
    }

    @JvmRecord protected data class Checkpoint(val id: Int, val label: String, val type: CheckpointExtension.CheckpointType)

    @JvmRecord private data class Frame(val checkpoints: MutableList<Checkpoint>)
}
