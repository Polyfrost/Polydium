package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = {
        "journeymap.client.texture.gl.GlRegionTexture",
        "journeymap.client.texture.gl.GlMaskedTexture",
        "journeymap.client.render.RenderWrapper",
        "journeymap.client.render.JMRenderTypes",
        "journeymap.client.texture.RegionTexture",
        "journeymap.client.texture.LodTexture",
        "journeymap.client.task.main.ExpireTextureTask"
}, remap = false)
public class MixinVulkanJourneyMap {

    @AllowInjector.CancellableInject(reason = "Replaces JourneyMap's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "createTexture", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$createTexture(String label, int usage, TextureFormat format, int width, int height, int depthOrLayers, int mipLevels, CallbackInfoReturnable<GpuTexture> cir) {
        if (VulkanActive.active) cir.setReturnValue(RenderSystem.getDevice().createTexture(label, usage, format, width, height, depthOrLayers, mipLevels));
    }

    @AllowInjector.CancellableInject(reason = "Replaces JourneyMap's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = {"enableBlend", "disableBlend", "blendFuncSeparate", "blendFunc", "enableDepthTest", "disableDepthTest", "texParameter",
            "activeTexture", "bindTexture", "clear", "depthFunc", "texSubImage2D", "clearDepth"}, at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$skipGl(CallbackInfo ci) {
        if (VulkanActive.active) ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "Replaces JourneyMap's raw OpenGL calls, which crash on the Vulkan backend")
    @Inject(method = "deleteTexture(I)Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$deleteTexture(int textureId, CallbackInfoReturnable<Boolean> cir) {
        if (VulkanActive.active) cir.setReturnValue(true);
    }
}
