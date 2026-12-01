package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import net.minecraft.util.Util;
import org.lwjgl.vulkan.EXTFullScreenExclusive;
import org.polyfrost.polydium.client.perf.BorderlessPresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Set;

@Mixin(VulkanBackend.class)
public abstract class MixinVulkanBorderlessDevice {
    @Unique
    private static final FeatureSet polydium$FULL_SCREEN_EXCLUSIVE =
        new FeatureSet("Full Screen Exclusive Control", Set.of(EXTFullScreenExclusive.VK_EXT_FULL_SCREEN_EXCLUSIVE_EXTENSION_NAME), Set.of());

    @ModifyExpressionValue(
        method = "createDevice(Lcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanFeatureSets;optionalFeatureSets()Ljava/util/Set;")
    )
    private Set<FeatureSet> polydium$addFullScreenExclusive(Set<FeatureSet> optional) {
        if (Util.getPlatform() == Util.OS.WINDOWS)
            optional.add(polydium$FULL_SCREEN_EXCLUSIVE);
        return optional;
    }

    @ModifyArg(
        method = "createDevice(Lcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;",
        at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanDevice;<init>(Lcom/mojang/renderpearl/backend/vulkan/VulkanInstance;Lcom/mojang/renderpearl/backend/vulkan/VulkanPhysicalDevice;Lcom/mojang/renderpearl/backend/vulkan/init/FeatureSet;Lorg/lwjgl/vulkan/VkDevice;JLcom/mojang/renderpearl/backend/vulkan/checkpoints/CheckpointExtension;)V"),
        index = 2
    )
    private FeatureSet polydium$recordFullScreenExclusive(FeatureSet enabled) {
        BorderlessPresent.deviceSupported = enabled.extensions().contains(EXTFullScreenExclusive.VK_EXT_FULL_SCREEN_EXCLUSIVE_EXTENSION_NAME);
        return enabled;
    }
}
//?}
