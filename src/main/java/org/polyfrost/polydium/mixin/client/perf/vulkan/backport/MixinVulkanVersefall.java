package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = {
    "com.spotifyclient.compat.Gpu",
    "com.spotifyclient.compat.Shader",
    "com.spotifyclient.compat.Mesh",
    "com.spotifyclient.render.fx.HandFx",
    "com.spotifyclient.render.GlassRenderer"
}, remap = false)
public class MixinVulkanVersefall {
}
