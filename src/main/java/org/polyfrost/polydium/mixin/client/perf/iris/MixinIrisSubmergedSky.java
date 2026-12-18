package org.polyfrost.polydium.mixin.client.perf.iris;

//? if >= 26.4 {
import net.irisshaders.iris.Iris;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LevelRenderer.class)
public class MixinIrisSubmergedSky {
    @Inject(method = "shouldRenderSky", at = @At("RETURN"), cancellable = true)
    private void polydium$noSkyWhenSubmerged(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !Iris.isPackInUseQuick()
                && Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.fogType != FogType.NONE) {
            cir.setReturnValue(false);
        }
    }
}
//?}
