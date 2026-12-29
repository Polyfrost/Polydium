package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/**
 * These have a path of their own for devices other than OpenGL's, so the mixin plugin makes their type checks tell them apart.
 */
@Pseudo
@Mixin(targets = {
        "net.mehvahdjukaar.polytone.content.shaders.GLHelper",
        "org.polyfrost.compose.minecraft.render.GpuBackend",
        "org.polyfrost.compose.minecraft.render.RenderTargetFbo",
        "org.polyfrost.polyplus.client.nameplate.material.NameplateMaterialBackend"
}, remap = false)
public class MixinVulkanBackendListNotOpenGl {
}
