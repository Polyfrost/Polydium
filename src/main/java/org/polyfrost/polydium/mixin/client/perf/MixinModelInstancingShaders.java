package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.ShaderManager;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShaderManager.class)
public abstract class MixinModelInstancingShaders {
    //? if >= 26.3 {
    @Inject(method = "apply", at = @At("TAIL"))
    //?} else {
    /*@Inject(method = "apply(Lnet/minecraft/client/renderer/ShaderManager$Configs;Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/util/profiling/ProfilerFiller;)V", at = @At("TAIL"))
    *///?}
    private void polydium$checkInstancingShaders(CallbackInfo ci) {
        ModelInstancing.resourcesReloaded();
    }
}
//?}
