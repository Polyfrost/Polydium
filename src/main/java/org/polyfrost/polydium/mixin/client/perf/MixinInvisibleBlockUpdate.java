package org.polyfrost.polydium.mixin.client.perf;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
//? if >= 26.2
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >= 26.2 {
import net.minecraft.client.renderer.extract.LevelExtractor;
//?} else {
/*import net.minecraft.client.renderer.LevelRenderer;
*///?}
import net.minecraft.core.BlockPos;
//? if < 26.2
/*import net.minecraft.world.level.BlockGetter;*/
import net.minecraft.world.level.block.state.BlockState;
import org.polyfrost.polydium.client.perf.InvisibleBlockUpdates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientLevel.class)
public abstract class MixinInvisibleBlockUpdate {
    //? if >= 26.2 {
    @WrapWithCondition(method = "sendBlockUpdated", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/extract/LevelExtractor;blockChanged(Lnet/minecraft/core/BlockPos;I)V"))
    private boolean polydium$skipInvisibleUpdate(LevelExtractor extractor, BlockPos pos, int updateFlags, @Local(argsOnly = true, ordinal = 0) BlockState old, @Local(argsOnly = true, ordinal = 1) BlockState current) {
        return !InvisibleBlockUpdates.canSkip((ClientLevel) (Object) this, pos, old, current);
    }
    //?} else {
    /*@WrapWithCondition(method = "sendBlockUpdated", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;blockChanged(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;I)V"))
    private boolean polydium$skipInvisibleUpdate(LevelRenderer renderer, BlockGetter level, BlockPos pos, BlockState old, BlockState current, int updateFlags) {
        return !InvisibleBlockUpdates.canSkip((ClientLevel) (Object) this, pos, old, current);
    }
    *///?}
}
