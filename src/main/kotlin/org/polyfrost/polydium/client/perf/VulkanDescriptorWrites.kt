package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer
import com.mojang.renderpearl.backend.vulkan.VulkanUtils
//?} else {
/*import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder
import org.polyfrost.polydium.vulkan.VulkanDevice
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer
import org.polyfrost.polydium.vulkan.VulkanUtils
*///?}
import com.mojang.logging.LogUtils
import com.mojang.renderpearl.api.textures.GpuTextureView
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.KHRPushDescriptor
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkBufferViewCreateInfo
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDescriptorBufferInfo
import org.lwjgl.vulkan.VkDescriptorImageInfo
import org.lwjgl.vulkan.VkWriteDescriptorSet
import org.slf4j.Logger

object VulkanDescriptorWrites {
    private val LOGGER = LogUtils.getLogger()
    private const val IMAGE_LAYOUT = 1
    private val WARNED_CLOSED_TEXTURES: MutableSet<String> = HashSet()

    /**
     * Returns whether a draw must be skipped because `view` was closed, warning once per texture label.
     * The view's `VkImageView` is freed after a few frames, so writing it into a descriptor hands the driver freed memory.
     */
    @JvmStatic fun closed(view: GpuTextureView): Boolean {
        if (!view.isClosed) {
            return false
        }
        val label = view.texture().label
        if (WARNED_CLOSED_TEXTURES.add(label)) {
            LOGGER.warn("Skipping Vulkan draws that sample texture '{}' after it was closed", label)
        }
        return true
    }

    @JvmStatic fun writes(stack: MemoryStack, count: Int): Long = stack.ncalloc(VkWriteDescriptorSet.ALIGNOF, count, VkWriteDescriptorSet.SIZEOF)

    @JvmStatic fun write(writes: Long, binding: Int): Long {
        val write = writes + binding.toLong() * VkWriteDescriptorSet.SIZEOF
        VkWriteDescriptorSet.nsType(write, VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
        VkWriteDescriptorSet.ndstBinding(write, binding)
        VkWriteDescriptorSet.ndescriptorCount(write, 1)
        return write
    }

    @JvmStatic fun uniformBuffer(stack: MemoryStack, write: Long, slice: GpuBufferSlice) {
        val info = stack.ncalloc(VkDescriptorBufferInfo.ALIGNOF, 1, VkDescriptorBufferInfo.SIZEOF)
        VkDescriptorBufferInfo.nbuffer(info, slice.buffer().uncheckedCast<VulkanGpuBuffer>().vkBuffer())
        VkDescriptorBufferInfo.noffset(info, slice.offset())
        VkDescriptorBufferInfo.nrange(info, slice.length())
        VkWriteDescriptorSet.ndescriptorType(write, VK10.VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER)
        MemoryUtil.memPutAddress(write + VkWriteDescriptorSet.PBUFFERINFO, info)
    }

    @JvmStatic fun imageSampler(stack: MemoryStack, write: Long, sampler: Long, imageView: Long) {
        val info = stack.ncalloc(VkDescriptorImageInfo.ALIGNOF, 1, VkDescriptorImageInfo.SIZEOF)
        VkDescriptorImageInfo.nsampler(info, sampler)
        VkDescriptorImageInfo.nimageView(info, imageView)
        VkDescriptorImageInfo.nimageLayout(info, IMAGE_LAYOUT)
        VkWriteDescriptorSet.ndescriptorType(write, VK10.VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER)
        MemoryUtil.memPutAddress(write + VkWriteDescriptorSet.PIMAGEINFO, info)
    }

    @JvmStatic fun texelBuffer(stack: MemoryStack, write: Long, slice: GpuBufferSlice, format: Int, device: VulkanDevice, encoder: VulkanCommandEncoder) {
        val view = stack.ncalloc(java.lang.Long.BYTES, 1, java.lang.Long.BYTES)
        MemoryUtil.memPutLong(view, texelView(stack, slice, format, device, encoder))
        VkWriteDescriptorSet.ndescriptorType(write, VK10.VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER)
        MemoryUtil.memPutAddress(write + VkWriteDescriptorSet.PTEXELBUFFERVIEW, view)
    }

    @JvmStatic fun push(commandBuffer: VkCommandBuffer, pipelineLayout: Long, count: Int, writes: Long) {
        KHRPushDescriptor.nvkCmdPushDescriptorSetKHR(commandBuffer, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, pipelineLayout, 0, count, writes)
    }

    @JvmStatic private fun texelView(stack: MemoryStack, slice: GpuBufferSlice, format: Int, device: VulkanDevice, encoder: VulkanCommandEncoder): Long {
        val buffer = slice.buffer().uncheckedCast<VulkanGpuBuffer>()
        val views = if (buffer is VulkanGpuBuffer.Direct && !buffer.isClosed && buffer is TexelViewCache)
            buffer.`polydium$texelViews`() else null
        if (views != null) {
            val cached = views.find(slice.offset(), slice.length(), format)
            if (cached != 0L) {
                return cached
            }
        }

        val view: Long
        val frame = stack.push()
        try {
            val info = frame.ncalloc(VkBufferViewCreateInfo.ALIGNOF, 1, VkBufferViewCreateInfo.SIZEOF)
            val handle = frame.ncalloc(java.lang.Long.BYTES, 1, java.lang.Long.BYTES)
            VkBufferViewCreateInfo.nsType(info, VK10.VK_STRUCTURE_TYPE_BUFFER_VIEW_CREATE_INFO)
            VkBufferViewCreateInfo.nbuffer(info, buffer.vkBuffer())
            VkBufferViewCreateInfo.noffset(info, slice.offset())
            VkBufferViewCreateInfo.nrange(info, slice.length())
            VkBufferViewCreateInfo.nformat(info, format)
            VulkanUtils.crashIfFailure(device, VK10.nvkCreateBufferView(device.vkDevice(), info, MemoryUtil.NULL, handle), "Couldn't create buffer view for texel buffer")
            view = MemoryUtil.memGetLong(handle)
        } finally {
            frame.close()
        }

        if (views != null && views.store(slice.offset(), slice.length(), format, view)) {
            return view
        }
        val destroyed = view
        encoder.queueForDestroy { VK10.vkDestroyBufferView(device.vkDevice(), destroyed, null) }
        return view
    }
}
//?}
