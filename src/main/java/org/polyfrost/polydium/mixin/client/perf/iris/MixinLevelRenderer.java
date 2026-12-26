package org.polyfrost.polydium.mixin.client.perf.iris;

import org.jspecify.annotations.Nullable;

import com.bawnorton.mixinsquared.TargetHandler;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.irisshaders.iris.Iris;
import net.irisshaders.iris.pipeline.IrisRenderingPipeline;
import net.irisshaders.iris.pipeline.PipelineManager;
import net.irisshaders.iris.pipeline.WorldRenderingPipeline;
import net.irisshaders.iris.shaderpack.materialmap.NamespacedId;
import net.irisshaders.iris.uniforms.IrisTimeUniforms;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 1.21.4 {
import net.minecraft.util.profiling.Profiler;
//?} else {
/*import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Quaternionf;
*///?}
//? if = 26.1 {
/*import net.irisshaders.iris.mixin.LevelRendererAccessor;
*///?}
import org.polyfrost.lint.annotations.AllowInjector;

@Mixin(value = LevelRenderer.class, priority = 1500)
public class MixinLevelRenderer {
    @Unique
    private static final String POLYDIUM$IRIS_MIXIN = "net.irisshaders.iris.mixin.MixinLevelRenderer";
    @SuppressWarnings("UnusedVariable") // only read on some Minecraft versions
    @Unique
    private static final String POLYDIUM$IRIS_SKY_MIXIN = "net.irisshaders.iris.mixin.MixinLevelRenderer_Sky";

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$setupPipeline")
    @WrapWithCondition(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/uniforms/IrisTimeUniforms;updateTime()V"), require = 0, expect = 0)
    private boolean polydium$deferUpdateTime() {
        return false;
    }

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$setupPipeline")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/pipeline/PipelineManager;preparePipeline(Lnet/irisshaders/iris/shaderpack/materialmap/NamespacedId;)Lnet/irisshaders/iris/pipeline/WorldRenderingPipeline;"), require = 0, expect = 0)
    private WorldRenderingPipeline polydium$updateTimeWithPack(PipelineManager manager, NamespacedId dimension, Operation<WorldRenderingPipeline> original) {
        WorldRenderingPipeline pipeline = original.call(manager, dimension);
        if (pipeline instanceof IrisRenderingPipeline) IrisTimeUniforms.updateTime();
        return pipeline;
    }

    //? if >= 1.21.4 {
    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$beginLevelRender")
    @AllowInjector.CancellableInject(reason = "Skips one Iris handler while no shader pack is in use; it targets that handler only")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipEmptySetupPass(CallbackInfo ci) {
        if (!Iris.isPackInUseQuick()) ci.cancel();
    }
    //?}

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$endLevelRender")
    @WrapWithCondition(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V"), require = 0, expect = 0)
    private boolean polydium$pushIrisFinal(ProfilerFiller profiler, String name) {
        if (Iris.isPackInUseQuick()) profiler.push(name);
        return false;
    }

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$endLevelRender")
    @Inject(method = "@MixinSquared:Handler", at = @At("TAIL"), require = 0, expect = 0)
    private void polydium$popIrisFinal(CallbackInfo ci) {
        if (Iris.isPackInUseQuick()) /*? if >= 1.21.4 {*/Profiler.get()/*?} else {*//*Minecraft.getInstance().getProfiler()*//*?}*/.pop();
    }

    // Iris 1.12 skips its translucent setup without a pack on its own
    //? if < 26.3 {
    /*@TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$beginTranslucents")
    @AllowInjector.CancellableInject(reason = "Skips one Iris handler while no shader pack is in use; it targets that handler only")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$skipTranslucentSetup(CallbackInfo ci) {
        if (!Iris.isPackInUseQuick()) ci.cancel();
    }
    *///?}

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$beginTranslucents")
    @WrapWithCondition(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V"), require = 0, expect = 0)
    private boolean polydium$pushPreTranslucent(ProfilerFiller profiler, String name) {
        profiler.push(name);
        return false;
    }

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$beginTranslucents")
    @Inject(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/irisshaders/iris/pipeline/WorldRenderingPipeline;beginTranslucents()V", shift = At.Shift.AFTER), require = 0, expect = 0)
    private void polydium$popPreTranslucent(CallbackInfo ci) {
        /*? if >= 1.21.4 {*/Profiler.get()/*?} else {*//*Minecraft.getInstance().getProfiler()*//*?}*/.pop();
    }

    //? if >= 26.1 {
    //? if >= 26.2 {
    @Unique
    private static final String POLYDIUM$MAIN_CAMERA = "Lnet/minecraft/client/renderer/GameRenderer;mainCamera()Lnet/minecraft/client/Camera;";
    //?} else {
    /*@Unique
    private static final String POLYDIUM$MAIN_CAMERA = "Lnet/minecraft/client/renderer/GameRenderer;getMainCamera()Lnet/minecraft/client/Camera;";
    *///?}

    @TargetHandler(mixin = POLYDIUM$IRIS_SKY_MIXIN, name = "preRenderSky")
    @AllowInjector.OriginalCall(reason = "Reads the fog type from the extracted render state, which the live lookup can't see")
    //~ if >= 26.4 'getFluidInCamera' -> 'getFogType'
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;getFogType()Lnet/minecraft/world/level/material/FogType;"), require = 0, expect = 0)
    private static FogType polydium$extractedFogType(Camera camera, Operation<FogType> original) {
        return /*? if >= 26.2 {*/Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState/*?} else {*//*((LevelRendererAccessor) Minecraft.getInstance().levelRenderer).getLevelRenderState()*//*?}*/.cameraRenderState.fogType;
    }

    @AllowInjector.OriginalCall(reason = "Only feeds the fog type lookup above, which now reads the extracted render state")
    @TargetHandler(mixin = POLYDIUM$IRIS_SKY_MIXIN, name = "preRenderSky")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = POLYDIUM$MAIN_CAMERA), require = 0, expect = 0)
    private static @Nullable Camera polydium$skipMainCamera(GameRenderer gameRenderer, Operation<Camera> original) {
        return null;
    }

    @AllowInjector.OriginalCall(reason = "Only feeds the fog type lookup above, which now reads the extracted render state")
    @TargetHandler(mixin = POLYDIUM$IRIS_SKY_MIXIN, name = "preRenderSky")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;position()Lnet/minecraft/world/phys/Vec3;"), require = 0, expect = 0)
    private static @Nullable Vec3 polydium$skipCameraPosition(Camera camera, Operation<Vec3> original) {
        return null;
    }

    @AllowInjector.OriginalCall(reason = "Only feeds the fog type lookup above, which now reads the extracted render state")
    @TargetHandler(mixin = POLYDIUM$IRIS_SKY_MIXIN, name = "preRenderSky")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;entity()Lnet/minecraft/world/entity/Entity;"), require = 0, expect = 0)
    private static @Nullable Entity polydium$skipCameraEntity(Camera camera, Operation<Entity> original) {
        return null;
    }
    //?}

    //? if < 1.21.4 {
    /*@TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$renderSky$tiltSun")
    @WrapOperation(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lcom/mojang/math/Axis;rotationDegrees(F)Lorg/joml/Quaternionf;"), require = 0, expect = 0)
    private @Nullable Quaternionf polydium$noZeroTiltQuaternion(Axis axis, float degrees, Operation<Quaternionf> original) {
        return degrees != 0 ? original.call(axis, degrees) : null;
    }

    @TargetHandler(mixin = POLYDIUM$IRIS_MIXIN, name = "iris$renderSky$tiltSun")
    @WrapWithCondition(method = "@MixinSquared:Handler", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;mulPose(Lorg/joml/Quaternionf;)V"), require = 0, expect = 0)
    private boolean polydium$skipZeroTilt(PoseStack poseStack, Quaternionf rotation) {
        return rotation != null;
    }
    *///?}
}
