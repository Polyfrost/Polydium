package org.polyfrost.polydium.mixin.client.perf.tiertagger;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = {"net.uku3lig.tiertagger.config.TierTaggerConfig", "com.kevin.tiertagger.config.TierTaggerConfig"}, remap = false)
public class MixinTierTaggerKeepMode {
    @Unique
    private static final String polydium$NONE_ID = "annoying_long_id_that_no_one_will_ever_use_just_to_make_sure";

    @Inject(method = "setGameMode", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void polydium$keepChosenMode(String id, CallbackInfo ci) {
        if (polydium$NONE_ID.equals(id)) ci.cancel();
    }
}
