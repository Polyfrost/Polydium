package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.minecraft.client.renderer.LevelRenderer;
import org.joml.Vector4f;
import org.joml.Vector4fc;
import org.polyfrost.polydium.client.perf.IrisShaders;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Clears the water mask in the pass that draws it. Pipelines only sample the mask in frames where that pass runs.
 */
@Mixin(LevelRenderer.class)
public abstract class MixinWaterMaskClear {
    @Unique
    private static final Optional<Vector4fc> polydium$EMPTY_MASK = Optional.of(new Vector4f(-1.0F));

    @ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/resource/RenderTargetDescriptor$TextureProperties;<init>(Lorg/joml/Vector4fc;Lcom/mojang/renderpearl/api/GpuFormat;)V"), index = 0)
    private Vector4fc polydium$skipMaskClear(Vector4fc clearColor, GpuFormat format) {
        // Shader packs can sample the mask in every frame
        return format == GpuFormat.R32_FLOAT && !IrisShaders.packInUse() ? null : clearColor;
    }

    @WrapOperation(method = "executeWaterMask", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout;Lcom/mojang/renderpearl/api/textures/GpuTextureView;[Lcom/mojang/renderpearl/api/textures/GpuTextureView;)Lcom/mojang/renderpearl/api/commands/RenderPass;"))
    private RenderPass polydium$clearMaskInPass(CommandEncoder encoder, Supplier<String> label, RenderPassLayout layout, GpuTextureView mask, GpuTextureView[] others, Operation<RenderPass> original) {
        return IrisShaders.packInUse() ? original.call(encoder, label, layout, mask, others) : encoder.createRenderPass(label, layout, mask, polydium$EMPTY_MASK);
    }
}
//?}
