package org.polyfrost.polydium.mixin.late;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = {
        "gg.essential.util.GpuTextureImpl",
        "gg.essential.gui.common.UI3DPlayer",
        "gg.essential.gui.screenshot.image.PixelBufferTexture",
        "gg.essential.gui.screenshot.providers.MinecraftWindowedTextureProviderKt",
        "gg.essential.universal.render.FboCacheFix"
}, remap = false)
public class MixinVulkanEssential {
}
