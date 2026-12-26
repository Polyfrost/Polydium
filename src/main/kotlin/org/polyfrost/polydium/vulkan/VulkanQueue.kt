package org.polyfrost.polydium.vulkan

import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import java.util.Objects
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo
import org.lwjgl.vulkan.VkQueue
import org.lwjgl.vulkan.VkSemaphoreSubmitInfo
import org.lwjgl.vulkan.VkSubmitInfo2
import org.lwjgl.vulkan.VkSubmitInfo2.Buffer
import org.polyfrost.polydium.client.perf.VulkanHooks
import org.polyfrost.polydium.client.perf.VulkanSync

@JvmRecord data class VulkanQueue(val vkQueue: VkQueue, val queueFamilyIndex: Int, val device: VulkanDevice) {
    constructor(device: VulkanDevice, queueFamilyIndex: Int, queueIndex: Int) : this(VkQueue(fetchVkQueue(device, queueFamilyIndex, queueIndex), device.vkDevice()), queueFamilyIndex, device)

    fun beginSubmit(): Submission = Submission()

    fun waitIdle() {
        VulkanUtils.markLostIfDeviceLost(this.device, VK12.vkQueueWaitIdle(this.vkQueue))
    }

    // open so that mixins can cast to the interfaces they add
    open inner class Submission : AutoCloseable {
        private var closed = false
        private val stages = ReferenceArrayList<SubmitStage>()

        init {
            this.stages.add(SubmitStage())
        }

        fun waitSemaphore(semaphore: Long, value: Long, stageMask: Long) {
            if (this.closed) {
                error("Attempt to use closed Submission")
            } else {
                if (!this.stages.top().commandBuffers.isEmpty()
                    || !this.stages.top().signals.isEmpty()) {
                    this.stages.add(SubmitStage())
                }

                this.stages.top().waits.add(SemaphoreOp(semaphore, value, stageMask))
            }
        }

        fun executeCommands(commandBuffer: VkCommandBuffer) {
            if (this.closed) {
                error("Attempt to use closed Submission")
            } else {
                if (!this.stages.top().signals.isEmpty()) {
                    this.stages.add(SubmitStage())
                }

                this.stages.top().commandBuffers.add(commandBuffer)
            }
        }

        fun signalSemaphore(semaphore: Long, value: Long, stageMask: Long) {
            if (this.closed) {
                error("Attempt to use closed Submission")
            } else {
                this.stages.top().signals.add(SemaphoreOp(semaphore, value, stageMask))
            }
        }

        override fun close() {
            val stack = MemoryStack.stackPush()

            try {
                val submits = VkSubmitInfo2.calloc(this.stages.size, stack)

                for (i in this.stages.indices) {
                    val stage = this.stages[i]
                    (submits.position(i)).`sType$Default`()
                    if (!stage.waits.isEmpty()) {
                        val waits = VkSemaphoreSubmitInfo.calloc(stage.waits.size, stack)
                        submits.pWaitSemaphoreInfos(waits)

                        for (j in stage.waits.indices) {
                            val wait = stage.waits[j]
                            (waits.position(j)).`sType$Default`()
                            waits.semaphore(wait.vkSemaphore)
                            waits.value(wait.value)
                            waits.stageMask(wait.stageMask)
                        }
                    }

                    if (!stage.commandBuffers.isEmpty()) {
                        val buffers = VkCommandBufferSubmitInfo.calloc(stage.commandBuffers.size, stack)
                        submits.pCommandBufferInfos(buffers)

                        for (j in stage.commandBuffers.indices) {
                            val vkCommandBuffer = stage.commandBuffers[j]
                            (buffers.position(j)).`sType$Default`()
                            buffers.commandBuffer(vkCommandBuffer)
                        }
                    }

                    if (!stage.signals.isEmpty()) {
                        val signals = VkSemaphoreSubmitInfo.calloc(stage.signals.size, stack)
                        submits.pSignalSemaphoreInfos(signals)

                        for (j in stage.signals.indices) {
                            val signal = stage.signals[j]
                            (signals.position(j)).`sType$Default`()
                            signals.semaphore(signal.vkSemaphore)
                            signals.value(signal.value)
                            signals.stageMask(signal.stageMask)
                        }
                    }
                }

                submits.position(0)
                VulkanHooks.beforeQueueSubmit(this@VulkanQueue.vkQueue, submits, stack)
                val result = VulkanSync.queueSubmit(this@VulkanQueue.vkQueue, submits, 0L)
                if (result == VK10.VK_ERROR_DEVICE_LOST) {
                    VulkanUtils.crashIfFailure(this@VulkanQueue.device, result, "Failed to submit")
                }
                this.closed = true
            } finally {
                stack.close()
            }
        }
    }

    private class SemaphoreOp(@JvmField val vkSemaphore: Long, @JvmField val value: Long, @JvmField val stageMask: Long)

    private class SubmitStage {
        @JvmField val waits: MutableList<SemaphoreOp> = ReferenceArrayList()

        @JvmField val commandBuffers: MutableList<VkCommandBuffer> = ReferenceArrayList()

        @JvmField val signals: MutableList<SemaphoreOp> = ReferenceArrayList()
    }

    companion object {
        private fun fetchVkQueue(device: VulkanDevice, queueFamilyIndex: Int, queueIndex: Int): Long {
            val stack = MemoryStack.stackPush()
            try {
                val queueHandlePtr = stack.callocPointer(1)
                VK12.vkGetDeviceQueue(device.vkDevice(), queueFamilyIndex, queueIndex, queueHandlePtr)
                return queueHandlePtr.get(0)
            } finally {
                stack.close()
            }
        }
    }
}
