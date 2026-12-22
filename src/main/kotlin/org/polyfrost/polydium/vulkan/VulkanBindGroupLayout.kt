package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.vulkan.compat.GpuFormat
import java.nio.LongBuffer
import org.polyfrost.polydium.client.perf.VulkanDynamicState
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding.Buffer

@JvmRecord data class VulkanBindGroupLayout(val handle: Long, val entries: List<Entry>, val slots: IntArray) {
    constructor(handle: Long, entries: List<Entry>) : this(handle, entries, VulkanDynamicState.slots(entries)) {
    }

    @JvmRecord data class Entry(val type: VulkanBindGroupEntryType, val name: String, val texelBufferFormat: GpuFormat?)

    enum class VulkanBindGroupEntryType {
        UNIFORM_BUFFER,
        SAMPLED_IMAGE,
        TEXEL_BUFFER
    }

    companion object {
        @JvmField val INVALID_LAYOUT = VulkanBindGroupLayout(0L, listOf())

        @JvmStatic fun create(device: VulkanDevice, entries: List<Entry>, name: String): VulkanBindGroupLayout {
            val stack = MemoryStack.stackPush()

            val layoutHandle: Long
            try {
                val bindings = VkDescriptorSetLayoutBinding.calloc(entries.size, stack)

                for (i in entries.indices) {
                    val binding = VkDescriptorSetLayoutBinding.calloc(stack).descriptorType(when (entries[i].type) {
                        VulkanBindGroupEntryType.UNIFORM_BUFFER -> 6
                        VulkanBindGroupEntryType.SAMPLED_IMAGE -> 1
                        VulkanBindGroupEntryType.TEXEL_BUFFER -> 4
                    }).descriptorCount(1).binding(i).stageFlags(17)
                    bindings.put(binding)
                }

                bindings.flip()
                val setCreateInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack).`sType$Default`().flags(if (device.pushDescriptors()) 1 else 0).pBindings(bindings)
                val pointer = stack.callocLong(1)
                VulkanUtils.crashIfFailure(device, VK12.vkCreateDescriptorSetLayout(device.vkDevice(), setCreateInfo, null, pointer), "Can't set layout for $name")
                layoutHandle = pointer.get(0)
            } finally {
                stack.close()
            }

            return VulkanBindGroupLayout(layoutHandle, entries)
        }
    }
}
