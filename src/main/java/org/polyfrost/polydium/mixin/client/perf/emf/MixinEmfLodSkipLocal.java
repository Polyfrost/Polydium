package org.polyfrost.polydium.mixin.client.perf.emf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.polydium.client.perf.EmfLodSkipLocal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "traben.entity_model_features.utils.EMFLODHandler", remap = false)
public abstract class MixinEmfLodSkipLocal {
    @ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;withInitial(Ljava/util/function/Supplier;)Ljava/lang/ThreadLocal;"), remap = false, require = 0, expect = 0)
    private static ThreadLocal<Boolean> polydium$cheapClear(ThreadLocal<Boolean> original) {
        return new EmfLodSkipLocal();
    }
}
