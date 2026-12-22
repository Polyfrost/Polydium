package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.polyfrost.polydium.client.perf.VulkanDynamicState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.LongBuffer;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(VulkanRenderPass.class)
public abstract class MixinVulkanBindSkip {
    @Unique
    private final VulkanDynamicState.Bindings polydium$bindings = new VulkanDynamicState.Bindings();

    @WrapWithCondition(
            method = "setPipeline",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdBindPipeline(Lorg/lwjgl/vulkan/VkCommandBuffer;IJ)V")
    )
    private boolean polydium$bindChangedPipeline(VkCommandBuffer commandBuffer, int bindPoint, long pipeline) {
        return VulkanDynamicState.changesPipeline(commandBuffer.address(), pipeline);
    }

    @AllowInjector.OriginalCall(reason = "The binding is issued directly later, so the buffer this would allocate is unused")
    @WrapOperation(method = "setVertexBuffer", at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;longs(J)Ljava/nio/LongBuffer;"))
    private @Nullable LongBuffer polydium$skipBindBuffers(MemoryStack stack, long value, Operation<LongBuffer> original) {
        return null;
    }

    @WrapWithCondition(
            method = "setVertexBuffer",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdBindVertexBuffers(Lorg/lwjgl/vulkan/VkCommandBuffer;ILjava/nio/LongBuffer;Ljava/nio/LongBuffer;)V")
    )
    private boolean polydium$bindVertexBufferDirectly(VkCommandBuffer commandBuffer, int slot, LongBuffer buffers, LongBuffer offsets,
            @Local MemoryStack stack, @Local(ordinal = 0) long buffer, @Local(ordinal = 1) long offset) {
        if (!this.polydium$bindings.changesVertexBuffer(slot, buffer, offset)) {
            return false;
        }
        long values = stack.nmalloc(Long.BYTES, 2 * Long.BYTES);
        MemoryUtil.memPutLong(values, buffer);
        MemoryUtil.memPutLong(values + Long.BYTES, offset);
        VK10.nvkCmdBindVertexBuffers(commandBuffer, slot, 1, values, values + Long.BYTES);
        return false;
    }

    @WrapWithCondition(
            method = "setIndexBuffer",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/vulkan/VK12;vkCmdBindIndexBuffer(Lorg/lwjgl/vulkan/VkCommandBuffer;JJI)V")
    )
    private boolean polydium$bindChangedIndexBuffer(VkCommandBuffer commandBuffer, long buffer, long offset, int indexType) {
        return this.polydium$bindings.changesIndexBuffer(buffer, offset, indexType);
    }
}
//?}
