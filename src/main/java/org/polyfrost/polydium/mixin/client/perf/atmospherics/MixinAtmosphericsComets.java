package org.polyfrost.polydium.mixin.client.perf.atmospherics;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "com.beash.atmospherics.render.TexturedComets", remap = false)
public class MixinAtmosphericsComets {
    @WrapOperation(
            method = "draw",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/renderpearl/api/pipeline/RenderPassLayout$Subpass;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"),
            require = 0, expect = 0
    )
    private static CompiledRenderPipeline polydium$farAtmosphericsCometPipeline(RenderPipeline pipeline, RenderPassLayout.Subpass subpass, Operation<CompiledRenderPipeline> original) {
        return original.call(SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline, subpass);
    }
}
//?} else if >= 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector4fc;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;

@Pseudo
@Mixin(targets = "com.beash.atmospherics.render.TexturedComets", remap = false)
public class MixinAtmosphericsComets {
    @WrapOperation(
            method = "draw",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;getCompiledPipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;)Lcom/mojang/renderpearl/api/pipeline/CompiledRenderPipeline;"),
            require = 0, expect = 0
    )
    private static CompiledRenderPipeline polydium$farAtmosphericsCometPipeline(RenderPipeline pipeline, Operation<CompiledRenderPipeline> original) {
        return original.call(SkyFarPlane.isDrawing() ? SkyFarPlane.far(pipeline) : pipeline);
    }

    @WrapOperation(
            method = "draw",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/Optional;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;"),
            require = 0, expect = 0
    )
    private static RenderPass polydium$hostAtmosphericsComets(CommandEncoder encoder, Supplier<String> label, GpuTextureView color, Optional<Vector4fc> clearColor, GpuTextureView depth, OptionalDouble clearDepth, Operation<RenderPass> original) {
        RenderPass host = SkyFarPlane.hostPass(color, depth);
        return host != null ? host : original.call(encoder, label, color, clearColor, depth, clearDepth);
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;close()V"), require = 0, expect = 0)
    private static void polydium$keepAtmosphericsCometsHost(RenderPass pass, Operation<Void> original) {
        if (!SkyFarPlane.isHosting()) {
            original.call(pass);
        }
    }
}
*///?}
