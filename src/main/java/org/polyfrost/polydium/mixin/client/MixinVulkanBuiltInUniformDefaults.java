package org.polyfrost.polydium.mixin.client;

import org.jspecify.annotations.Nullable;

//? if >= 26.2 && < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.backend.vulkan.VulkanRenderPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.HashMap;

@Mixin(VulkanRenderPass.class)
public abstract class MixinVulkanBuiltInUniformDefaults {
    @WrapOperation(
        method = "pushDescriptors",
        at = @At(value = "INVOKE", target = "Ljava/util/HashMap;get(Ljava/lang/Object;)Ljava/lang/Object;", ordinal = 1)
    )
    @SuppressWarnings("NonApiType") // the wrapped call's receiver is a HashMap
    private @Nullable Object polydium$defaultBuiltIn(HashMap<Object, Object> uniforms, Object name, Operation<Object> original) {
        Object value = original.call(uniforms, name);
        return value != null ? value : polydium$builtIn((String) name);
    }

    @Unique
    private static @Nullable Object polydium$builtIn(String name) {
        return switch (name) {
            case "Projection" -> RenderSystem.getProjectionMatrixBuffer();
            case "Fog" -> RenderSystem.getShaderFog();
            case "Lighting" -> RenderSystem.getShaderLights();
            case "Globals" -> {
                GpuBuffer globals = RenderSystem.getGlobalSettingsUniform();
                yield globals != null ? globals.slice() : null;
            }
            default -> null;
        };
    }
}
*///?}
