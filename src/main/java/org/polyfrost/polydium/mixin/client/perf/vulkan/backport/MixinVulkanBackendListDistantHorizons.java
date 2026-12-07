package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Arrays;
import java.util.function.Supplier;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = {
    "com.seibel.distanthorizons.common.AbstractModInitializer",
    "com.seibel.distanthorizons.common.wrappers.DependencySetup",
    "com.seibel.distanthorizons.common.render.blaze.util.BlazeDhVertexFormatUtil",
    "com.seibel.distanthorizons.core.util.math.Mat4f",
    "com.seibel.distanthorizons.fabric.wrappers.modAccessor.IrisAccessor"
}, remap = false)
public class MixinVulkanBackendListDistantHorizons {
    @Inject(method = "tryCreateModCompatAccessor(Ljava/lang/String;Ljava/lang/Class;Ljava/util/function/Supplier;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipIris(String modId, Class<?> accessorClass, Supplier<?> accessorConstructor, CallbackInfo ci) {
        if (IrisVulkanGate.placeholder() && "iris".equals(modId))
            ci.cancel();
    }

    @Inject(method = "tryCreateModCompatAccessor([Ljava/lang/String;Ljava/lang/Class;Ljava/util/function/Supplier;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipIris(String[] modIds, Class<?> accessorClass, Supplier<?> accessorConstructor, CallbackInfo ci) {
        if (IrisVulkanGate.placeholder() && Arrays.asList(modIds).contains("iris"))
            ci.cancel();
    }

    // DH builds before 26.3 hardcode false here and force OpenGL whenever Iris is present
    @Inject(method = "supportsMultiBackend()Z", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$nestedIrisVulkan(CallbackInfoReturnable<Boolean> cir) {
        if (IrisVulkanGate.applied && !IrisVulkanGate.placeholder())
            cir.setReturnValue(true);
    }

    @WrapOperation(method = {"setRenderingApiBindings", "<clinit>"}, at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/core/config/types/ConfigEntry;get()Ljava/lang/Object;"), require = 0)
    private static Object polydium$blazeOnVulkan(@Coerce Object entry, Operation<Object> original) {
        Object api = original.call(entry);
        return VulkanActive.active && api instanceof Enum<?> value ? Enum.valueOf(value.getDeclaringClass(), "BLAZE_3D") : api;
    }

    @WrapOperation(method = "setRenderingApiBindingsFromConfigAsync", at = @At(value = "INVOKE", target = "Lcom/seibel/distanthorizons/core/config/types/ConfigEntry;get()Ljava/lang/Object;"), require = 0)
    private Object polydium$blazeOnVulkanAsync(@Coerce Object entry, Operation<Object> original) {
        return polydium$blazeOnVulkan(entry, original);
    }
}
