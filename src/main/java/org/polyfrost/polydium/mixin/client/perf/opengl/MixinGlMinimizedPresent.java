package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import org.polyfrost.polydium.client.perf.GlMinimized;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlMinimizedPresent {
    @Inject(method = "presentTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$skipPresentWhileMinimized(CallbackInfo ci) {
        if (GlMinimized.isMinimized())
            ci.cancel();
    }
}
//?}
