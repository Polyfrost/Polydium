package org.polyfrost.polydium.vulkan;

import org.polyfrost.polydium.vulkan.compat.GpuFormat;
import java.nio.LongBuffer;
import java.util.List;
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding.Buffer;

@SuppressWarnings("ArrayRecordComponent") // backported from vanilla's decompiled Vulkan backend and kept close to it
public record VulkanBindGroupLayout(long handle, List<VulkanBindGroupLayout.Entry> entries, int[] slots) {
    public static final VulkanBindGroupLayout INVALID_LAYOUT = new VulkanBindGroupLayout(0L, List.of());

    public VulkanBindGroupLayout(final long handle, final List<VulkanBindGroupLayout.Entry> entries) {
        this(handle, entries, VulkanDynamicState.slots(entries));
    }

    public static VulkanBindGroupLayout create(final VulkanDevice device, final List<VulkanBindGroupLayout.Entry> entries, final String name) {
        MemoryStack stack = MemoryStack.stackPush();

        long layoutHandle;
        try {
            Buffer bindings = VkDescriptorSetLayoutBinding.calloc(entries.size(), stack);

            for (int i = 0; i < entries.size(); i++) {
                VkDescriptorSetLayoutBinding binding = VkDescriptorSetLayoutBinding.calloc(stack).descriptorType(switch (entries.get(i).type()) {
                    case UNIFORM_BUFFER -> 6;
                    case SAMPLED_IMAGE -> 1;
                    case TEXEL_BUFFER -> 4;
                }).descriptorCount(1).binding(i).stageFlags(17);
                bindings.put(binding);
            }

            bindings.flip();
            VkDescriptorSetLayoutCreateInfo setCreateInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack).sType$Default().flags(device.pushDescriptors() ? 1 : 0).pBindings(bindings);
            LongBuffer pointer = stack.callocLong(1);
            VulkanUtils.crashIfFailure(device, VK12.vkCreateDescriptorSetLayout(device.vkDevice(), setCreateInfo, null, pointer), "Can't set layout for " + name);
            layoutHandle = pointer.get(0);
        } catch (Throwable var10) {
            if (stack != null) {
                try {
                    stack.close();
                } catch (Throwable var9) {
                    var10.addSuppressed(var9);
                }
            }

            throw var10;
        }

        if (stack != null) {
            stack.close();
        }

        return new VulkanBindGroupLayout(layoutHandle, entries);
    }

    public record Entry(VulkanBindGroupLayout.VulkanBindGroupEntryType type, String name, @Nullable GpuFormat texelBufferFormat) {
    }

    public static enum VulkanBindGroupEntryType {
        UNIFORM_BUFFER,
        SAMPLED_IMAGE,
        TEXEL_BUFFER;

        private VulkanBindGroupEntryType() {
        }
    }
}
