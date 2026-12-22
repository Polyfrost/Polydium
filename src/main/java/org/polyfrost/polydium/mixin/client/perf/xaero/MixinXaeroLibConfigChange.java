package org.polyfrost.polydium.mixin.client.perf.xaero;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.polydium.client.perf.XaeroConfigMemo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "xaero.lib.common.config.Config", remap = false)
public abstract class MixinXaeroLibConfigChange {
    @ModifyExpressionValue(method = "set", at = @At(value = "INVOKE", target = "Ljava/util/Objects;equals(Ljava/lang/Object;Ljava/lang/Object;)Z"), remap = false, require = 0, expect = 0)
    private boolean polydium$dropMemo(boolean unchanged) {
        if (!unchanged) {
            XaeroConfigMemo.configChanged();
        }
        return unchanged;
    }
}
