package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import org.lwjgl.PointerBuffer;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocatorCreateInfo;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkDevice;
import org.polyfrost.polydium.client.perf.VmaPolicy;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
//? if >= 26.3 {
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import java.util.Set;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?} else {
/*import com.mojang.blaze3d.vulkan.VulkanPhysicalDevice;
import java.util.Collection;
import java.util.Set;
*///?}

@Mixin(VulkanBackend.class)
public abstract class MixinVmaAllocatorPolicy {
    //? if >= 26.3 {
    @Unique
    private static final FeatureSet polydium$MEMORY_BUDGET = new FeatureSet("Memory Budget", Set.of(VmaPolicy.MEMORY_BUDGET_EXTENSION), Set.of(), VmaPolicy::budgetMode);

    @Inject(
        //? if >= 26.4 {
        method = "createDevice(Ljava/lang/String;ILcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
        //?} else
        /*method = "createDevice(Lcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",*/
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;findPhysicalDevice(Lcom/mojang/renderpearl/backend/vulkan/VulkanInstance;Ljava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;")
    )
    private void polydium$addMemoryBudget(CallbackInfoReturnable<GpuDevice> cir, @Local(ordinal = 2) Set<FeatureSet> optional) {
        optional.add(polydium$MEMORY_BUDGET);
    }
    //?} else {
    /*@WrapOperation(
        method = "createDevice(JLcom/mojang/blaze3d/shaders/ShaderSource;Lcom/mojang/blaze3d/shaders/GpuDebugOptions;Ljava/lang/Runnable;)Lcom/mojang/blaze3d/systems/GpuDevice;",
        at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vulkan/VulkanBackend;createDevice(Ljava/util/Collection;Lcom/mojang/blaze3d/vulkan/VulkanPhysicalDevice;Ljava/util/Set;)Lorg/lwjgl/vulkan/VkDevice;")
    )
    private VkDevice polydium$addMemoryBudget(Collection<String> extensions, VulkanPhysicalDevice physicalDevice, Set<?> features, Operation<VkDevice> original) {
        if (physicalDevice.hasDeviceExtension(VmaPolicy.MEMORY_BUDGET_EXTENSION) && VmaPolicy.budgetMode(physicalDevice.vkPhysicalDevice())) {
            extensions.add(VmaPolicy.MEMORY_BUDGET_EXTENSION);
        }
        return original.call(extensions, physicalDevice, features);
    }
    *///?}

    @WrapOperation(method = "createVma", at = @At(value = "INVOKE", target = "Lorg/lwjgl/util/vma/Vma;vmaCreateAllocator(Lorg/lwjgl/util/vma/VmaAllocatorCreateInfo;Lorg/lwjgl/PointerBuffer;)I"))
    private static int polydium$smallerBlocks(VmaAllocatorCreateInfo createInfo, PointerBuffer allocator, Operation<Integer> original, @Local(argsOnly = true) VkDevice device) {
        createInfo.preferredLargeHeapBlockSize(VmaPolicy.BLOCK_BYTES);
        if (device.getCapabilities().VK_EXT_memory_budget) {
            createInfo.flags(createInfo.flags() | Vma.VMA_ALLOCATOR_CREATE_EXT_MEMORY_BUDGET_BIT);
        }
        int result = original.call(createInfo, allocator);
        if (result == VK10.VK_SUCCESS) {
            VmaPolicy.allocatorCreated(allocator.get(0));
        }
        return result;
    }
}
//?}
