package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(ClientLevel.class)
public abstract class MixinAnimateTickFluid {
    @AllowInjector.OriginalCall(reason = "Reads the fluid from the block state already in hand instead of a second level lookup")
    @WrapOperation(
            method = "doAnimateTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;")
    )
    //? if >= 26.4 {
    private FluidState polydium$fluidFromState(ClientLevel level, BlockPos pos, Operation<FluidState> original, @Local(ordinal = 0) BlockState state) {
        return state.getFluidState();
    }
    //?} else {
    /*private FluidState polydium$inline$fluidFromState(ClientLevel level, BlockPos pos, Operation<FluidState> original, @Local(ordinal = 0) BlockState state) {
        if (level.isDebug()) {
            return original.call(level, pos);
        }
        return state.getFluidState();
    }
    *///?}
}
//?}
