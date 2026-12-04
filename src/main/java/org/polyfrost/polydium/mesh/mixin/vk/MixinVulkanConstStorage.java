package org.polyfrost.polydium.mesh.mixin.vk;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanConst;
//?} else
/*import org.polyfrost.polydium.vulkan.VulkanConst;*/
import org.lwjgl.vulkan.VK10;
import org.polyfrost.polydium.mesh.vk.VkMeshDevice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(VulkanConst.class)
public abstract class MixinVulkanConstStorage {
    @ModifyReturnValue(method = "bufferUsageToVk", at = @At("RETURN"))
    private static int polydium$meshStorage(int vkUsage, int usage) {
        return (usage & VkMeshDevice.USAGE_STORAGE) != 0 ? vkUsage | VK10.VK_BUFFER_USAGE_STORAGE_BUFFER_BIT : vkUsage;
    }
}
//?}
