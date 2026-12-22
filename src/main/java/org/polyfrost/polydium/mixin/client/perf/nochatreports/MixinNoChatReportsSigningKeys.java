package org.polyfrost.polydium.mixin.client.perf.nochatreports;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.polydium.client.perf.NoChatReportsKeys;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

@Pseudo
@Mixin(targets = "com.aizistral.nochatreports.common.NCRClient", remap = false)
public abstract class MixinNoChatReportsSigningKeys {
    @WrapMethod(method = "areSigningKeysPresent", remap = false, require = 0, expect = 0)
    private static boolean polydium$awaitDeferredKeys(Operation<Boolean> original) {
        Boolean present = NoChatReportsKeys.present();
        return present != null ? present : original.call();
    }
}
