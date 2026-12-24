package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.3 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.backend.vulkan.init.FeatureSet;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.Platform;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.vulkan.VulkanPipelineLibraries", remap = false)
public class MixinIrisAmdPipelineLibraries {
    @Unique
    private static final int POLYDIUM_AMD_VENDOR = 0x1002;

    // AMD's Windows driver crashes on graphics pipeline libraries. Iris compiles whole pipelines when the set is off.
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "NEW", target = "(Ljava/lang/String;Ljava/util/Set;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/vulkan/init/FeatureSet;"), require = 0)
    private static FeatureSet polydium$skipOnWindowsAmd(FeatureSet features) {
        return new FeatureSet(features.name(), features.extensions(), features.features(),
            device -> Platform.get() != Platform.WINDOWS || polydium$vendor(device) != POLYDIUM_AMD_VENDOR);
    }

    @Unique
    private static int polydium$vendor(VkPhysicalDevice device) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.calloc(stack);
            VK10.vkGetPhysicalDeviceProperties(device, properties);
            return properties.vendorID();
        }
    }
}
*///?}
