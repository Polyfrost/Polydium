package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import it.unimi.dsi.fastutil.objects.Object2LongOpenHashMap
import java.nio.LongBuffer
import java.util.Optional
import java.util.OptionalDouble
import com.mojang.renderpearl.api.textures.GpuTexture
import org.joml.Vector4fc
import java.util.function.ToLongFunction
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkAttachmentDescription2
import org.lwjgl.vulkan.VkAttachmentReference2
import org.lwjgl.vulkan.VkRenderPassCreateInfo2
import org.lwjgl.vulkan.VkSubpassDescription2
import org.polyfrost.polydium.vulkan.compat.RenderPassDescriptor

// Ported from 26.4-snapshot-1. Only used when VK_KHR_dynamic_rendering is unavailable
class RenderPassCache(private val device: VulkanDevice) : Destroyable {
    private val renderPasses = Object2LongOpenHashMap<RenderPassDescription>()

    @Synchronized override fun destroy() {
        this.renderPasses.values.forEach { renderPass -> VK12.vkDestroyRenderPass(this.device.vkDevice(), renderPass, null) }
        this.renderPasses.clear()
    }

    private fun createRenderPass(description: RenderPassDescription): Long {
        val stack = MemoryStack.stackPush()
        try {
            val colorCount = description.colorAttachments.size
            val attachments = VkAttachmentDescription2.calloc(colorCount + 1, stack)
            val colorReferences = VkAttachmentReference2.calloc(colorCount, stack)

            for (i in 0 until colorCount) {
                describe(attachments.get().`sType$Default`(), description.colorAttachments[i])
                colorReferences.get().`sType$Default`().attachment(i).layout(1).aspectMask(1)
            }

            val subpass = VkSubpassDescription2.calloc(1, stack).`sType$Default`()
            subpass.pipelineBindPoint(0)
            subpass.viewMask(0)
            subpass.pColorAttachments(if (colorCount == 0) null else colorReferences.flip())
            subpass.colorAttachmentCount(colorCount)
            if (description.depthAttachment != null) {
                describe(attachments.get().`sType$Default`(), description.depthAttachment)
                subpass.pDepthStencilAttachment(VkAttachmentReference2.calloc(stack).`sType$Default`().attachment(colorCount).layout(1).aspectMask(2))
            }

            val createInfo = VkRenderPassCreateInfo2.calloc(stack).`sType$Default`().pAttachments(attachments.flip()).pSubpasses(subpass)
            val pointer = stack.callocLong(1)
            VulkanUtils.crashIfFailure(this.device, VK12.vkCreateRenderPass2(this.device.vkDevice(), createInfo, null, pointer), "Failed to create VkRenderPass")
            return pointer.get(0)
        } finally {
            stack.close()
        }
    }

    @Synchronized private fun getRenderPass(description: RenderPassDescription): Long = this.renderPasses.computeIfAbsent(description, ToLongFunction { this.createRenderPass(it) })

    // Pipelines: compatibility ignores load/store ops, so LOAD matches every pass with the same formats
    fun getRenderPass(depthFormat: Int, colorFormats: IntArray): Long {
        val colorAttachments = ArrayList<AttachmentDescription>(colorFormats.size)

        for (colorFormat in colorFormats) {
            colorAttachments.add(AttachmentDescription(colorFormat, LOAD_OP_LOAD))
        }

        return this.getRenderPass(
            RenderPassDescription(colorAttachments, if (depthFormat == 0) null else AttachmentDescription(depthFormat, LOAD_OP_LOAD))
        )
    }

    // Passes: unused color slots take unusedFormat, since a backport pipeline gives every color target the same format
    fun getRenderPass(descriptor: RenderPassDescriptor, unusedFormat: Int): Long {
        val colorAttachments = ArrayList<AttachmentDescription>(descriptor.colorAttachments().size)

        for (colorAttachment in descriptor.colorAttachments()) {
            if (colorAttachment == null) {
                colorAttachments.add(AttachmentDescription(unusedFormat, LOAD_OP_DONT_CARE))
            } else {
                colorAttachments.add(
                    AttachmentDescription(format(colorAttachment.textureView.texture()), if (colorAttachment.clearValue.isPresent) LOAD_OP_CLEAR else LOAD_OP_LOAD)
                )
            }
        }

        val depth = descriptor.depthAttachment()
        val depthAttachment = if (depth == null) null else AttachmentDescription(format(depth.textureView.texture()), if (depth.clearValue.isPresent) LOAD_OP_CLEAR else LOAD_OP_LOAD)
        return this.getRenderPass(RenderPassDescription(colorAttachments, depthAttachment))
    }

    @JvmRecord private data class AttachmentDescription(val format: Int, val loadOp: Int)

    @JvmRecord private data class RenderPassDescription(val colorAttachments: List<AttachmentDescription>, val depthAttachment: AttachmentDescription?)

    private fun describe(attachment: VkAttachmentDescription2, description: AttachmentDescription) {
        // Images live in GENERAL for their whole life, same as the dynamic rendering path
        attachment.format(description.format).samples(1).loadOp(description.loadOp).initialLayout(1).finalLayout(1)
        if (description.loadOp == LOAD_OP_DONT_CARE) {
            // Unused slots share one placeholder image, see VulkanCommandEncoder#unusedAttachment
            attachment.flags(1).storeOp(1)
        } else {
            attachment.storeOp(0)
        }
    }

    companion object {
        private const val LOAD_OP_LOAD = 0
        private const val LOAD_OP_CLEAR = 1
        private const val LOAD_OP_DONT_CARE = 2

        @JvmStatic fun format(texture: GpuTexture): Int = VulkanConst.toVk(texture.uncheckedCast<VulkanGpuTexture>().gpuFormat())
    }
}
