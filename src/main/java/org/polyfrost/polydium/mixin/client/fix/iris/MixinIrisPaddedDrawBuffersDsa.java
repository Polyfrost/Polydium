package org.polyfrost.polydium.mixin.client.fix.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.opengl.ARBDirectStateAccess;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.irisshaders.iris.gl.IrisRenderSystem$DSAARB", remap = false)
public abstract class MixinIrisPaddedDrawBuffersDsa {
    @WrapOperation(method = "drawBuffers(I[I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/ARBDirectStateAccess;glNamedFramebufferDrawBuffers(I[I)V"), require = 0)
    private void polydium$padDrawBuffers(int framebuffer, int[] buffers, Operation<Void> original) {
        long padded = PaddedDrawBuffers.fill(buffers);
        if (padded == 0L)
            original.call(framebuffer, buffers);
        else
            ARBDirectStateAccess.nglNamedFramebufferDrawBuffers(framebuffer, buffers.length, padded);
    }
}
//?}
