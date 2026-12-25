package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.gizmos.Gizmos;
import org.polyfrost.polydium.client.perf.GizmoCollectorCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(Gizmos.TemporaryCollection.class)
public class MixinGizmoCollectorCacheTemporary {
    @AllowInjector.OriginalCall(reason = "Returns the cached collector; the ThreadLocal lookup it replaces is the cost")
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;get()Ljava/lang/Object;"))
    private @Nullable Object polydium$cachedCollector(ThreadLocal<?> collector, Operation<Object> original) {
        return GizmoCollectorCache.get(collector);
    }

    @WrapOperation(method = "close", at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;set(Ljava/lang/Object;)V"))
    private void polydium$restoreCollector(ThreadLocal<?> collector, Object value, Operation<Void> original) {
        original.call(collector, value);
        GizmoCollectorCache.set(value);
    }
}
//?}
