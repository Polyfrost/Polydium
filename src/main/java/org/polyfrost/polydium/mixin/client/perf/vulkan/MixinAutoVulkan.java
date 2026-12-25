package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.DeviceType;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
//? if < 26.4
//import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.client.PreferredGraphicsApi;
import net.minecraft.client.main.GameConfig;
import org.polyfrost.polydium.client.VulkanPrompt;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
//? if < 26.4
//import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import java.util.Arrays;

@Mixin(Minecraft.class)
public abstract class MixinAutoVulkan {

    @Shadow
    @Final
    public Options options;

    @Shadow
    private boolean gameLoadFinished;

    @ModifyArg(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;initRenderer"))
    private GpuDevice polydium$undoFailedVulkan(GpuDevice device, @Local(argsOnly = true) GameConfig config) {
        if (config.game.forcedGraphicsApi != null || EarlyVulkan.openGlOnce || !EarlyVulkan.switchPending())
            return device;
        if (this.options.preferredGraphicsBackend().get() == PreferredGraphicsApi.VULKAN
                && !"Vulkan".equalsIgnoreCase(device.getDeviceInfo().backendName())) {
            EarlyVulkan.markFailed("automatic Vulkan switch failed, started on " + device.getDeviceInfo().backendName());
            this.options.preferredGraphicsBackend().set(PreferredGraphicsApi.DEFAULT);
            this.options.save();
            return device;
        }
        // A dGPU without a Vulkan driver (e.g. GeForce 210) passes the name check, then Vulkan lands on the iGPU
        if (this.options.preferredGraphicsBackend().get() == PreferredGraphicsApi.VULKAN
                && device.getDeviceInfo().type() == DeviceType.INTEGRATED && !EarlyVulkan.appleArm()) {
            EarlyVulkan.markFailed("automatic Vulkan switch picked integrated GPU " + device.getDeviceInfo().name());
            this.options.preferredGraphicsBackend().set(PreferredGraphicsApi.OPENGL);
            this.options.save();
            return device;
        }
        if (this.options.preferredGraphicsBackend().get() == PreferredGraphicsApi.VULKAN)
            EarlyVulkan.setGraphicsApi("vulkan");
        EarlyVulkan.finishSwitch();
        return device;
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;initRenderer", shift = At.Shift.AFTER))
    private void polydium$refuseStreamproof(CallbackInfo ci) {
        if (!FabricLoader.getInstance().isModLoaded("streamproof") || !"Vulkan".equalsIgnoreCase(RenderSystem.getDevice().getDeviceInfo().backendName()))
            return;
        this.options.startedCleanly = true;
        this.options.save();
        EarlyVulkan.markVulkanStart(false);
        throw new IllegalStateException(EarlyVulkan.streamproofOnVulkan());
    }

    //? if >= 26.4 {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/PreferredGraphicsApi;getBackendsToTry()[Lcom/mojang/renderpearl/api/device/GpuBackend;"))
    private GpuBackend[] polydium$chooseBackends(PreferredGraphicsApi api, Operation<GpuBackend[]> original, @Local(argsOnly = true) GameConfig config) {
        boolean vulkanUnfinished = false;
        if (config.game.forcedGraphicsApi == null) {
            if (EarlyVulkan.vulkanStartUnfinished()) {
                vulkanUnfinished = true;
                if (EarlyVulkan.consumeVulkanWorked() || api == PreferredGraphicsApi.OPENGL) {
                    LoggerFactory.getLogger("polydium/vulkan").warn("Last Vulkan startup did not finish: starting on OpenGL once, keeping the graphics API setting");
                    EarlyVulkan.openGlOnce = true;
                } else {
                    EarlyVulkan.markFailed("last game startup did not finish");
                    this.options.preferredGraphicsBackend().set(PreferredGraphicsApi.DEFAULT);
                    this.options.save();
                    api = PreferredGraphicsApi.DEFAULT;
                }
            }
            if (api == PreferredGraphicsApi.DEFAULT && EarlyVulkan.failed())
                EarlyVulkan.openGlOnce = true;
            // EarlyVulkan has not written explicit OpenGL for this iGPU yet (unclean start or old options version)
            else if (api == PreferredGraphicsApi.DEFAULT && !EarlyVulkan.switched() && Boolean.FALSE.equals(EarlyVulkan.vulkanEligible()))
                api = PreferredGraphicsApi.OPENGL;
        }
        if (EarlyVulkan.openGlOnce)
            api = PreferredGraphicsApi.OPENGL;
        GpuBackend[] backends = original.call(api);
        return vulkanUnfinished ? Arrays.stream(backends).filter(backend -> !(backend instanceof VulkanBackend)).toArray(GpuBackend[]::new) : backends;
    }
    //?} else {
    /*@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;set(Ljava/lang/Object;)V", ordinal = 0), slice = @Slice(
        from = @At(value = "CONSTANT", args = "stringValue=Detected unexpected shutdown during last game startup: resetting preferred graphics API to Default")))
    private void polydium$markVanillaReset(OptionInstance<Object> option, Object value, Operation<Void> original) {
        if (!EarlyVulkan.vulkanStartUnfinished()) {
            LoggerFactory.getLogger("polydium/vulkan").info("Keeping Vulkan: the unfinished startup was not a Vulkan start");
            return;
        }
        if (EarlyVulkan.consumeVulkanWorked()) {
            LoggerFactory.getLogger("polydium/vulkan").warn("Last Vulkan startup did not finish: starting on OpenGL once, keeping Vulkan selected");
            EarlyVulkan.openGlOnce = true;
            return;
        }
        EarlyVulkan.markFailed("last game startup did not finish");
        original.call(option, value);
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/PreferredGraphicsApi;getBackendsToTry()[Lcom/mojang/renderpearl/api/device/GpuBackend;"))
    private GpuBackend[] polydium$chooseBackends(PreferredGraphicsApi api, Operation<GpuBackend[]> original, @Local(argsOnly = true) GameConfig config) {
        if (EarlyVulkan.openGlOnce)
            api = PreferredGraphicsApi.OPENGL;
        GpuBackend[] backends = original.call(api);
        if (config.game.forcedGraphicsApi == null && EarlyVulkan.vulkanStartUnfinished())
            return Arrays.stream(backends).filter(backend -> !(backend instanceof VulkanBackend)).toArray(GpuBackend[]::new);
        return backends;
    }
    *///?}

    //? if >= 26.3 {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuBackend;loadLibrary()V"))
    private void polydium$markVulkanStart(GpuBackend backend, Operation<Void> original) {
        EarlyVulkan.markVulkanStart(backend instanceof VulkanBackend);
        original.call(backend);
    }
    //?} else {
    /*@Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwDefaultWindowHints()V", remap = false))
    private void polydium$markVulkanStart(CallbackInfo ci, @Local GpuBackend backend) {
        EarlyVulkan.markVulkanStart(backend instanceof VulkanBackend);
    }
    *///?}

    @Inject(method = "onGameLoadFinished", at = @At("TAIL"))
    private void polydium$finishVulkanStart(CallbackInfo ci) {
        EarlyVulkan.markVulkanStart(false);
        boolean vulkan = "Vulkan".equalsIgnoreCase(RenderSystem.getDevice().getDeviceInfo().backendName());
        if (vulkan)
            EarlyVulkan.markVulkanWorked();
        VulkanPrompt.loadFinished(vulkan, this.options.preferredGraphicsBackend().get().toString());
    }

    //? if < 26.4 {
    /*@Inject(method = "onGameLoadFinished", at = @At("HEAD"))
    private void polydium$restoreDefaultAfterForcedOpenGl(CallbackInfo ci) {
        if (EarlyVulkan.vanillaOpenGl && this.options.preferredGraphicsBackend().get() == PreferredGraphicsApi.OPENGL)
            this.options.preferredGraphicsBackend().set(PreferredGraphicsApi.DEFAULT);
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;set(Ljava/lang/Object;)V", ordinal = 0), slice = @Slice(
        from = @At(value = "CONSTANT", args = "stringValue=Detected unexpected shutdown during last game startup: forcing preferred graphics API to OpenGL")))
    private void polydium$markVanillaOpenGl(CallbackInfo ci) {
        EarlyVulkan.vanillaOpenGl = true;
    }
    *///?}

    @Inject(method = "saveReport(Ljava/io/File;Lnet/minecraft/CrashReport;I)I", at = @At("HEAD"))
    private static void polydium$keepVulkanOnJavaCrash(CallbackInfoReturnable<Integer> cir, @Local(argsOnly = true) CrashReport crash) {
        if (EarlyVulkan.renderCrash(crash.getException()))
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null)
            mc.options.startedCleanly = true;
        EarlyVulkan.markStartClean();
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void polydium$keepVulkanOnLoadingClose(CallbackInfo ci) {
        if (!this.gameLoadFinished && this.options != null) {
            this.options.startedCleanly = true;
            this.options.save();
            EarlyVulkan.markVulkanStart(false);
        }
    }
}
//?}
//? if >= 1.21.11 && < 26.2 {
/*import com.llamalad7.mixinextras.sugar.Local;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.polyfrost.polydium.client.VulkanPrompt;
import org.polyfrost.polydium.early.EarlyVulkan;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.polyfrost.polydium.vulkan.GraphicsApi;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
public abstract class MixinAutoVulkan {

    @Shadow
    @Final
    public Options options;

    @Shadow
    private boolean gameLoadFinished;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void polydium$undoFailedVulkan(CallbackInfo ci) {
        if (PolydiumMixinPlugin.SODIUM_BLOCKS_VULKAN) {
            EarlyVulkan.retrySodiumBlockedFailure();
            return;
        }
        if (!EarlyVulkan.switchPending())
            return;
        if (EarlyVulkan.vulkanAtStartup() && !VulkanActive.active) {
            EarlyVulkan.markFailed("automatic Vulkan switch failed");
            EarlyVulkan.setGraphicsApi("default");
            return;
        }
        if (EarlyVulkan.vulkanAtStartup() && VulkanActive.integrated && !EarlyVulkan.appleArm()) {
            EarlyVulkan.markFailed("automatic Vulkan switch picked an integrated GPU");
            EarlyVulkan.setGraphicsApi("opengl");
            return;
        }
        EarlyVulkan.finishSwitch();
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;initRenderer", shift = At.Shift.AFTER))
    private void polydium$markOpenGlStart(CallbackInfo ci) {
        if (!VulkanActive.active)
            EarlyVulkan.markVulkanStart(false);
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/systems/RenderSystem;initRenderer", shift = At.Shift.AFTER))
    private void polydium$refuseStreamproof(CallbackInfo ci) {
        if (!VulkanActive.active || !FabricLoader.getInstance().isModLoaded("streamproof"))
            return;
        this.options.startedCleanly = true;
        this.options.save();
        EarlyVulkan.markVulkanStart(false);
        throw new IllegalStateException(EarlyVulkan.streamproofOnVulkan());
    }

    @Inject(method = "saveReport(Ljava/io/File;Lnet/minecraft/CrashReport;)I", at = @At("HEAD"))
    private static void polydium$keepVulkanOnJavaCrash(CallbackInfoReturnable<Integer> cir, @Local(argsOnly = true) CrashReport crash) {
        if (!EarlyVulkan.vulkanStartPending() && EarlyVulkan.renderCrash(crash.getException()))
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.options != null)
            mc.options.startedCleanly = true;
        EarlyVulkan.markStartClean();
    }

    @Inject(method = "onGameLoadFinished", at = @At("TAIL"))
    private void polydium$finishVulkanStart(CallbackInfo ci) {
        EarlyVulkan.markVulkanStart(false);
        if (VulkanActive.active)
            EarlyVulkan.markVulkanWorked();
        VulkanPrompt.loadFinished(VulkanActive.active, GraphicsApi.OPTION.get().getSerializedName());
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void polydium$keepVulkanOnLoadingClose(CallbackInfo ci) {
        if (!this.gameLoadFinished && this.options != null) {
            this.options.startedCleanly = true;
            this.options.save();
            EarlyVulkan.markVulkanStart(false);
        }
    }
}
*///?}
