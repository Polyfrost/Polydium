package org.polyfrost.polydium.mixin.client;

//? if >= 1.21.11 {
import net.minecraft.client.Minecraft;
//? if >= 26.2 {
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Shadow;
//?} else
/*import org.polyfrost.polydium.early.EarlyVulkan;*/
import org.polyfrost.polydium.client.VulkanPrompt;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.device.BackendCreationException;
import com.mojang.renderpearl.api.device.GpuBackend;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.vulkan.VulkanBackend;
import org.polyfrost.polydium.client.VulkanAvailability;
//?} else if >= 26.2 {
/*import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.renderpearl.api.device.BackendCreationException;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.VulkanAvailability;
*///?}

@Mixin(Minecraft.class)
public abstract class MixinVulkanStartupProbe {
    //? if >= 26.2 {
    @Shadow
    @Final
    public Options options;
    //?}

    // Right before the window is created, after vanilla 26.2+ has run its own probe for the Default graphics API
    @Inject(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;createTitle()Ljava/lang/String;"))
    private void polydium$probeVulkan(CallbackInfo ci) {
        //? if >= 26.2 {
        VulkanPrompt.probeAtStartup(this.options.preferredGraphicsBackend().get().toString());
        //?} else
        /*VulkanPrompt.probeAtStartup(EarlyVulkan.graphicsApi());*/
    }

    //? if >= 26.4 {
    // Vanilla no longer probes Vulkan before the window; the real library load and device creation tell why Vulkan is unavailable
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuBackend;loadLibrary()V"))
    private void polydium$recordVulkanLoad(GpuBackend backend, Operation<Void> original) {
        try {
            original.call(backend);
        } catch (Exception e) {
            if (backend instanceof VulkanBackend && e instanceof BackendCreationException)
                VulkanAvailability.record(e.getMessage());
            throw e;
        }
    }

    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/api/device/GpuBackend;createDevice(Ljava/lang/String;ILcom/mojang/renderpearl/api/device/GpuDebugOptions;)Lcom/mojang/renderpearl/api/device/GpuDevice;"))
    private GpuDevice polydium$recordVulkanCreation(GpuBackend backend, String applicationName, int applicationVersion, GpuDebugOptions debugOptions, Operation<GpuDevice> original) {
        if (!(backend instanceof VulkanBackend))
            return original.call(backend, applicationName, applicationVersion, debugOptions);
        try {
            GpuDevice device = original.call(backend, applicationName, applicationVersion, debugOptions);
            VulkanAvailability.record(null);
            return device;
        } catch (Exception e) {
            if (e instanceof BackendCreationException)
                VulkanAvailability.record(e.getMessage());
            throw e;
        }
    }
    //?} else if >= 26.2 {
    /*@ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/vulkan/VulkanBackend;checkBackendAvailable()Lcom/mojang/renderpearl/api/device/BackendCreationException;"))
    private @Nullable BackendCreationException polydium$recordVanillaProbe(@Nullable BackendCreationException unavailable) {
        VulkanAvailability.record(unavailable == null ? null : unavailable.getMessage());
        return unavailable;
    }
    *///?}
}
//?}
