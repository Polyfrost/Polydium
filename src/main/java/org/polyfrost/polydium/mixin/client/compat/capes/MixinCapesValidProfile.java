package org.polyfrost.polydium.mixin.client.compat.capes;

//? if >= 1.21.11 {
import com.google.common.collect.Iterables;
import com.google.common.collect.MapMaker;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.Property;
import com.mojang.datafixers.util.Pair;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Pseudo
@Mixin(targets = "me.cael.capes.util.UtilsKt", remap = false)
public abstract class MixinCapesValidProfile {
    @Unique
    private static final Map<GameProfile, Pair<Property, Boolean>> polydium$validity = new MapMaker().weakKeys().makeMap();

    @WrapMethod(method = "isValidProfile(Lcom/mojang/authlib/GameProfile;)Z", remap = false, require = 0)
    private static boolean polydium$parseOnce(GameProfile profile, Operation<Boolean> original) {
        Property textures = Iterables.getFirst(profile.properties().get("textures"), null);
        Pair<Property, Boolean> known = polydium$validity.get(profile);
        if (known != null && known.getFirst() == textures) return known.getSecond();
        boolean valid = original.call(profile);
        polydium$validity.put(profile, Pair.of(textures, valid));
        return valid;
    }
}
//?}
