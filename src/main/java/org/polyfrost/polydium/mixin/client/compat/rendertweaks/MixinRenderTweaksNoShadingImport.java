package org.polyfrost.polydium.mixin.client.compat.rendertweaks;

//? if >= 1.21.11 && < 26.1 {
/*import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.polyfrost.polydium.compat.RenderTweaksNoShading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.minecraft.client.renderer.ShaderManager$1")
public abstract class MixinRenderTweaksNoShadingImport {
    @ModifyReturnValue(method = "applyImport", at = @At("RETURN"))
    private String polydium$flatLightBranch(String source) {
        return RenderTweaksNoShading.patchLightInclude(source);
    }
}
*///?}
