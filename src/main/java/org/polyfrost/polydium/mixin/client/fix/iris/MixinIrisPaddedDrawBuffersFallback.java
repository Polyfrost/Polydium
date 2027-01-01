package org.polyfrost.polydium.mixin.client.fix.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.IrisRenderSystem$DSAUnsupported", remap = false)
public abstract class MixinIrisPaddedDrawBuffersFallback {
    @Unique
    @WrapOperation(method = "drawBuffers(I[I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL32C;glDrawBuffers([I)V"))
    private void polydium$padDrawBuffers(int[] buffers, Operation<Void> original) {
        PaddedDrawBuffers.drawBuffers(buffers, original);
    }
}
