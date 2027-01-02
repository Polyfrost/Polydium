package org.polyfrost.polydium.irisvk.mixin.irisextra;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.iris.pipeline.IrisRenderingPipeline;
import org.polyfrost.polydium.iris.shadows.ShadowRenderTargets;
import org.polyfrost.polydium.iris.shadows.ShadowRenderer;
import org.polyfrost.polydium.irisvk.irisextra.ShadowCache;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = IrisRenderingPipeline.class, remap = false)
public class MixinIrisRenderingPipeline {
    @Shadow
    @Final
    private ShadowRenderer shadowRenderer;

    @ModifyExpressionValue(method = "beginLevelRendering", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, ordinal = 0,
            target = "Lorg/polyfrost/polydium/iris/pipeline/IrisRenderingPipeline;shadowRenderTargets:Lorg/polyfrost/polydium/iris/shadows/ShadowRenderTargets;"))
    private ShadowRenderTargets polydium$keepCachedShadows(ShadowRenderTargets original) {
        return this.shadowRenderer == null || ((ShadowCache) this.shadowRenderer).polydium$beginFrame() ? original : null;
    }
}
