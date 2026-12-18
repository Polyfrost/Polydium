package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.5 {
//? if < 26.4
//import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//?}
//? if >= 26.4 {
import net.minecraft.client.renderer.pipeline.RenderPipelines;
//?}
//? if >= 26.3 && < 26.4 {
/*import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.joml.Vector4fc;

import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;
*///?}
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.SkyRenderer;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
public abstract class MixinSkyFarPlane {
    //? if >= 26.4 {
    @WrapOperation(method = "*", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;sky(Lnet/minecraft/client/renderer/pipeline/RenderPipelines$SkyParameters;)Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private RenderPipeline polydium$farSky(RenderPipelines.SkyParameters parameters, Operation<RenderPipeline> original) {
        RenderPipeline pipeline = original.call(parameters);
        return SkyFarPlane.isDrawing() ? SkyFarPlane.far(parameters.element(), pipeline) : pipeline;
    }
    //?} else {
    /*@ModifyExpressionValue(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;SKY:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private RenderPipeline polydium$farSky(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.Pipelines.SKY : pipeline;
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;STARS:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private RenderPipeline polydium$farStars(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.Pipelines.STARS : pipeline;
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;SUNRISE_SUNSET:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private RenderPipeline polydium$farSunrise(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.Pipelines.SUNRISE_SUNSET : pipeline;
    }

    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/pipeline/RenderPipelines;CELESTIAL:Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private RenderPipeline polydium$farCelestial(RenderPipeline pipeline) {
        return SkyFarPlane.isDrawing() ? SkyFarPlane.celestial() : pipeline;
    }
    *///?}

    @Inject(method = "renderSun", at = @At("HEAD"))
    private void polydium$sunStart(CallbackInfo ci) {
        SkyFarPlane.drawingSun(true);
    }

    @Inject(method = "renderSun", at = @At("RETURN"))
    private void polydium$sunEnd(CallbackInfo ci) {
        SkyFarPlane.drawingSun(false);
    }

    //? if >= 26.3 && < 26.4 {
    /*@WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/CommandEncoder;createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/Optional;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/renderpearl/api/commands/RenderPass;"))
    private RenderPass polydium$drawInMainPass(CommandEncoder encoder, Supplier<String> label, GpuTextureView color, Optional<Vector4fc> clearColor, GpuTextureView depth, OptionalDouble clearDepth, Operation<RenderPass> original) {
        RenderPass host = SkyFarPlane.hostPass(color, depth);
        return host != null ? host : original.call(encoder, label, color, clearColor, depth, clearDepth);
    }

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/commands/RenderPass;close()V"))
    private void polydium$keepMainPassOpen(RenderPass pass, Operation<Void> original) {
        if (!SkyFarPlane.isHosting()) {
            original.call(pass);
        }
    }
    *///?}
}
//?}
