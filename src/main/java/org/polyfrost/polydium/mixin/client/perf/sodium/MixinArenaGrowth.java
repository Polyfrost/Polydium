package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.DeviceType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.gpu.arena.ArenaAggregator$2", remap = false)
public abstract class MixinArenaGrowth {
    @Unique
    private static final long POLYDIUM_INTEGRATED_STEP = 64L << 20;

    @ModifyExpressionValue(
            method = "calculateArenaSize",
            at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/util/MathUtil;fromMib(J)J", ordinal = 2)
    )
    private long polydium$smallerStepOnIntegrated(long step) {
        return RenderSystem.getDevice().getDeviceInfo().type() == DeviceType.INTEGRATED ? Math.min(step, POLYDIUM_INTEGRATED_STEP) : step;
    }
}
//?}
