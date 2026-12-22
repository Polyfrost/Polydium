package org.polyfrost.polydium.mixin.client.perf.orbital;

//? if >= 1.21.11 {
import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.world.entity.player.Player;
import org.polyfrost.polydium.client.perf.OrbitalProfiles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

@Mixin(value = Player.class, priority = 1500)
public abstract class MixinOrbitalProfileStackTrace {
    // Orbital walks a full stack trace per profile read before asking whether the player is disguised at all
    @TargetHandler(mixin = "net.orbital.mixin.main.PlayerProfileMixin", name = "orbital$spoofProfile")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipUndisguised(CallbackInfo ci) {
        Map<?, ?> nullified = OrbitalProfiles.nullified;
        if (nullified != null && !nullified.containsKey(((Player) (Object) this).getUUID())) ci.cancel();
    }
}
//?}
