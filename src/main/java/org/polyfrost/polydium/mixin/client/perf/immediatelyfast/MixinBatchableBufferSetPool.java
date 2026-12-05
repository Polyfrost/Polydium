package org.polyfrost.polydium.mixin.client.perf.immediatelyfast;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
//? if < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReceiver;
import org.polyfrost.polydium.client.perf.BufferSetPool;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}
//? if < 26.2 && != 1.21.5 {
/*import com.llamalad7.mixinextras.sugar.Local;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;
*///?}
//? if = 1.21.5 {
/*import it.unimi.dsi.fastutil.objects.Reference2ObjectFunction;
import it.unimi.dsi.fastutil.objects.Reference2ObjectMap;
*///?}

@Pseudo
@Mixin(targets = "net.raphimc.immediatelyfast.feature.core.BatchableBufferSource", remap = false)
public abstract class MixinBatchableBufferSetPool {
    //? if < 26.2 {
    /*@Unique
    private final BufferSetPool polydium$sets = new BufferSetPool();
    *///?}

    //? if < 26.2 && != 1.21.5 {
    /*@ModifyArg(method = {"getBuffer", "method_73477"}, at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;"), index = 1, remap = false, require = 0)
    private Function<Object, Object> polydium$pooledSetFactory(Function<Object, Object> factory) {
        return this.polydium$sets;
    }

    @ModifyExpressionValue(method = "drawDirect", at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z"), remap = false, require = 0)
    private boolean polydium$releaseDrawnSet(boolean hasNext, @Local Set<?> buffers) {
        if (!hasNext) {
            this.polydium$sets.release(buffers);
        }
        return hasNext;
    }

    @ModifyReceiver(method = "close", at = @At(value = "INVOKE", target = "Ljava/util/Map;clear()V"), remap = false, require = 0)
    private Map<?, ?> polydium$releaseClearedSets(Map<?, ?> dynamicBuffers) {
        if (!dynamicBuffers.isEmpty()) {
            for (Object buffers : dynamicBuffers.values()) {
                this.polydium$sets.release(buffers);
            }
        }
        return dynamicBuffers;
    }
    *///?}

    //? if = 1.21.5 {
    /*@Unique
    private final Reference2ObjectFunction<Object, Object> polydium$setFactory = key -> this.polydium$sets.take();

    @ModifyArg(method = "getBuffer", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Reference2ObjectMap;computeIfAbsent(Ljava/lang/Object;Lit/unimi/dsi/fastutil/objects/Reference2ObjectFunction;)Ljava/lang/Object;"), index = 1, remap = false, require = 0)
    private Reference2ObjectFunction<Object, Object> polydium$pooledSetFactory(Reference2ObjectFunction<Object, Object> factory) {
        return this.polydium$setFactory;
    }

    @ModifyExpressionValue(method = "drawDirect", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Reference2ObjectMap;remove(Ljava/lang/Object;)Ljava/lang/Object;"), remap = false, require = 0)
    private Object polydium$releaseDrawnSet(Object buffers) {
        this.polydium$sets.release(buffers);
        return buffers;
    }

    @ModifyReceiver(method = "close", at = @At(value = "INVOKE", target = "Lit/unimi/dsi/fastutil/objects/Reference2ObjectMap;clear()V"), remap = false, require = 0)
    private Reference2ObjectMap<?, ?> polydium$releaseClearedSets(Reference2ObjectMap<?, ?> dynamicBuffers) {
        if (!dynamicBuffers.isEmpty()) {
            for (Object buffers : dynamicBuffers.values()) {
                this.polydium$sets.release(buffers);
            }
        }
        return dynamicBuffers;
    }
    *///?}
}
