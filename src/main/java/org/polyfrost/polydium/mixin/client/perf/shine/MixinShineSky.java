package org.polyfrost.polydium.mixin.client.perf.shine;

//? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = SkyRenderer.class, priority = 1500)
public class MixinShineSky {
    @ModifyArg(method = "shine$renderSmoothSkySphereBuffer", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"), require = 0, expect = 0)
    private RenderPipeline polydium$farShineSphere(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline;
    }

    @ModifyArg(
            method = {"shine$renderCelestialOverlay", "shine$renderProceduralShootingStarBuffer", "shine$renderShootingStarTrailBuffer", "shine$renderAuroraBuffer"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"),
            require = 0, expect = 0
    )
    private RenderPipeline polydium$farShineSky(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline;
    }

    @ModifyArg(method = "renderSun", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"), require = 0, expect = 0)
    private RenderPipeline polydium$farShineSun(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() && "shine".equals(pipeline.getLocation().getNamespace()) ? SkyFarPlane.far(pipeline) : pipeline;
    }
}
*///?}
