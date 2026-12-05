package org.polyfrost.polydium.mixin.client.perf;

import org.polyfrost.polydium.client.PolydiumToggles;

//? if >= 1.21.10 {
//? if >= 26.2 && < 26.3
/*import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;*/
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if < 26.2 {
/*import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.framegraph.FramePass;
*///?}
//? if >= 26.3 {
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
//?}
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
//? if < 26.3
/*import net.minecraft.client.renderer.LevelTargetBundle;*/
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
//? if >= 26.1 {
import net.minecraft.client.renderer.state.level.SkyRenderState;
//?} else {
/*import net.minecraft.client.renderer.state.SkyRenderState;
*///?}
//? if >= 26.3
import org.polyfrost.polydium.client.perf.MainPassSwap;
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;
import java.util.OptionalDouble;

@Mixin(LevelRenderer.class)
public abstract class MixinDeferredSky {
    //? if >= 26.3 {
    @Shadow @Final
    private GameRenderer gameRenderer;

    @Unique
    private Boolean polydium$vulkan;

    @Unique
    private boolean polydium$vulkan() {
        if (this.polydium$vulkan == null) {
            this.polydium$vulkan = "Vulkan".equals(RenderSystem.getDevice().getDeviceInfo().backendName());
        }
        return this.polydium$vulkan;
    }

    @WrapOperation(
            method = "lambda$addSkyPass$0",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/SkyRenderer;render(Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;Lnet/minecraft/client/renderer/state/level/SkyRenderState;)V")
    )
    private void polydium$deferSky(SkyRenderer renderer, GpuBufferSlice fog, SkyRenderState state, Operation<Void> original) {
        if (PolydiumToggles.deferredSky && SkyFarPlane.canDefer(state, this.gameRenderer.useImprovedTransparency())) {
            SkyFarPlane.defer(renderer, fog, state, original);
        } else {
            original.call(renderer, fog, state);
        }
    }

    @WrapOperation(
            method = "executeSolid",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeSolid(Lcom/mojang/renderpearl/api/commands/RenderPass;)V")
    )
    private void polydium$drawSkyAfterTerrain(FeatureRenderDispatcher.PreparedFrame frame, RenderPass pass, Operation<Void> original) {
        if (!SkyFarPlane.hasDeferred()) {
            original.call(frame, pass);
            return;
        }
        if (PolydiumToggles.skyMainPass && this.polydium$vulkan()) {
            SkyFarPlane.drawDeferred(pass);
            original.call(frame, pass);
            return;
        }
        RenderTarget mainTarget = this.gameRenderer.mainRenderTarget();
        pass.close();
        SkyFarPlane.drawDeferred(null);
        RenderPass afterSky = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> "Main", mainTarget.getColorTextureView(), Optional.empty(), mainTarget.getDepthTextureView(), OptionalDouble.empty());
        RenderSystem.bindDefaultUniforms(afterSky);
        MainPassSwap.reopened(afterSky);
        original.call(frame, afterSky);
    }

    @WrapOperation(
            method = "lambda$addMainPass$0",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;executeSolid(Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;Lcom/mojang/renderpearl/api/commands/RenderPass;)V")
    )
    private void polydium$continueAfterSky(LevelRenderer renderer, ChunkSectionsToRender sections, FeatureRenderDispatcher.PreparedFrame frame, RenderPass pass, Operation<Void> original, @Local LocalRef<RenderPass> mainPass) {
        original.call(renderer, sections, frame, pass);
        RenderPass reopened = MainPassSwap.take();
        if (reopened != null) {
            mainPass.set(reopened);
        }
    }
    //?} else if >= 26.2 {
    /*@Shadow @Final
    private LevelTargetBundle targets;

    @WrapMethod(method = "lambda$addSkyPass$0")
    private void polydium$deferSky(GpuBufferSlice fog, SkyRenderState state, Operation<Void> original) {
        if (PolydiumToggles.deferredSky && SkyFarPlane.canDefer(state, this.targets.translucent != null)) {
            SkyFarPlane.defer(() -> original.call(fog, state));
        } else {
            original.call(fog, state);
        }
    }

    @WrapOperation(
            method = "lambda$addMainPass$0",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher$PreparedFrame;executeSolid()V")
    )
    private void polydium$drawSkyAfterTerrain(FeatureRenderDispatcher.PreparedFrame frame, Operation<Void> original) {
        if (SkyFarPlane.hasDeferred()) {
            SkyFarPlane.drawDeferred();
        }
        original.call(frame);
    }
    *///?} else {
    /*@Shadow @Final
    private LevelTargetBundle targets;

    @WrapOperation(method = "addSkyPass", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/framegraph/FramePass;executes(Ljava/lang/Runnable;)V"))
    private void polydium$deferSky(FramePass pass, Runnable sky, Operation<Void> original, @Local SkyRenderState state) {
        original.call(pass, (Runnable) () -> {
            if (PolydiumToggles.deferredSky && SkyFarPlane.canDefer(state, this.targets.translucent != null)) {
                SkyFarPlane.defer(sky);
            } else {
                sky.run();
            }
        });
    }

    @WrapOperation(
            method = /^? if >= 26.1 {^/"lambda$addMainPass$0"/^?} else {^//^"method_62214"^//^?}^/,
            at = @At(value = "INVOKE", target = /^? if >= 26.1 {^/"Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderSolidFeatures()V"/^?} else {^//^"Lnet/minecraft/client/renderer/feature/FeatureRenderDispatcher;renderAllFeatures()V"^//^?}^/)
    )
    private void polydium$drawSkyAfterTerrain(FeatureRenderDispatcher dispatcher, Operation<Void> original) {
        if (SkyFarPlane.hasDeferred()) {
            SkyFarPlane.drawDeferred();
        }
        original.call(dispatcher);
    }
    *///?}
}
//?} else if >= 1.21.5 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.framegraph.FramePass;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LevelTargetBundle;
//? if >= 1.21.6 {
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
//?} else {
/^import net.minecraft.client.renderer.RenderType;
import org.joml.Matrix4f;
^///?}
import org.polyfrost.polydium.client.perf.SkyFarPlane;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LevelRenderer.class)
public abstract class MixinDeferredSky {
    @Shadow @Final
    private LevelTargetBundle targets;

    @WrapOperation(method = "addSkyPass", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/framegraph/FramePass;executes(Ljava/lang/Runnable;)V"))
    private void polydium$deferSky(FramePass pass, Runnable sky, Operation<Void> original, @Local DimensionSpecialEffects.SkyType skyType) {
        original.call(pass, (Runnable) () -> {
            if (PolydiumToggles.deferredSky && SkyFarPlane.canDefer(skyType, this.targets.translucent != null)) {
                SkyFarPlane.defer(sky);
            } else {
                sky.run();
            }
        });
    }

    //? if >= 1.21.6 {
    @WrapOperation(method = "method_62214", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/chunk/ChunkSectionsToRender;renderGroup(Lnet/minecraft/client/renderer/chunk/ChunkSectionLayerGroup;)V"))
    private void polydium$drawSkyAfterTerrain(ChunkSectionsToRender sections, ChunkSectionLayerGroup group, Operation<Void> original) {
        original.call(sections, group);
        if (group == ChunkSectionLayerGroup.OPAQUE && SkyFarPlane.hasDeferred()) {
            SkyFarPlane.drawDeferred();
        }
    }
    //?} else {
    /^@WrapOperation(method = "method_62214", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderSectionLayer(Lnet/minecraft/client/renderer/RenderType;DDDLorg/joml/Matrix4f;Lorg/joml/Matrix4f;)V"))
    private void polydium$drawSkyAfterTerrain(LevelRenderer renderer, RenderType type, double x, double y, double z, Matrix4f modelView, Matrix4f projection, Operation<Void> original) {
        original.call(renderer, type, x, y, z, modelView, projection);
        if (type == RenderType.cutout() && SkyFarPlane.hasDeferred()) {
            SkyFarPlane.drawDeferred();
        }
    }
    ^///?}
}
*///?}
