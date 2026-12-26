package org.polyfrost.polydium.mixin.client.perf.atmospherics;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.11 && < 26.2 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = SkyRenderer.class, priority = 1500)
public class MixinAtmosphericsStars {
    @WrapOperation(method = "ambientfog$renderColoredStars", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;debugQuads()Lnet/minecraft/client/renderer/rendertype/RenderType;"), require = 0, expect = 0)
    private @Nullable RenderType polydium$farAtmosphericsStars(Operation<RenderType> original) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.farDebugQuads() : original.call();
    }
}
*///?}
