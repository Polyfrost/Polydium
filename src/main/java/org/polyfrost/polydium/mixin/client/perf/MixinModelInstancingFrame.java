package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class MixinModelInstancingFrame {
    // After the ticks and reloads of this frame, either of which can switch shaders, and before its first mob
    @Inject(method = /*? if >= 26.1 {*/"extract"/*?} else {*//*"render"*//*?}*/, at = @At("HEAD"))
    private void polydium$beginInstancingFrame(CallbackInfo ci) {
        ModelInstancing.beginFrame();
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$closeInstancing(CallbackInfo ci) {
        ModelInstancing.close();
    }
}
//?}
