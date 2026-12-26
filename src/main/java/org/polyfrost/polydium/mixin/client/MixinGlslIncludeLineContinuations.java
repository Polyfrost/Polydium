package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource;
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource;
import org.polyfrost.polydium.client.GlslLines;
import org.polyfrost.polydium.client.VulkanGlslCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShaderSource.CachedIncludeSource.class)
public abstract class MixinGlslIncludeLineContinuations {
    @ModifyVariable(method = "create", at = @At("HEAD"), argsOnly = true)
    private static String polydium$joinContinuations(String source) {
        return VulkanGlslCompat.patch(GlslLines.joinContinuations(source));
    }
}
//?}
