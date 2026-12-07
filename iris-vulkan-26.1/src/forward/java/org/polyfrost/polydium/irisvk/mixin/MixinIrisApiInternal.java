package org.polyfrost.polydium.irisvk.mixin;

import net.irisshaders.iris.api.v0.IrisApiInternal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Points stock {@code IrisApi.getInstance()} at our implementation, which implements the stock API interfaces.
 */
@Mixin(value = IrisApiInternal.class, remap = false)
public class MixinIrisApiInternal {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE", target = "Ljava/lang/Class;forName(Ljava/lang/String;)Ljava/lang/Class;"))
    private static String polydium$forwardImpl(String name) {
        return "org.polyfrost.polydium.iris.apiimpl.IrisApiV0Impl";
    }
}
