package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.3 {
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import org.polyfrost.polydium.client.perf.KeptDensityPools;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class MixinServerLevelDensityPools {
    @Inject(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/RandomState;garbageCollect()V"))
    private void polydium$releaseIdlePools(BooleanSupplier haveTime, CallbackInfo ci) {
        KeptDensityPools.releaseIdle();
    }

    @Inject(method = "close", at = @At("RETURN"))
    private void polydium$clearPools(CallbackInfo ci) {
        KeptDensityPools.clear();
    }
}
//?}
