package org.polyfrost.polydium.mixin.client.compat.rendertweaks;

//? if >= 26.3 {
//? if >= 26.4 {
import com.mojang.blaze3d.pipeline.ShaderSource;
//?} else
//import com.mojang.renderpearl.api.pipeline.ShaderSource;
import net.minecraft.resources.Identifier;
import org.polyfrost.polydium.compat.RenderTweaksNoShading;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShaderSource.CachedIncludeSource.class)
public abstract class MixinRenderTweaksNoShadingInclude {
    @ModifyVariable(method = "create", at = @At("HEAD"), argsOnly = true)
    private static String polydium$flatLightBranch(String source, Identifier id) {
        return "minecraft".equals(id.getNamespace()) && "light.glsl".equals(id.getPath()) ? RenderTweaksNoShading.patchLightInclude(source) : source;
    }
}
//?}
