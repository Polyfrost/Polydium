package org.polyfrost.polydium.mixin.client.perf.shine;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

//? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3 {
/*import com.mojang.blaze3d.pipeline.RenderPipeline;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
*///?}

@Pseudo
@Mixin(targets = {"com.bloom.client.experimental.render.ShineNightSkyNoiseRenderer", "com.bloom.client.experimental.render.ShineWorldHazeMesh", "com.bloom.client.experimental.render.ProceduralCloudVeilRenderer"}, remap = false)
public class MixinShineSkyLayers {
    //? if >= 1.21.11 && < 26.1 || >= 26.2 && < 26.3 {
    /*@ModifyArg(method = {"draw", "drawMesh"}, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;setPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)V"), require = 0, expect = 0)
    private static RenderPipeline polydium$farShineLayers(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline;
    }
    *///?}
}
