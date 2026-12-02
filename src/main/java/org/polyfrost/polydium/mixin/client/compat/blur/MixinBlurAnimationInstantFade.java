package org.polyfrost.polydium.mixin.client.compat.blur;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import eu.midnightdust.blur.animations.AbstractAnimationHandler;
import eu.midnightdust.blur.animations.AnimationState;
import eu.midnightdust.blur.animations.IEnumAnimationTarget;
import org.polyfrost.polydium.compat.BlurInstantFade;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = AbstractAnimationHandler.class, remap = false)
public abstract class MixinBlurAnimationInstantFade<E extends Enum<E> & IEnumAnimationTarget> implements BlurInstantFade {
    @Shadow private AnimationState<E> state;
    @Shadow private E newTarget;

    @Shadow public abstract int getAnimationTimeMillis();

    @ModifyExpressionValue(method = "updateAnimation", at = @At(value = "INVOKE", target = "Leu/midnightdust/blur/animations/AbstractAnimationHandler;getAnimationTimeMillis()I"))
    private int polydium$stepZeroLengthFades(int millis) {
        return millis == 0 ? 1 : millis;
    }

    @ModifyExpressionValue(method = "stepAnimation", at = @At(value = "INVOKE", target = "Lorg/joml/Math;clamp(FFF)F"))
    private float polydium$finishZeroLengthFade(float timeState) {
        return getAnimationTimeMillis() == 0 ? 1.0F : timeState;
    }

    @Override
    public void polydium$skipInstantFade() {
        if (newTarget == null || newTarget.getAnimationTimeMillis() > 0) return;
        state = new AnimationState<>(1.0F, newTarget.getAnimationTarget(), newTarget.getAnimationTarget(), newTarget);
        newTarget = null;
    }
}
