package org.polyfrost.polydium.mixin.client.perf.immediatelyfast;

//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.core.BatchableBufferSource", remap = false)
public abstract class MixinBatchableBufferLookup {
    @Unique
    private Object polydium$found;

    @WrapOperation(method = {"getBuffer", "method_73477"}, at = @At(value = "INVOKE", target = "Ljava/util/Map;containsKey(Ljava/lang/Object;)Z"), remap = false, require = 0, expect = 0)
    private boolean polydium$findBuffers(Map<?, ?> buffers, Object renderType, Operation<Boolean> original) {
        this.polydium$found = buffers.get(renderType);
        return this.polydium$found != null;
    }

    @WrapOperation(method = {"getBuffer", "method_73477"}, at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"), remap = false, require = 0, expect = 0)
    private Object polydium$useFoundBuffers(Map<?, ?> buffers, Object renderType, Operation<Object> original) {
        Object found = this.polydium$found;
        this.polydium$found = null;
        return found != null ? found : original.call(buffers, renderType);
    }
}
*///?}
