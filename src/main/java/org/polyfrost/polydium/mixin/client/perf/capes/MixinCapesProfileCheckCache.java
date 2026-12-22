package org.polyfrost.polydium.mixin.client.perf.capes;

//? if >= 1.21.11 {
import com.google.common.collect.MapMaker;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.concurrent.ConcurrentMap;

// Capes decodes and parses the profile's texture JSON on every skin lookup
@Pseudo
@Mixin(targets = "me.cael.capes.util.UtilsKt", remap = false)
public abstract class MixinCapesProfileCheckCache {
    // GameProfile is immutable since authlib 7, so a result never goes stale. Weak keys compare by identity.
    @Unique
    private static final ConcurrentMap<GameProfile, Boolean> polydium$validProfiles = new MapMaker().weakKeys().makeMap();

    @WrapMethod(method = "isValidProfile", remap = false, require = 0, expect = 0)
    private static boolean polydium$checkOnce(GameProfile profile, Operation<Boolean> original) {
        Boolean valid = polydium$validProfiles.get(profile);
        if (valid == null) {
            valid = original.call(profile);
            polydium$validProfiles.put(profile, valid);
        }
        return valid;
    }
}
//?}
