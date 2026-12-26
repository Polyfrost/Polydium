package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 1.21.5 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

@Mixin(value = {LevelRenderer.class, SkyRenderer.class}, priority = 1500)
public class MixinAtmosphericsSkyPipeline {
    @ModifyReturnValue(method = "ambientfog$getPipeline", at = @At("RETURN"), require = 0, expect = 0)
    private static RenderPipeline polydium$farAtmosphericsPipeline(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline;
    }
}
//?}
