package org.polyfrost.polydium.mixin.client;

//? if >= 26.2 {
import com.mojang.renderpearl.frontend.shaders.GlslCompiler;
import org.polyfrost.polydium.client.GlslLines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GlslCompiler.class)
public abstract class MixinGlslLineContinuations {
    //? if >= 26.3 {
    @ModifyVariable(method = "compileToSpv", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    //?} else {
    /*@ModifyVariable(method = "createIntermediary", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    *///?}
    private String polydium$joinContinuations(String source) {
        return GlslLines.joinContinuations(source);
    }
}
//?}
