package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.renderer.ShaderManager;
import org.polyfrost.polydium.client.perf.VignetteSkip;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Has VignetteSkip look again at whose shader draws the vignette once newly loaded shaders are in use.
 */
@Mixin(ShaderManager.class)
public abstract class MixinVignetteSkipReload {
    //? if >= 26.3 {
    @Inject(method = "apply", at = @At("TAIL"))
    //?} else {
    /*@Inject(method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    *///?}
    private void polydium$shadersReloaded(CallbackInfo ci) {
        VignetteSkip.shadersReloaded();
    }
}
//?}
