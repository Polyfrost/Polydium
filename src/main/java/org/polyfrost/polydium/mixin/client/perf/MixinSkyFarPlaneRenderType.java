package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.5 && < 1.21.10 {
/*import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(targets = "net.minecraft.client.renderer.RenderType$CompositeRenderType")
public abstract class MixinSkyFarPlaneRenderType {
    @ModifyArg(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/renderpearl/api/pipeline/RenderPipeline;)V"))
    private RenderPipeline polydium$farSky(RenderPipeline pipeline) {
        if (!SkyFarPlane.isDrawing()) {
            return pipeline;
        }
        if (pipeline == RenderPipelines.CELESTIAL) {
            return SkyFarPlane.Pipelines.CELESTIAL;
        }
        return pipeline == RenderPipelines.SUNRISE_SUNSET ? SkyFarPlane.Pipelines.SUNRISE_SUNSET : pipeline;
    }
}
*///?}
