package org.polyfrost.polydium.mixin.client.fix.iris;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.irisshaders.iris.gl.IrisRenderSystem$DSAARB", remap = false)
public abstract class MixinIrisPaddedDrawBuffersDsa {
    @Unique
    @WrapOperation(method = "drawBuffers(I[I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/ARBDirectStateAccess;glNamedFramebufferDrawBuffers(I[I)V"))
    private void polydium$inline$padDrawBuffers(int framebuffer, int[] buffers, Operation<Void> original) {
        long padded = PaddedDrawBuffers.fill(buffers);
        if (padded == 0L)
            original.call(framebuffer, buffers);
        else
            ARBDirectStateAccess.nglNamedFramebufferDrawBuffers(framebuffer, buffers.length, padded);
    }
}
