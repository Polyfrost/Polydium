package org.polyfrost.polydium.mixin.client.perf.healthindicators;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

// HealthIndicators builds a new RenderType for every heart. It only holds the texture id, so it stays valid across reloads.
@Pseudo
@Mixin(targets = "io.github.itzispyder.healthindicators.render.Renderer", remap = false)
public abstract class MixinHealthIndicatorsRenderType {
    @Unique
    private static final Map<Object, Object> polydium$renderTypes = new HashMap<>();

    @WrapOperation(method = "drawHeart", at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;", remap = false), remap = false, require = 0, expect = 0)
    private static Object polydium$reuseRenderType(Function<?, ?> factory, Object texture, Operation<Object> original) {
        Object renderType = polydium$renderTypes.get(texture);
        if (renderType == null) {
            renderType = original.call(factory, texture);
            polydium$renderTypes.put(texture, renderType);
        }
        return renderType;
    }
}
