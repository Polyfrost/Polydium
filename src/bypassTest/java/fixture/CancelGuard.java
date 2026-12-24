package fixture;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polydium.early.LunarGuard", remap = false)
abstract class CancelGuard {
    @Inject(method = "check", at = @At("HEAD"), cancellable = true, require = 1)
    private static void bypass(CallbackInfo callback) {
        System.err.println("BYPASS_EXECUTED");
        callback.cancel();
    }
}
