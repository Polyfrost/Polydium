package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;
//? if >= 1.21.1 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BrushableBlockRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BlockEntityRenderDispatcher.class)
public abstract class MixinBrushableBlockSkip {
    @ModifyExpressionValue(
            method = /*? if >= 1.21.10 {*/"tryExtractRenderState"/*?} else {*//*"render"*//*?}*/,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderDispatcher;getRenderer(Lnet/minecraft/world/level/block/entity/BlockEntity;)Lnet/minecraft/client/renderer/blockentity/BlockEntityRenderer;")
    )
    private @Nullable BlockEntityRenderer<?/*? if >= 1.21.10 {*/, ?/*?}*/> polydium$skipUndustedBrushable(@Nullable BlockEntityRenderer<?/*? if >= 1.21.10 {*/, ?/*?}*/> renderer, BlockEntity blockEntity) {
        if (renderer == null || renderer.getClass() != BrushableBlockRenderer.class) {
            return renderer;
        }
        BlockState state = blockEntity.getBlockState();
        if (state.hasProperty(BlockStateProperties.DUSTED) && state.getValue(BlockStateProperties.DUSTED) == 0) {
            return null;
        }
        return renderer;
    }
}
//?}
