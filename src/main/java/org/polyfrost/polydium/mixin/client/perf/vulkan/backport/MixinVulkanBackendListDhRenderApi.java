package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "com.seibel.distanthorizons.common.wrappers.minecraft.MinecraftRenderWrapper",
    "com.seibel.distanthorizons.common.render.blaze.BlazeDhRenderApiDefinition"
}, remap = false)
public class MixinVulkanBackendListDhRenderApi {
    @Unique
    private static Object polydium$vulkan;

    // DH builds before 26.2 hardcode OPEN_GL for both Minecraft and their Blaze3D renderer; on Polydium's Vulkan both run on Vulkan,
    // and Iris's DH renderer is only accepted when Minecraft reports VULKAN
    @Inject(method = {"getMcRenderingApi", "getRenderApi"}, at = @At("HEAD"), cancellable = true, require = 0)
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void polydium$vulkanApi(CallbackInfoReturnable<Object> cir) throws ClassNotFoundException {
        if (!VulkanActive.active)
            return;
        if (polydium$vulkan == null)
            polydium$vulkan = Enum.valueOf((Class) Class.forName("com.seibel.distanthorizons.api.enums.config.EDhApiRenderingApi"), "VULKAN");
        cir.setReturnValue(polydium$vulkan);
    }
}
