package org.polyfrost.polydium.mixin.client.compat.hotwire;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Hotwire leaves its probes in a mod's methods after it stops watching the mod, and every probe hit still does several
 * thread-local reads and writes before finding nothing to do. A mod with no call counter and no gate always answers
 * false, so that answer is returned before the thread-local work.
 */
@Pseudo
@Mixin(targets = "dev.moon.hotwire.redefine.Tripwire", remap = false)
public abstract class MixinHotwireTripwire {
    @Shadow
    public static boolean isWatched(String mod) {
        throw new AssertionError();
    }

    @Shadow
    public static boolean isHolding(String mod) {
        throw new AssertionError();
    }

    // A gate is only set while the mod's libraries are held, so isHolding covers it.
    @ModifyExpressionValue(method = "hitOrSkip(Ljava/lang/String;Z)Z", at = @At(value = "FIELD", target = "Ldev/moon/hotwire/redefine/Tripwire;exiting:Z"), require = 0, remap = false)
    private static boolean polydium$skipUnwatched(boolean exiting, @Local(argsOnly = true) String mod) {
        return exiting || !isWatched(mod) && !isHolding(mod);
    }
}
