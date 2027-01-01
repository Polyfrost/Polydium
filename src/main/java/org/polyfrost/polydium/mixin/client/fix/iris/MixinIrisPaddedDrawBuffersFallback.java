package org.polyfrost.polydium.mixin.client.fix.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.opengl.GL20C;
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
    private void polydium$inline$padDrawBuffers(int[] buffers, Operation<Void> original) {
        long padded = PaddedDrawBuffers.fill(buffers);
        if (padded == 0L)
            original.call((Object) buffers);
        else
            GL20C.nglDrawBuffers(buffers.length, padded);
    }
}
