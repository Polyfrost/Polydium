package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.pipeline.variant.ParticleRenderPipelineVariant;
import java.util.function.Function;
//?} else {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.particle.SingleQuadParticle;
*///?}
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import net.minecraft.client.renderer.feature.QuadParticleFeatureRenderer;
import net.minecraft.client.renderer.oit.OitStage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(QuadParticleFeatureRenderer.class)
public class MixinParticleOitFallback {
    //? if >= 26.4 {
    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @AllowInjector.OriginalCall(reason = "Compares the stage's pipeline with the no-stage one to spot a missing OIT pipeline")
    @WrapOperation(method = "drawLayers", at = @At(value = "INVOKE", target = "Ljava/util/function/Function;apply(Ljava/lang/Object;)Ljava/lang/Object;"))
    private static Object polydium$fallbackOitPipeline(Function<?, ?> provider, Object stage, Operation<Object> original) {
        Object pipeline = original.call(provider, stage);
        if (stage instanceof OitStage oitStage && (pipeline == null || pipeline == original.call(provider, null))) {
            return RenderPipelines.particle(new RenderPipelines.ParticleParameters(ParticleRenderPipelineVariant.TRANSLUCENT, oitStage));
        }
        return pipeline;
    }
    //?} else {
    /*@Inject(method = "getOitPipeline", at = @At("HEAD"), cancellable = true)
    private static void polydium$fallbackOitPipeline(OitStage stage, SingleQuadParticle.Layer layer, CallbackInfoReturnable<RenderPipeline> cir) {
        if (layer.oitPipelineSet() == null) {
            cir.setReturnValue(RenderPipelines.OIT_PARTICLE.getPipeline(stage));
        }
    }
    *///?}
}
//?}
