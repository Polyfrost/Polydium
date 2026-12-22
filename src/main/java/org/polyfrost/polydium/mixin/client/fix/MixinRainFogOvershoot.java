package org.polyfrost.polydium.mixin.client.fix;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.fog.environment.AtmosphericFogEnvironment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// fixes MC-298558
@Mixin(AtmosphericFogEnvironment.class)
public abstract class MixinRainFogOvershoot {
    @ModifyExpressionValue(method = "updateRainFogState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/DeltaTracker;getGameTimeDeltaTicks()F"))
    private float polydium$limitRainFogStep(float deltaTicks) {
        // vanilla moves the fog by deltaTicks * 0.2 of the way to its target, so 5 ticks already reach it
        return Math.min(deltaTicks, 5.0F);
    }
}
//?}
