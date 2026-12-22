package org.polyfrost.polydium.mixin.client.perf.nochatrestrictions;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.minecraft.UserApiService.UserProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

import java.util.Map;

@Pseudo
@Mixin(targets = "com.aizistral.nochatrestrictions.core.WrappedUserProperties", remap = false)
public abstract class MixinNoChatRestrictionsPropertiesCache {
    // Input and result share one immutable entry, so another thread never sees a mismatched pair.
    // The result otherwise depends only on the mod's config, which is loaded once per launch.
    @Unique
    private static Map.Entry<UserProperties, UserProperties> polydium$last;

    @WrapMethod(method = "of", remap = false, require = 0, expect = 0)
    private static UserProperties polydium$wrapOnce(UserProperties properties, Operation<UserProperties> original) {
        Map.Entry<UserProperties, UserProperties> last = polydium$last;
        if (last == null || last.getKey() != properties) {
            last = Map.entry(properties, original.call(properties));
            polydium$last = last;
        }
        return last.getValue();
    }
}
