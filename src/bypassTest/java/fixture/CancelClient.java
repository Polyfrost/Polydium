package fixture;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "org.polyfrost.polydium.client.PolydiumClient", remap = false)
abstract class CancelClient {
    @Inject(method = "onInitializeClient", at = @At("HEAD"), cancellable = true, require = 1)
    private void bypass(CallbackInfo callback) {
        System.err.println("BYPASS_EXECUTED");
        callback.cancel();
    }
}
