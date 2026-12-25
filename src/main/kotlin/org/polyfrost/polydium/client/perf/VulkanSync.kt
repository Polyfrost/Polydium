package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.KHRSynchronization2
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkBufferMemoryBarrier
import org.lwjgl.vulkan.VkBufferMemoryBarrier2
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDependencyInfo
import org.lwjgl.vulkan.VkImageMemoryBarrier
import org.lwjgl.vulkan.VkImageMemoryBarrier2
import org.lwjgl.vulkan.VkMemoryBarrier
import org.lwjgl.vulkan.VkMemoryBarrier2
import org.lwjgl.vulkan.VkQueue
import org.lwjgl.vulkan.VkSemaphoreSubmitInfo
import org.lwjgl.vulkan.VkSubmitInfo
import org.lwjgl.vulkan.VkSubmitInfo2
import org.lwjgl.vulkan.VkTimelineSemaphoreSubmitInfo

import java.nio.IntBuffer
import java.nio.LongBuffer

object VulkanSync {
    @JvmField var sync2 = true

    @JvmStatic fun pipelineBarrier(commandBuffer: VkCommandBuffer, info: VkDependencyInfo) {
        if (sync2) {
            KHRSynchronization2.vkCmdPipelineBarrier2KHR(commandBuffer, info)
            return
        }

        val stack = MemoryStack.stackPush()
        try {
            var srcStages = 0L
            var dstStages = 0L
            var memory: VkMemoryBarrier.Buffer? = null
            var buffers: VkBufferMemoryBarrier.Buffer? = null
            var images: VkImageMemoryBarrier.Buffer? = null

            val memory2 = info.pMemoryBarriers()
            if (memory2 != null) {
                memory = VkMemoryBarrier.calloc(memory2.remaining(), stack)
                for (i in 0 until memory2.remaining()) {
                    val src = memory2.get(i)
                    srcStages = srcStages or src.srcStageMask()
                    dstStages = dstStages or src.dstStageMask()
                    memory.get(i).`sType$Default`().srcAccessMask(src.srcAccessMask().toInt()).dstAccessMask(src.dstAccessMask().toInt())
                }
            }

            val buffers2 = info.pBufferMemoryBarriers()
            if (buffers2 != null) {
                buffers = VkBufferMemoryBarrier.calloc(buffers2.remaining(), stack)
                for (i in 0 until buffers2.remaining()) {
                    val src = buffers2.get(i)
                    srcStages = srcStages or src.srcStageMask()
                    dstStages = dstStages or src.dstStageMask()
                    buffers.get(i).`sType$Default`()
                        .srcAccessMask(src.srcAccessMask().toInt())
                        .dstAccessMask(src.dstAccessMask().toInt())
                        .srcQueueFamilyIndex(src.srcQueueFamilyIndex())
                        .dstQueueFamilyIndex(src.dstQueueFamilyIndex())
                        .buffer(src.buffer())
                        .offset(src.offset())
                        .size(src.size())
                }
            }

            val images2 = info.pImageMemoryBarriers()
            if (images2 != null) {
                images = VkImageMemoryBarrier.calloc(images2.remaining(), stack)
                for (i in 0 until images2.remaining()) {
                    val src = images2.get(i)
                    srcStages = srcStages or src.srcStageMask()
                    dstStages = dstStages or src.dstStageMask()
                    images.get(i).`sType$Default`()
                        .srcAccessMask(src.srcAccessMask().toInt())
                        .dstAccessMask(src.dstAccessMask().toInt())
                        .oldLayout(src.oldLayout())
                        .newLayout(src.newLayout())
                        .srcQueueFamilyIndex(src.srcQueueFamilyIndex())
                        .dstQueueFamilyIndex(src.dstQueueFamilyIndex())
                        .image(src.image())
                        .subresourceRange(src.subresourceRange())
                }
            }

            VK10.vkCmdPipelineBarrier(
                commandBuffer,
                if (srcStages == 0L) VK10.VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT else srcStages.toInt(),
                if (dstStages == 0L) VK10.VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT else dstStages.toInt(),
                info.dependencyFlags(),
                memory,
                buffers,
                images
            )
        } finally {
            stack.close()
        }
    }

    @JvmStatic fun writeTimestamp(commandBuffer: VkCommandBuffer, stage: Long, queryPool: Long, query: Int) {
        if (sync2) {
            KHRSynchronization2.vkCmdWriteTimestamp2KHR(commandBuffer, stage, queryPool, query)
        } else {
            VK10.vkCmdWriteTimestamp(commandBuffer, if (stage == 0L) VK10.VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT else stage.toInt(), queryPool, query)
        }
    }

    @JvmStatic fun queueSubmit(queue: VkQueue, submits2: VkSubmitInfo2.Buffer, fence: Long): Int {
        if (sync2) {
            return KHRSynchronization2.vkQueueSubmit2KHR(queue, submits2, fence)
        }

        val stack = MemoryStack.stackPush()
        try {
            val count = submits2.remaining()
            val submits = VkSubmitInfo.calloc(count, stack)
            for (i in 0 until count) {
                val src = submits2.get(submits2.position() + i)
                val submit = submits.get(i).`sType$Default`()
                val timeline = VkTimelineSemaphoreSubmitInfo.calloc(stack).`sType$Default`()
                submit.pNext(timeline)

                val waits = src.pWaitSemaphoreInfos()
                val waitCount = if (waits == null) 0 else waits.remaining()
                val waitSemaphores = stack.mallocLong(waitCount)
                val waitValues = stack.mallocLong(waitCount)
                val waitStages = stack.mallocInt(waitCount)
                if (waits != null) for (j in 0 until waitCount) {
                    val wait = waits.get(j)
                    waitSemaphores.put(j, wait.semaphore())
                    waitValues.put(j, wait.value())
                    waitStages.put(j, if (wait.stageMask() == 0L) VK10.VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT else wait.stageMask().toInt())
                }
                submit.waitSemaphoreCount(waitCount)
                submit.pWaitSemaphores(waitSemaphores)
                submit.pWaitDstStageMask(waitStages)
                timeline.waitSemaphoreValueCount(waitCount)
                timeline.pWaitSemaphoreValues(waitValues)

                val buffers = src.pCommandBufferInfos()
                val bufferCount = if (buffers == null) 0 else buffers.remaining()
                val commandBuffers = stack.mallocPointer(bufferCount)
                if (buffers != null) for (j in 0 until bufferCount) {
                    commandBuffers.put(j, buffers.get(j).commandBuffer())
                }
                submit.pCommandBuffers(commandBuffers)

                val signals = src.pSignalSemaphoreInfos()
                val signalCount = if (signals == null) 0 else signals.remaining()
                val signalSemaphores = stack.mallocLong(signalCount)
                val signalValues = stack.mallocLong(signalCount)
                if (signals != null) for (j in 0 until signalCount) {
                    val signal = signals.get(j)
                    signalSemaphores.put(j, signal.semaphore())
                    signalValues.put(j, signal.value())
                }
                submit.pSignalSemaphores(signalSemaphores)
                timeline.signalSemaphoreValueCount(signalCount)
                timeline.pSignalSemaphoreValues(signalValues)
            }

            return VK10.vkQueueSubmit(queue, submits, fence)
        } finally {
            stack.close()
        }
    }
}
//?}
