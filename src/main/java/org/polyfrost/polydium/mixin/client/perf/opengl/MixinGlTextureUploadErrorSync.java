package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlTextureUploadErrorSync {
    @WrapOperation(method = {"writeToTexture", "copyBufferToTexture"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;clearGlErrors()V"),
            require = 2)
    private void polydium$skipClear(Operation<Void> original) {
    }

    @WrapOperation(method = {"writeToTexture", "copyBufferToTexture"},
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glGetError()I"),
            require = 2)
    private int polydium$skipCheck(Operation<Integer> original) {
        return 0;
    }
}
*///?}
