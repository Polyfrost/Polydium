package org.polyfrost.polydium.mixin.client.perf.locatorheads;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.polyfrost.polydium.compat.Mods;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

// Without Flashback, Locator Heads throws and catches a ClassNotFoundException every frame
@Pseudo
@Mixin(targets = "haage.LocatorHeadsClient", remap = false)
public abstract class MixinLocatorHeadsFlashbackProbe {
    @Unique
    private static final boolean polydium$FLASHBACK = Mods.loaded("flashback");

    @WrapMethod(method = "isInFlashbackReplay", remap = false, require = 0, expect = 0)
    private static boolean polydium$skipMissingFlashback(Operation<Boolean> original) {
        return polydium$FLASHBACK && original.call();
    }
}
