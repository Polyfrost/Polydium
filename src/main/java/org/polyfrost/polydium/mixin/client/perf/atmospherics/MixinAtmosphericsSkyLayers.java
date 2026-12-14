package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 1.21.11 && < 26.2 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = LevelRenderer.class, priority = 1500)
public class MixinAtmosphericsSkyLayers {
    @Unique
    /^? if >= 26.1 {^/
    private static final String POLYDIUM$ATMOSPHERICS_SKY_MIXIN = "com.beash.ambientfog.mixin.WorldRendererMixin";
    /^?} else {^/
    /^private static final String POLYDIUM$ATMOSPHERICS_SKY_MIXIN = "com.beash.atmospherics.mixin.WorldRendererMixin";
    ^//^?}^/

    @TargetHandler(mixin = POLYDIUM$ATMOSPHERICS_SKY_MIXIN, name = "ambientfog$renderHorizonHazeLayer")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;debugQuads()Lnet/minecraft/client/renderer/rendertype/RenderType;"), require = 0, expect = 0)
    private static RenderType polydium$farAtmosphericsHaze(Operation<RenderType> original) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.farDebugQuads() : original.call();
    }

    @TargetHandler(mixin = POLYDIUM$ATMOSPHERICS_SKY_MIXIN, name = "ambientfog$renderCometLayer")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;debugQuads()Lnet/minecraft/client/renderer/rendertype/RenderType;"), require = 0, expect = 0)
    private static RenderType polydium$farAtmosphericsComets(Operation<RenderType> original) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.farDebugQuads() : original.call();
    }
}
*///?}
