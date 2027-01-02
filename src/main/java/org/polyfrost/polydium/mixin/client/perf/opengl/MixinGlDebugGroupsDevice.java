package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.4 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.device.GpuDebugOptions;
import com.mojang.renderpearl.backend.opengl.GlDebugLabel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class MixinGlDebugGroupsDevice {
    @Unique
    private static final int polydium$DEFAULT_LOG_LEVEL = 1;

    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlDebugLabel;create(Lorg/lwjgl/opengl/GLCapabilities;Ljava/util/Set;)Lcom/mojang/renderpearl/backend/opengl/GlDebugLabel;"), require = 0)
    private GlDebugLabel polydium$disableDebugGroups(GlDebugLabel labels, @Local(argsOnly = true) GpuDebugOptions options) {
        boolean debugging = options.useValidationLayers() || options.shaderDebug() || options.logLevel() > polydium$DEFAULT_LOG_LEVEL;
        if (!debugging && labels instanceof GlDebugLabel.Core core)
            core.polydium$disableDebugGroups();

        return labels;
    }
}
//?}
