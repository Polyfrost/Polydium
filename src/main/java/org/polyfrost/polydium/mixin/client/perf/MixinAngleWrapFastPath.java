package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.util.Mth;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Mth.class)
public abstract class MixinAngleWrapFastPath {
    // Vanilla always takes the remainder first, the slow part. Within one turn the remainder is the angle itself
    @AllowInjector.OriginalCall(reason = "Runs many times per entity each frame, where a cancelling inject would allocate")
    @WrapMethod(method = "wrapDegrees(F)F")
    private static float polydium$inline$wrapDegrees(float angle, Operation<Float> original) {
        if (angle > -360.0F && angle < 360.0F)
            return angle >= 180.0F ? angle - 360.0F : angle < -180.0F ? angle + 360.0F : angle;
        return original.call(angle);
    }
}
