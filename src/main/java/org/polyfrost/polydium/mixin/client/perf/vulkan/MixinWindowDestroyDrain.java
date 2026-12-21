package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.platform.Window;
import org.polyfrost.polydium.client.perf.BackgroundDestroyer;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Window.class)
public abstract class MixinWindowDestroyDrain {
    @WrapMethod(method = "setMode")
    private void polydium$finishDestroysBeforeModeChange(Operation<Void> original) {
        BackgroundDestroyer.modeChanging();
        original.call();
    }
}
//?}
