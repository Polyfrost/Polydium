package org.polyfrost.polydium.irisvk.mixin.irisextra;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.polyfrost.polydium.iris.backend.PipelineState;
import org.polyfrost.polydium.irisvk.irisextra.ShadowFaceCulling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PipelineState.class, remap = false)
public class MixinPipelineState {
    @ModifyReturnValue(method = "cull", at = @At("RETURN"))
    private static boolean polydium$cullShadowTerrain(boolean original, RenderPipeline pipeline, boolean shadow) {
        return original || shadow && pipeline != null && pipeline.isCull() && ShadowFaceCulling.cullsPipeline(pipeline);
    }
}
