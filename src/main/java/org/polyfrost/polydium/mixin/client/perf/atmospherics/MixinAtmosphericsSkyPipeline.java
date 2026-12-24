package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 1.21.5 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = {LevelRenderer.class, SkyRenderer.class}, priority = 1500)
public class MixinAtmosphericsSkyPipeline {
    @Inject(method = "ambientfog$getPipeline", at = @At("RETURN"), cancellable = true, require = 0, expect = 0)
    private static void polydium$farAtmosphericsPipeline(CallbackInfoReturnable<RenderPipeline> cir) {
        if (SkyFarPlane.isDrawing()) {
            cir.setReturnValue(SkyFarPlane.far(cir.getReturnValue()));
        }
    }
}
//?}
