package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 1.21.8 {
import org.polyfrost.polydium.client.perf.OcclusionCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "qouteall.imm_ptl.core.teleportation.ClientTeleportationManager", remap = false)
public abstract class MixinOcclusionPortalReset {
    @Inject(method = "changePlayerDimension", at = @At("TAIL"))
    private static void polydium$resetOcclusion(CallbackInfo ci) {
        OcclusionCuller.reset();
    }
}
//?}
