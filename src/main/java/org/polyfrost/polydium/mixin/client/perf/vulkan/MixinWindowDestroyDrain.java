package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.Window;
import org.polyfrost.polydium.client.perf.BackgroundDestroyer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class MixinWindowDestroyDrain {
    @Inject(method = "setMode", at = @At("HEAD"))
    private void polydium$finishDestroysBeforeModeChange(CallbackInfo ci) {
        BackgroundDestroyer.modeChanging((Window) (Object) this);
    }
}
//?}
