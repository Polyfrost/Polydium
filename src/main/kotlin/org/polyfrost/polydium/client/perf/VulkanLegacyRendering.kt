package org.polyfrost.polydium.client.perf

//? if >= 26.2 && < 26.4 {
/*import com.mojang.renderpearl.api.GpuFormat
import com.mojang.renderpearl.api.GpuFormat.ComponentType
import com.mojang.renderpearl.api.commands.RenderPassDescriptor
import com.mojang.renderpearl.api.textures.GpuTextureView
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder
import com.mojang.renderpearl.backend.vulkan.VulkanConst
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
import com.mojang.renderpearl.backend.vulkan.VulkanGpuTextureView
import com.mojang.renderpearl.backend.vulkan.VulkanUtils
import it.unimi.dsi.fastutil.longs.LongArrayList
import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap
import org.joml.Vector4fc
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.KHRDynamicRendering
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkAttachmentDescription2
import org.lwjgl.vulkan.VkAttachmentReference2
import org.lwjgl.vulkan.VkClearColorValue
import org.lwjgl.vulkan.VkClearValue
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo
import org.lwjgl.vulkan.VkDescriptorPoolSize
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo
import org.lwjgl.vulkan.VkFramebufferCreateInfo
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfoKHR
import org.lwjgl.vulkan.VkRect2D
import org.lwjgl.vulkan.VkRenderPassBeginInfo
import org.lwjgl.vulkan.VkRenderPassCreateInfo2
import org.lwjgl.vulkan.VkSubpassBeginInfo
import org.lwjgl.vulkan.VkSubpassDescription2
import org.lwjgl.vulkan.VkSubpassEndInfo

import java.nio.IntBuffer
import java.nio.LongBuffer
import java.util.Optional
import java.util.OptionalDouble
import java.util.function.ToLongFunction

interface VulkanLegacyEncoder {
    fun `polydium$allocateDescriptorSet`(setLayout: Long): Long {
        throw UnsupportedOperationException()
    }
}

interface VulkanLegacyDevice {
    fun `polydium$dynamicRendering`(): Boolean {
        throw UnsupportedOperationException()
    }

    fun `polydium$pushDescriptors`(): Boolean {
        throw UnsupportedOperationException()
    }

    fun `polydium$renderPassCache`(): VulkanLegacyRendering.RenderPassCache {
        throw UnsupportedOperationException()
    }
}

interface VulkanLegacyPipeline {
    fun `polydium$descriptorSetLayout`(): Long {
        throw UnsupportedOperationException()
    }
}

// 26.4-snapshot-1 dropped VK_KHR_dynamic_rendering and VK_KHR_push_descriptor for VkRenderPass + VkFramebuffer per pass and
// descriptor sets from per-submit pools. Ported as the fallback for devices without them; both are still used when present
object VulkanLegacyRendering {
    // Forces the fallback on capable hardware, for testing
    @JvmField val FORCE: Boolean = java.lang.Boolean.getBoolean("polydium.vulkan.legacyRenderPasses")

    @JvmField var dynamicRendering = true

    @JvmStatic fun beginRenderPass(device: VulkanDevice, encoder: VulkanCommandEncoder, commandBuffer: VkCommandBuffer, descriptor: RenderPassDescriptor, renderArea: VkRect2D) {
        val stack = MemoryStack.stackPush()
        try {
            val colors = descriptor.colorAttachments()
            val depth = descriptor.depthAttachment()
            val views = stack.mallocLong(colors.size + 1)
            val clearValues = VkClearValue.calloc(colors.size + 1, stack)
            for (color in colors) {
                if (color != null) {
                    views.put((color.textureView() as VulkanGpuTextureView).vkImageView())
                    val clearValue = clearValues.get()
                    color.clearValue().ifPresent { value -> putClearColor(clearValue.color(), color.textureView().texture().format, value) }
                }
            }
            if (depth != null) {
                views.put((depth.textureView() as VulkanGpuTextureView).vkImageView())
                val clearValue = clearValues.get()
                depth.clearValue().ifPresent { value -> clearValue.depthStencil().depth(value.toFloat()) }
            }

            val renderPass = device.`polydium$renderPassCache`().get(descriptor)
            val framebufferInfo = VkFramebufferCreateInfo.calloc(stack).`sType$Default`()
                .renderPass(renderPass)
                .pAttachments(views.flip())
                .width(VulkanDeferral.outputWidth(descriptor))
                .height(VulkanDeferral.outputHeight(descriptor))
                .layers(1)
            val pointer = stack.mallocLong(1)
            VulkanUtils.crashIfFailure(device, VK12.vkCreateFramebuffer(device.vkDevice(), framebufferInfo, null, pointer), "Failed to create VkFramebuffer")
            val framebuffer = pointer.get(0)
            encoder.queueForDestroy { VK12.vkDestroyFramebuffer(device.vkDevice(), framebuffer, null) }
            val beginInfo = VkRenderPassBeginInfo.calloc(stack).`sType$Default`()
                .renderPass(renderPass)
                .framebuffer(framebuffer)
                .renderArea(renderArea)
                .pClearValues(clearValues.flip())
            VK12.vkCmdBeginRenderPass2(commandBuffer, beginInfo, VkSubpassBeginInfo.calloc(stack).`sType$Default`().contents(VK12.VK_SUBPASS_CONTENTS_INLINE))
        } finally {
        stack.close()
        }
    }

    private fun putClearColor(target: VkClearColorValue, format: GpuFormat, color: Vector4fc) {
        val type = format.componentType()
        when {
            type == ComponentType.SINT_8 || type == ComponentType.SINT_16 || type == ComponentType.SINT_32 ->
                for (channel in 0..3) target.int32(channel, color.get(channel).toInt())
            type == ComponentType.UINT_8 || type == ComponentType.UINT_16 || type == ComponentType.UINT_32 || format == GpuFormat.RGB10A2_UINT ->
                for (channel in 0..3) target.uint32(channel, color.get(channel).toLong().coerceIn(0L, 0xFFFFFFFFL).toInt())
            else -> VulkanUtils.putArgb(target, color)
        }
    }

    @JvmStatic fun endRenderPass(commandBuffer: VkCommandBuffer) {
        val stack = MemoryStack.stackPush()
        try {
            VK12.vkCmdEndRenderPass2(commandBuffer, VkSubpassEndInfo.calloc(stack).`sType$Default`())
        } finally {
        stack.close()
        }
    }

    @JvmStatic fun endRendering(device: VulkanDevice, commandBuffer: VkCommandBuffer) {
        if (device.`polydium$dynamicRendering`()) {
            KHRDynamicRendering.vkCmdEndRenderingKHR(commandBuffer)
        } else {
            endRenderPass(commandBuffer)
        }
    }

    class RenderPassCache(private val device: VulkanDevice) {
        private val renderPasses = Object2LongOpenHashMap<Description>()

        // Pipelines: compatibility ignores load ops, so LOAD matches every pass with the same formats
        fun get(renderingInfo: VkPipelineRenderingCreateInfoKHR): Long {
            val formats = renderingInfo.pColorAttachmentFormats()
            val colors = ArrayList<Attachment?>(renderingInfo.colorAttachmentCount())
            for (i in 0 until renderingInfo.colorAttachmentCount()) {
                val format = if (formats == null) 0 else formats.get(i)
                colors.add(if (format == 0) null else Attachment(format, VK12.VK_ATTACHMENT_LOAD_OP_LOAD))
            }
            val depthFormat = renderingInfo.depthAttachmentFormat()
            return this.get(Description(colors, if (depthFormat == 0) null else Attachment(depthFormat, VK12.VK_ATTACHMENT_LOAD_OP_LOAD)))
        }

        fun get(descriptor: RenderPassDescriptor): Long {
            val colors = ArrayList<Attachment?>(descriptor.colorAttachments().size)
            for (color in descriptor.colorAttachments()) {
                colors.add(if (color == null) null else attachment(color.textureView(), color.clearValue().isPresent))
            }
            val depth = descriptor.depthAttachment()
            return this.get(Description(colors, if (depth == null) null else attachment(depth.textureView(), depth.clearValue().isPresent)))
        }

        @Synchronized private fun get(description: Description): Long = this.renderPasses.computeIfAbsent(description, ToLongFunction { this.create(it) })

        @Synchronized fun destroy() {
            this.renderPasses.values.forEach { renderPass -> VK12.vkDestroyRenderPass(this.device.vkDevice(), renderPass, null) }
            this.renderPasses.clear()
        }

        // Unused color slots reference VK_ATTACHMENT_UNUSED rather than 26.4-snapshot-1's format 0 attachment, which isn't valid Vulkan
        private fun create(description: Description): Long {
            val stack = MemoryStack.stackPush()
            try {
                val colorCount = description.colors.size
                val attachments = VkAttachmentDescription2.calloc(colorCount + 1, stack)
                val colorReferences = VkAttachmentReference2.calloc(colorCount, stack)
                for (color in description.colors) {
                    val reference = colorReferences.get().`sType$Default`()
                    if (color == null) {
                        reference.attachment(VK12.VK_ATTACHMENT_UNUSED)
                    } else {
                        reference.attachment(attachments.position()).layout(VK12.VK_IMAGE_LAYOUT_GENERAL).aspectMask(VK12.VK_IMAGE_ASPECT_COLOR_BIT)
                        describe(attachments.get(), color)
                    }
                }

                val subpass = VkSubpassDescription2.calloc(1, stack).`sType$Default`().pipelineBindPoint(VK12.VK_PIPELINE_BIND_POINT_GRAPHICS)
                subpass.pColorAttachments(if (colorCount == 0) null else colorReferences.flip())
                subpass.colorAttachmentCount(colorCount)
                if (description.depth != null) {
                    subpass.pDepthStencilAttachment(VkAttachmentReference2.calloc(stack).`sType$Default`()
                        .attachment(attachments.position()).layout(VK12.VK_IMAGE_LAYOUT_GENERAL).aspectMask(VK12.VK_IMAGE_ASPECT_DEPTH_BIT))
                    describe(attachments.get(), description.depth)
                }

                val createInfo = VkRenderPassCreateInfo2.calloc(stack).`sType$Default`().pAttachments(attachments.flip()).pSubpasses(subpass)
                val pointer = stack.mallocLong(1)
                VulkanUtils.crashIfFailure(this.device, VK12.vkCreateRenderPass2(this.device.vkDevice(), createInfo, null, pointer), "Failed to create VkRenderPass")
                return pointer.get(0)
            } finally {
            stack.close()
            }
        }

        @JvmRecord private data class Attachment(val format: Int, val loadOp: Int)

        // Null colors are unused slots
        @JvmRecord private data class Description(val colors: List<Attachment?>, val depth: Attachment?)

        private fun attachment(view: GpuTextureView, clear: Boolean): Attachment = Attachment(VulkanConst.toVk(view.texture().format), if (clear) VK12.VK_ATTACHMENT_LOAD_OP_CLEAR else VK12.VK_ATTACHMENT_LOAD_OP_LOAD)

        // Images stay in GENERAL for their whole life, same as the dynamic rendering path
        private fun describe(attachment: VkAttachmentDescription2, description: Attachment) {
            attachment.`sType$Default`()
                .format(description.format)
                .samples(VK12.VK_SAMPLE_COUNT_1_BIT)
                .loadOp(description.loadOp)
                .storeOp(VK12.VK_ATTACHMENT_STORE_OP_STORE)
                .initialLayout(VK12.VK_IMAGE_LAYOUT_GENERAL)
                .finalLayout(VK12.VK_IMAGE_LAYOUT_GENERAL)
        }
    }

    class DescriptorPools(private val device: VulkanDevice, private val encoder: VulkanCommandEncoder) {
        private val free = LongArrayList()
        private var current = 0L

        fun allocate(setLayout: Long): Long {
            if (this.current != 0L) {
                val set = this.allocateSet(setLayout)
                if (set != 0L) {
                    return set
                }
                this.retire()
            }

            this.current = if (this.free.isEmpty()) this.createPool() else this.free.removeLong(this.free.size - 1)
            val set = this.allocateSet(setLayout)
            if (set == 0L) {
                error("Failed to allocate descriptor set from new pool")
            }
            return set
        }

        // Pools are reset once the GPU is done with every set allocated from them
        fun retire() {
            val pool = this.current
            if (pool == 0L) {
                return
            }
            this.current = 0L
            this.encoder.queueForDestroy {
                VulkanUtils.crashIfFailure(this.device, VK12.vkResetDescriptorPool(this.device.vkDevice(), pool, 0), "Failed to reset descriptor pool")
                this.free.add(pool)
            }
        }

        fun destroy() {
            if (this.current != 0L) {
                this.free.add(this.current)
                this.current = 0L
            }
            this.free.forEach { pool -> VK12.vkDestroyDescriptorPool(this.device.vkDevice(), pool, null) }
            this.free.clear()
        }

        private fun createPool(): Long {
            val stack = MemoryStack.stackPush()
            try {
                val sizes = VkDescriptorPoolSize.calloc(3, stack)
                sizes.get(0).type(VK12.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER).descriptorCount(4096)
                sizes.get(1).type(VK12.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER).descriptorCount(4096)
                sizes.get(2).type(VK12.VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER).descriptorCount(128)
                val createInfo = VkDescriptorPoolCreateInfo.calloc(stack).`sType$Default`().maxSets(1024).pPoolSizes(sizes)
                val pointer = stack.mallocLong(1)
                VulkanUtils.crashIfFailure(this.device, VK12.vkCreateDescriptorPool(this.device.vkDevice(), createInfo, null, pointer), "Failed to allocate descriptor pool")
                return pointer.get(0)
            } finally {
            stack.close()
            }
        }

        // 0 when the pool is exhausted or fragmented
        private fun allocateSet(setLayout: Long): Long {
            val stack = MemoryStack.stackPush()
            try {
                val allocateInfo = VkDescriptorSetAllocateInfo.calloc(stack).`sType$Default`()
                    .descriptorPool(this.current)
                    .pSetLayouts(stack.longs(setLayout))
                val pointer = stack.mallocLong(1)
                val result = VK12.vkAllocateDescriptorSets(this.device.vkDevice(), allocateInfo, pointer)
                if (result == VK12.VK_ERROR_OUT_OF_POOL_MEMORY || result == VK12.VK_ERROR_FRAGMENTED_POOL) {
                    return 0L
                }
                VulkanUtils.crashIfFailure(this.device, result, "Failed to allocate descriptor set")
                return pointer.get(0)
            } finally {
            stack.close()
            }
        }
    }
}
*///?}
