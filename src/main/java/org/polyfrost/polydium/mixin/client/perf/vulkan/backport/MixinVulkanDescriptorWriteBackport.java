package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.client.perf.VulkanDescriptorWrites;
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.polyfrost.polydium.vulkan.VulkanBindGroupLayout;
import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanConst;
import org.polyfrost.polydium.vulkan.VulkanDevice;
import org.polyfrost.polydium.vulkan.VulkanRenderPass;
import org.polyfrost.polydium.vulkan.VulkanRenderPipeline;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

@Mixin(VulkanRenderPass.class)
public abstract class MixinVulkanDescriptorWriteBackport {
    @Shadow
    @Final
    private VulkanDevice device;

    @Shadow
    @Final
    private VulkanCommandEncoder encoder;

    @Shadow
    @Final
    private VkCommandBuffer commandBuffer;

    @Shadow
    protected VulkanRenderPipeline pipeline;

    @Shadow
    private boolean anyDescriptorDirty;

    @Shadow
    private Object[] uniformSlots;

    @Shadow
    private Object[] textureSlots;

    @ModifyExpressionValue(method = "pushDescriptors", at = @At(value = "FIELD", target = "Lorg/polyfrost/polydium/vulkan/VulkanRenderPass;anyDescriptorDirty:Z", opcode = Opcodes.GETFIELD, ordinal = 0))
    private boolean polydium$writeDescriptors(boolean dirty) {
        return dirty && !(this.pipeline != null && !VulkanRenderPass.VALIDATION && this.device.pushDescriptors() && this.polydium$write());
    }

    @Unique
    private boolean polydium$write() {
        VulkanRenderPipeline pipeline = this.pipeline;
        VulkanBindGroupLayout layout = pipeline.layout();
        List<VulkanBindGroupLayout.Entry> entries = layout.entries();
        int[] slots = layout.slots();
        long changed = VulkanDynamicState.takeChangedDescriptors();
        int count = entries.size();
        int written = 0;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long writes = VulkanDescriptorWrites.writes(stack, count);
            for (int index = 0; index < count; index++) {
                VulkanBindGroupLayout.Entry entry = entries.get(index);
                VulkanBindGroupLayout.VulkanBindGroupEntryType type = entry.type();
                Object[] values = type == VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE ? this.textureSlots : this.uniformSlots;
                int slot = slots[index];
                Object value = slot < values.length ? values[slot] : null;
                // the regular path resolves missing values and refuses closed views
                if (value == null || value instanceof VulkanRenderPass.TextureViewAndSampler texture && texture.view().isClosed()) {
                    return false;
                }
                if ((changed >>> index & 1L) == 0L) {
                    continue;
                }
                long write = VulkanDescriptorWrites.write(writes, written++, index);
                if (type == VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE) {
                    VulkanRenderPass.TextureViewAndSampler texture = (VulkanRenderPass.TextureViewAndSampler) value;
                    VulkanDescriptorWrites.imageSampler(stack, write, texture.sampler().vkSampler(), texture.view().vkImageView());
                } else if (type == VulkanBindGroupLayout.VulkanBindGroupEntryType.UNIFORM_BUFFER) {
                    VulkanDescriptorWrites.uniformBuffer(stack, write, (GpuBufferSlice) value);
                } else if (type == VulkanBindGroupLayout.VulkanBindGroupEntryType.TEXEL_BUFFER) {
                    VulkanDescriptorWrites.texelBuffer(stack, write, (GpuBufferSlice) value, VulkanConst.toVk(entry.texelBufferFormat()), this.device, this.encoder);
                }
            }
            VulkanDescriptorWrites.push(this.commandBuffer, pipeline.pipelineLayout(), written, writes);
        }
        this.anyDescriptorDirty = false;
        return true;
    }
}
