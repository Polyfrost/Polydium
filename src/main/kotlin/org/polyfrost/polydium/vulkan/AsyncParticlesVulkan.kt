package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.PresentThread
import org.polyfrost.polydium.vulkan.compat.VkMappedView
import java.nio.LongBuffer
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaAllocationCreateInfo
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkBufferCreateInfo
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDevice

object AsyncParticlesVulkan {
    @JvmStatic internal fun encoder(): VulkanCommandEncoder = VulkanDevice.current().createCommandEncoder()

    object Vulkan {
        @JvmStatic fun getVkDevice(): VkDevice = VulkanDevice.current().vkDevice()

        @JvmStatic fun waitIdle() {
            PresentThread.drain()
            VK10.vkDeviceWaitIdle(VulkanDevice.current().vkDevice())
        }
    }

    object DeviceManager {
        @JvmField var vkDevice: VkDevice = VulkanDevice.current().vkDevice()
    }

    fun interface MainPass {
        fun rebindMainTarget()
    }

    interface RendererAddon {
        fun `asyncparticles$getActualFrame`(): Long

        fun `asyncparticles$getInFlightFence`(frame: Long): Long
    }

    class Renderer : MainPass, RendererAddon {
        fun endRenderPass() {
        }

        fun getMainPass(): MainPass = this

        override fun rebindMainTarget() {
        }

        override fun `asyncparticles$getActualFrame`(): Long = encoder().currentSubmitIndex()

        override fun `asyncparticles$getInFlightFence`(frame: Long): Long = frame

        companion object {
            @JvmField internal val INSTANCE = Renderer()

            @JvmStatic fun getInstance(): Renderer = INSTANCE

            @JvmStatic fun getFramesNum(): Int = 2

            @JvmStatic fun isRecording(): Boolean = true

            @JvmStatic fun getCommandBuffer(): VkCommandBuffer? = encoder().commandBuffer()
        }
    }

    object Synchronization {
        @JvmStatic fun waitFence(submitIndex: Long) {
            if (!encoder().awaitSubmitCompletion(submitIndex, 5000000000L))
                throw IllegalStateException("Timeout waiting for GPU particle slot submit: $submitIndex")
        }
    }

    class MemoryType

    object MemoryTypes {
        @JvmField var GPU_MEM = MemoryType()
    }

    class Buffer(name: String, usage: Int, type: MemoryType) {
        @JvmField internal var id = 0L

        @JvmField internal var allocation = 0L

        @JvmField internal var size = 0L

        fun getId(): Long = this.id
    }

    class MemoryManager {
        fun createBuffer(buffer: Buffer, size: Long, usage: Int, memoryProperties: Int) {
            val stack = MemoryStack.stackPush()
            try {
                val bufferInfo = VkBufferCreateInfo.calloc(stack).`sType$Default`().size(size).usage(usage).sharingMode(0)
                val allocationInfo = VmaAllocationCreateInfo.calloc(stack).usage(1).preferredFlags(memoryProperties)
                val bufferPointer = stack.callocLong(1)
                val allocationPointer = stack.callocPointer(1)
                val result = Vma.vmaCreateBuffer(VulkanDevice.current().vma(), bufferInfo, allocationInfo, bufferPointer, allocationPointer, null)
                if (result != VK10.VK_SUCCESS)
                    throw IllegalStateException("vmaCreateBuffer failed for GPU particle buffer: $result")
                buffer.id = bufferPointer.get(0)
                buffer.allocation = allocationPointer.get(0)
                buffer.size = size
            } finally {
                stack.close()
            }
        }

        companion object {
            @JvmField internal val INSTANCE = MemoryManager()

            @JvmStatic fun getInstance(): MemoryManager = INSTANCE
        }
    }

    class VkGpuBuffer(private val buffer: Buffer) : VulkanGpuBuffer(buffer.id, USAGE_VERTEX, buffer.size) {
        private var closed = false

        fun getBuffer(): Buffer = this.buffer

        override fun destroy() {
            Vma.vmaDestroyBuffer(VulkanDevice.current().vma(), this.vkBuffer(), this.buffer.allocation)
        }

        override fun isClosed(): Boolean = this.closed

        override fun close() {
            if (!this.closed) {
                this.closed = true
                encoder().queueForDestroy(this)
            }
        }

        override fun map(offset: Long, length: Long, read: Boolean, write: Boolean): VkMappedView {
            throw UnsupportedOperationException()
        }

        companion object {
            @JvmStatic fun from(buffer: Buffer): VkGpuBuffer = VkGpuBuffer(buffer)
        }
    }
}
