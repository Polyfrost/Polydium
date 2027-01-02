package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds", remap = false)
public abstract class MixinBobbyClosedWorlds {
    @Unique
    private boolean polydium$closed;

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$markClosed(CallbackInfo ci) {
        this.polydium$closed = true;
    }

    @AllowInjector.OriginalCall(reason = "Runs every frame, and a cancellable @Inject would allocate a callback each time")
    @WrapMethod(method = "update")
    private boolean polydium$inline$stopMergingWhenClosed(Operation<Boolean> original) {
        return !this.polydium$closed && original.call();
    }
}
