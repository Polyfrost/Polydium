package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MixinModelInstancingFrame {
    @Inject(method = "runTick", at = @At("HEAD"))
    private void polydium$beginInstancingFrame(CallbackInfo ci) {
        ModelInstancing.beginFrame();
    }
}
//?}
