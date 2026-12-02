package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.vulkan.VulkanTransientMemory;
import java.nio.LongBuffer;
import org.lwjgl.PointerBuffer;
import org.lwjgl.util.vma.VmaAllocationCreateInfo;
import org.lwjgl.util.vma.VmaAllocationInfo;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.polyfrost.polydium.client.perf.VmaPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanTransientMemory.class)
public abstract class MixinVmaTransientPolicy {
    @WrapOperation(method = "allocateVulkanBlock", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/vma/Vma;vmaCreateBuffer(JLorg/lwjgl/vulkan/VkBufferCreateInfo;Lorg/lwjgl/util/vma/VmaAllocationCreateInfo;Ljava/nio/LongBuffer;Lorg/lwjgl/PointerBuffer;Lorg/lwjgl/util/vma/VmaAllocationInfo;)I"))
    private int polydium$withinBudgetFirst(long allocator, VkBufferCreateInfo bufferInfo, VmaAllocationCreateInfo allocInfo, LongBuffer buffer, PointerBuffer allocation, VmaAllocationInfo info, Operation<Integer> original) {
        return VmaPolicy.withinBudgetFirst(allocator, allocInfo.flags(), flags -> {
            allocInfo.flags(flags);
            return original.call(allocator, bufferInfo, allocInfo, buffer, allocation, info);
        });
    }
}
//?}
