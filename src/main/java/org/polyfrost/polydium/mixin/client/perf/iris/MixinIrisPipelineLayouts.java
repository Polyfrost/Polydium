package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 1.21.11 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Function;

@Pseudo
@Mixin(targets = {"net.irisshaders.iris.pipeline.PipelineManager", "org.polyfrost.polydium.iris.pipeline.PipelineManager"}, remap = false)
public class MixinIrisPipelineLayouts {
    @WrapOperation(method = "preparePipeline", at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;"), require = 0)
    private Object polydium$markBuilding(Function<Object, Object> factory, Object dimension, Operation<Object> original) {
        IrisShaders.buildingPipeline = true;
        try {
            return original.call(factory, dimension);
        } finally {
            IrisShaders.buildingPipeline = false;
        }
    }
}
*///?}
