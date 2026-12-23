package org.polyfrost.polydium.mixin.client.perf.skyboxify;

//? if >= 1.21.11 {
import org.polyfrost.polydium.client.perf.SunMoonCull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skyboxify only gets here, right before the sun and moon, while a resource pack's own sky is up. It renamed the class in 3.6. */
@Pseudo
@Mixin(targets = {"btw.lowercase.skyboxify.skybox.renderer.SkyFeatureRenderer", "btw.lowercase.skyboxify.skybox.renderer.SkyboxRenderer"}, remap = false)
public class MixinSunMoonCullSkybox {
    @Inject(method = "endFrame", at = @At("HEAD"), require = 0)
    private void polydium$customSky(CallbackInfo ci) {
        SunMoonCull.customSky();
    }
}
//?}
