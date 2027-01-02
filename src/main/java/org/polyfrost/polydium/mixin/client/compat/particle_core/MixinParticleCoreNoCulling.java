package org.polyfrost.polydium.mixin.client.compat.particle_core;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "me.fzzyhmstrs.particle_core.PcConfig$CullingBehavior$NO_CULLING", remap = false)
public abstract class MixinParticleCoreNoCulling {
    @ModifyReturnValue(method = "shouldKeep", at = @At("RETURN"), remap = false)
    private boolean polydium$keepParticle(boolean original) {
        return true;
    }
}
