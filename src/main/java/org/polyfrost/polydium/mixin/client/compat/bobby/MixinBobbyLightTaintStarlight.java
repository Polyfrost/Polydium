package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.chunk.DataLayer;
import org.polyfrost.polydium.compat.BobbyLightTaint;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = {"ca.spottedleaf.starlight.common.light.StarLightInterface$1", "ca.spottedleaf.starlight.common.light.StarLightInterface$2"}, priority = 1100)
public abstract class MixinBobbyLightTaintStarlight {
    @WrapOperation(method = "bobby_setTainted", at = @At(value = "NEW", target = "()Lnet/minecraft/world/level/chunk/DataLayer;", remap = true), remap = false)
    private DataLayer polydium$taintWithLookup(Operation<DataLayer> original, @Local(ordinal = 0) DataLayer source, @Local(argsOnly = true) int delta) {
        return BobbyLightTaint.applyDelta(source, delta);
    }

    @ModifyExpressionValue(method = "bobby_setTainted", at = @At(value = "CONSTANT", args = "intValue=16"), remap = false)
    private int polydium$skipNibbleLoop(int bound) {
        return 0;
    }
}
