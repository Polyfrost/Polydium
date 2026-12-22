package org.polyfrost.polydium.mixin.client.perf.tiertagger;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = {"net.uku3lig.tiertagger.config.TierTaggerConfig", "com.kevin.tiertagger.config.TierTaggerConfig"}, remap = false)
public class MixinTierTaggerKeepMode {
    @Unique
    private static final String polydium$NONE_ID = "annoying_long_id_that_no_one_will_ever_use_just_to_make_sure";

    @WrapMethod(method = "setGameMode", remap = false, require = 0)
    private void polydium$keepChosenMode(String id, Operation<Void> original) {
        if (!polydium$NONE_ID.equals(id)) original.call(id);
    }
}
