package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.chunk.DataLayer;
import org.polyfrost.polydium.compat.BobbyLightTaint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Slice;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = {"ca.spottedleaf.starlight.common.light.StarLightInterface$1", "ca.spottedleaf.starlight.common.light.StarLightInterface$2"}, priority = 1100)
public abstract class MixinBobbyLightTaintStarlight {
    @Unique
    private boolean polydium$layerPrepared;

    @AllowInjector.OriginalCall(reason = "Applies Bobby's light delta to the layer in hand instead of the lookup it replaces")
    @WrapOperation(method = "bobby_setTainted", at = @At(value = "NEW", target = "()Lnet/minecraft/world/level/chunk/DataLayer;", remap = true), remap = false, require = 0)
    private DataLayer polydium$taintWithLookup(Operation<DataLayer> original, long pos, int delta, @Local(ordinal = 0) DataLayer source) {
        this.polydium$layerPrepared = true;
        return BobbyLightTaint.applyDelta(source, delta);
    }

    @ModifyExpressionValue(
            method = "bobby_setTainted",
            slice = @Slice(from = @At(value = "NEW", target = "()Lnet/minecraft/world/level/chunk/DataLayer;", remap = true)),
            at = @At(value = "CONSTANT", args = "intValue=16", ordinal = 0),
            remap = false,
            require = 0
    )
    private int polydium$skipNibbleLoop(int bound) {
        if (!this.polydium$layerPrepared)
            return bound;
        this.polydium$layerPrepared = false;
        return 0;
    }
}
