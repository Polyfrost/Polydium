package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 26.1 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SkyRenderer.class, priority = 1500)
public class MixinAtmosphericsCelestial {
    @ModifyExpressionValue(method = "ambientfog$renderCelestialOverlay", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/RenderPipelines;CELESTIAL:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"), require = 0, expect = 0)
    private RenderPipeline polydium$farAtmosphericsCelestial(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.celestial() : pipeline;
    }
}
*///?}
