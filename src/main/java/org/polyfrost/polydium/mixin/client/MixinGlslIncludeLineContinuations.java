package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.mojang.renderpearl.api.pipeline.ShaderSource;
import org.polyfrost.polydium.client.GlslLines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShaderSource.CachedIncludeSource.class)
public abstract class MixinGlslIncludeLineContinuations {
    @ModifyVariable(method = "create", at = @At("HEAD"), argsOnly = true)
    private static String polydium$joinContinuations(String source) {
        return GlslLines.joinContinuations(source);
    }
}
//?}
