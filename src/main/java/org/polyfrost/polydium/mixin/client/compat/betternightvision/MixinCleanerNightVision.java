package org.polyfrost.polydium.mixin.client.compat.betternightvision;

//? if < 26.1 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.effect.MobEffectInstance;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = GameRenderer.class, priority = 1500)
public abstract class MixinCleanerNightVision {
    @AllowInjector.CancellableInject(reason = "The rest of the handler reads the missing effect and would crash")
    @TargetHandler(mixin = "dev.microcontrollers.betternightvision.mixin.GameRendererMixin", name = "cleanerNightVision")
    @Inject(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/effect/MobEffectInstance;endsWithin(I)Z"), cancellable = true, require = 0, expect = 0)
    private static void polydium$keepScaleWithoutEffect(float original, CallbackInfoReturnable<Float> cir, @Local MobEffectInstance effect) {
        if (effect == null) {
            cir.setReturnValue(original);
        }
    }
}
*///?}
