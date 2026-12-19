package org.polyfrost.polydium.mixin.client.perf.vulkan.backport;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Arrays;
import java.util.function.Supplier;
import org.polyfrost.polydium.compat.Mods;
import org.polyfrost.polydium.vulkan.IrisVulkanGate;
import org.polyfrost.polydium.vulkan.VulkanActive;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = {
        "com.seibel.distanthorizons.common.AbstractModInitializer",
        "com.seibel.distanthorizons.common.wrappers.DependencySetup",
        "com.seibel.distanthorizons.common.render.blaze.util.BlazeDhVertexFormatUtil",
        "com.seibel.distanthorizons.core.util.math.Mat4f"
}, remap = false)
public class MixinVulkanBackendListDistantHorizons {
    @AllowInjector.CancellableInject(reason = "Distant Horizons' Iris accessor uses OpenGL, which crashes on the Vulkan backend")
    @Inject(method = "tryCreateModCompatAccessor(Ljava/lang/String;Ljava/lang/Class;Ljava/util/function/Supplier;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipIris(String modId, Class<?> accessorClass, Supplier<?> accessorConstructor, CallbackInfo ci) {
        if (polydium$irisUnusable() && "iris".equals(modId))
            ci.cancel();
    }

    @AllowInjector.CancellableInject(reason = "Distant Horizons' Iris accessor uses OpenGL, which crashes on the Vulkan backend")
    @Inject(method = "tryCreateModCompatAccessor([Ljava/lang/String;Ljava/lang/Class;Ljava/util/function/Supplier;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void polydium$skipIris(String[] modIds, Class<?> accessorClass, Supplier<?> accessorConstructor, CallbackInfo ci) {
        if (polydium$irisUnusable() && Arrays.asList(modIds).contains("iris"))
            ci.cancel();
    }

    // Distant Horizons before 3.4.0 crashes on purpose when it sees Iris with its Blaze3D engine
    @Unique
    private static boolean polydium$irisUnusable() {
        return IrisVulkanGate.placeholder() || Mods.loadedBefore("distanthorizons", "3.4.0-");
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
