package org.polyfrost.polydium.mixin.client.perf.sodium;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.polydium.client.perf.ArenaPacing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = /*? if >= 26.2 {*/"net.caffeinemc.mods.sodium.client.gpu.arena.ArenaAggregator"/*?} else {*//*"net.caffeinemc.mods.sodium.client.gl.arena.ArenaAggregator"*//*?}*/, remap = false)
public abstract class MixinArenaDefragBudget {
    @Unique
    private long polydium$lastUpdate;

    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(JJ)J"))
    private long polydium$paceDefrag(long budgetBytes) {
        long now = System.nanoTime();
        long elapsed = now - this.polydium$lastUpdate;
        this.polydium$lastUpdate = now;

        return ArenaPacing.pace(budgetBytes, elapsed);
    }
}
//?}
