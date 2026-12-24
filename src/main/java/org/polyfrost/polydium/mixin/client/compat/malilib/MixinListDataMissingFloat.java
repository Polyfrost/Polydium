package org.polyfrost.polydium.mixin.client.compat.malilib;

import java.util.ArrayList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "fi.dy.masa.malilib.util.data.tag.ListData", remap = false)
public abstract class MixinListDataMissingFloat {
    @Shadow
    @Final
    protected ArrayList<?> list;

    @Inject(method = "getFloatAt", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void polydium$defaultMissing(int index, CallbackInfoReturnable<Float> cir) {
        if (index >= this.list.size())
            cir.setReturnValue(0.0F);
    }
}
