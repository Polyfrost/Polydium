package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkBufferCopy;
import org.polyfrost.polydium.client.perf.VulkanInitCommandBuffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.nio.ByteBuffer;

@Mixin(VulkanDevice.class)
public abstract class MixinVulkanInitCommandBufferDevice {
    @WrapOperation(
        method = "createBuffer(Ljava/util/function/Supplier;ILjava/nio/ByteBuffer;)Lcom/mojang/renderpearl/api/buffers/GpuBuffer;",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanCommandEncoder;writeToBuffer(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Ljava/nio/ByteBuffer;)V")
    )
    private void polydium$uploadOnInitBuffer(VulkanCommandEncoder encoder, GpuBufferSlice destination, ByteBuffer data, Operation<Void> original) {
        GpuBufferSlice staging = encoder.transientMemory().uploadStaging(data, 1L, 16);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkBufferCopy.Buffer regions = VkBufferCopy.calloc(1, stack).srcOffset(staging.offset()).dstOffset(destination.offset()).size(data.remaining());
            VK12.vkCmdCopyBuffer(
                ((VulkanInitCommandBuffer) encoder).polydium$objectInitCommandBuffer(),
                ((VulkanGpuBuffer) staging.buffer()).vkBuffer(),
                ((VulkanGpuBuffer) destination.buffer()).vkBuffer(),
                regions
            );
        }
    }
}
*///?}
