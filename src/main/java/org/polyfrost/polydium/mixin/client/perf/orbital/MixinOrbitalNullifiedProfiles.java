package org.polyfrost.polydium.mixin.client.perf.orbital;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.perf.OrbitalProfiles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Map;

@Pseudo
@Mixin(targets = "net.orbital.main.NullifyManager", remap = false)
public abstract class MixinOrbitalNullifiedProfiles {
    @WrapOperation(method = "isNullified", at = @At(value = "INVOKE", target = "Ljava/util/Map;containsKey(Ljava/lang/Object;)Z", remap = false), remap = false, require = 0, expect = 0)
    private static boolean polydium$shareNullified(Map<?, ?> nullified, Object id, Operation<Boolean> original) {
        if (OrbitalProfiles.nullified != nullified) OrbitalProfiles.nullified = nullified;
        return original.call(nullified, id);
    }
}
//?}
