package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = /*? if >= 26.3 {*/"net.minecraft.world.level.levelgen.material.condition.VerticalGradientCondition$1"/*?} else {*//*"net.minecraft.world.level.levelgen.SurfaceRules$VerticalGradientConditionSource$1VerticalGradientCondition"*//*?}*/)
public abstract class MixinGradientRandomRoll {
    @Unique
    private static final RandomSource polydium$ROLLED = new XoroshiroRandomSource(0L, 0L);

    @Unique
    private float polydium$roll;

    @SuppressWarnings("deprecation") // still the API this Minecraft version offers for it
    @WrapOperation(method = "compute", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/PositionalRandomFactory;at(III)Lnet/minecraft/util/RandomSource;"))
    private RandomSource polydium$inline$at(PositionalRandomFactory factory, int x, int y, int z, Operation<RandomSource> original) {
        if (!(factory instanceof XoroshiroRandomSource.XoroshiroPositionalRandomFactory)) {
            return original.call(factory, x, y, z);
        }
        XoroshiroPositionalFactoryAccessor seeds = (XoroshiroPositionalFactoryAccessor) factory;
        this.polydium$roll = polydium$firstFloat(Mth.getSeed(x, y, z) ^ seeds.polydium$seedLo(), seeds.polydium$seedHi());
        return polydium$ROLLED;
    }

    @WrapOperation(method = "compute", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextFloat()F"))
    private float polydium$inline$nextFloat(RandomSource random, Operation<Float> original) {
        return random == polydium$ROLLED ? this.polydium$roll : original.call(random);
    }

    @Unique
    private static float polydium$firstFloat(long lo, long hi) {
        if ((lo | hi) == 0L) {
            lo = -7046029254386353131L;
            hi = 7640891576956012809L;
        }
        return (float) ((Long.rotateLeft(lo + hi, 17) + lo) >>> 40) * 5.9604645E-8F;
    }
}
