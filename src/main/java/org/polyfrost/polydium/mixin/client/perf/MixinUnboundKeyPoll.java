package org.polyfrost.polydium.mixin.client.perf;

//? if < 26.3 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.InputConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/^*
 * Mods that check whether a keybind is "physically down" (PolySprint, wWaypoints, ...) pass the bound key's
 * code straight to {@code InputConstants.isKeyDown}. For an unbound keybind that code is -1, so GLFW raises
 * GLFW_INVALID_ENUM and vanilla logs three error lines, every tick the mod polls. GLFW returns "released" for it
 * anyway, so answer that up front and skip the native call and the log spam.
 ^/
@Mixin(InputConstants.class)
public abstract class MixinUnboundKeyPoll {
    @AllowInjector.CancellableInject(reason = "Gives the same answer as GLFW; other mods' hooks at HEAD must still see the key")
    @Inject(method = "isKeyDown", at = @At("HEAD"), cancellable = true)
    private static void polydium$unboundKeyIsUp(CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) int key) {
        if (key < 0) {
            cir.setReturnValue(false);
        }
    }
}
*///?}
