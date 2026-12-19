package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.3 && < 26.4 {
/*import com.mojang.renderpearl.backend.opengl.GlSurface;
import org.polyfrost.polydium.client.perf.GlMinimized;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlSurface.class)
public abstract class MixinGlMinimizedSwap {
    @Inject(method = "present", at = @At("HEAD"), cancellable = true)
    private void polydium$skipSwapWhileMinimized(CallbackInfo ci) {
        if (GlMinimized.isMinimized())
            ci.cancel();
    }
}
*///?}
