package org.polyfrost.polydium.mixin.client.compat.rendertweaks;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.polydium.compat.RenderTweaksNoShading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"net.irisshaders.iris.pipeline.fallback.ShaderSynthesizer", "org.polyfrost.polydium.iris.pipeline.fallback.ShaderSynthesizer"}, remap = false)
public abstract class MixinRenderTweaksNoShadingIris {
    @ModifyReturnValue(method = "vsh", at = @At("RETURN"), require = 0)
    private static String polydium$flatLightBranch(String source) {
        return RenderTweaksNoShading.patchIrisFallback(source);
    }
}
//?}
