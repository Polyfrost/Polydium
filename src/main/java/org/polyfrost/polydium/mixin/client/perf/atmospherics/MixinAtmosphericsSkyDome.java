package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(value = SkyRenderer.class, priority = 1500)
public class MixinAtmosphericsSkyDome {
    @ModifyReturnValue(method = "getPipeline()Lcom/mojang/blaze3d/pipeline/RenderPipeline;", at = @At("RETURN"), require = 0, expect = 0)
    private static RenderPipeline polydium$farAtmosphericsDome(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline;
    }

    @ModifyExpressionValue(method = "ambientfog$renderColoredStars", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/SkyRenderer;ATMOSPHERICS_COLORED_STAR_PIPELINE:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"), require = 0, expect = 0)
    private RenderPipeline polydium$farAtmosphericsColoredStars(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline;
    }
}
//?}
