package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandler;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRendering;
//? if >= 26.1 {
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidRenderer;
//?} else {
/*import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.level.BlockAndTintGetter;
*///?}
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.fabric.render.FluidRendererImpl", remap = false)
public abstract class MixinFluidDefaultDirect {
    @Unique
    private static final ClassValue<Boolean> DEFAULT_RENDER_FLUID = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            try {
                //? if >= 26.1 {
                return type.getMethod("renderFluid", FluidRenderer.class, BlockPos.class, BlockAndTintGetter.class,
                        FluidRenderer.Output.class, BlockState.class, FluidState.class).getDeclaringClass() == FluidRenderHandler.class;
                //?} else {
                /*return type.getMethod("renderFluid", BlockPos.class, BlockAndTintGetter.class, VertexConsumer.class,
                        BlockState.class, FluidState.class).getDeclaringClass() == FluidRenderHandler.class;
                *///?}
            } catch (NoSuchMethodException e) {
                return false;
            }
        }
    };

    //? if >= 26.1 {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/api/client/render/fluid/v1/FluidRendering;render(Lnet/minecraft/client/renderer/block/FluidRenderer;Lnet/fabricmc/fabric/api/client/render/fluid/v1/FluidRenderHandler;Lnet/minecraft/client/renderer/block/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/client/renderer/block/FluidRenderer$Output;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;Lnet/fabricmc/fabric/api/client/render/fluid/v1/FluidRendering$DefaultRenderer;)V"))
    private void polydium$inline$renderDefaultDirect(FluidRenderer renderer, FluidRenderHandler handler, BlockAndTintGetter level, BlockPos pos,
                                              FluidRenderer.Output output, BlockState blockState, FluidState fluidState, FluidRendering.DefaultRenderer defaultRenderer, Operation<Void> original) {
        if (DEFAULT_RENDER_FLUID.get(handler.getClass())) {
            defaultRenderer.render(renderer, handler, level, pos, output, blockState, fluidState);
        } else {
            original.call(renderer, handler, level, pos, output, blockState, fluidState, defaultRenderer);
        }
    }
    //?} else {
    /*@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/fabricmc/fabric/api/client/render/fluid/v1/FluidRendering;render(Lnet/fabricmc/fabric/api/client/render/fluid/v1/FluidRenderHandler;Lnet/minecraft/world/level/BlockAndTintGetter;Lnet/minecraft/core/BlockPos;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/material/FluidState;Lnet/fabricmc/fabric/api/client/render/fluid/v1/FluidRendering$DefaultRenderer;)V"))
    private void polydium$inline$renderDefaultDirect(FluidRenderHandler handler, BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer,
                                              BlockState blockState, FluidState fluidState, FluidRendering.DefaultRenderer defaultRenderer, Operation<Void> original) {
        if (DEFAULT_RENDER_FLUID.get(handler.getClass())) {
            defaultRenderer.render(handler, level, pos, consumer, blockState, fluidState);
        } else {
            original.call(handler, level, pos, consumer, blockState, fluidState, defaultRenderer);
        }
    }
    *///?}
}
