package org.polyfrost.polydium.mixin.client.perf.opengl;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.opengl.VertexArrayCache;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.Map;

@Mixin(targets = {"com.mojang.blaze3d.opengl.VertexArrayCache$Separate", "com.mojang.blaze3d.opengl.VertexArrayCache$Emulated"})
public abstract class MixinVertexArrayLookup {
    @Unique
    private Object @Nullable [] polydium$lastBindings;
    @Unique
    private @Nullable Object polydium$lastArray;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "bindVertexArray", at = @At(value = "INVOKE", target = "Ljava/util/Arrays;asList([Ljava/lang/Object;)Ljava/util/List;"))
    private @Nullable List<?> polydium$skipKey(Object[] bindings, Operation<List<?>> original) {
        return bindings == polydium$lastBindings ? null : original.call((Object) bindings);
    }

    @WrapOperation(method = "bindVertexArray", at = @At(value = "INVOKE", target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"))
    private @Nullable Object polydium$reuseLast(Map<?, ?> cache, Object key, Operation<Object> original, VertexFormat[] bindings) {
        if (key == null) {
            return polydium$lastArray;
        }

        Object array = original.call(cache, key);
        if (array != null) {
            polydium$lastBindings = bindings;
            polydium$lastArray = array;
        }

        return array;
    }

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "bindVertexArray", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_glBindVertexArray(I)V", ordinal = 1))
    private void polydium$inline$bindIfChanged(int id, Operation<Void> original, VertexFormat[] bindings, GpuBufferSlice[] buffers, VertexArrayCache.VertexArray lastBound) {
        if (lastBound != polydium$lastArray) {
            original.call(id);
        }
    }
}
*///?}
