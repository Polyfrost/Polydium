package org.polyfrost.polydium.mixin.client.fix.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.lwjgl.opengl.GL20C;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "net.irisshaders.iris.opengl.GlGraphicsShader$Pipeline", remap = false)
public abstract class MixinIrisPaddedDrawBuffersRestore {
    @WrapOperation(method = "restoreDrawBuffers(I)V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL20C;glDrawBuffers([I)V"), require = 0)
    private void polydium$padDrawBuffers(int[] buffers, Operation<Void> original) {
        long padded = PaddedDrawBuffers.fill(buffers);
        if (padded == 0L)
            original.call((Object) buffers);
        else
            GL20C.nglDrawBuffers(buffers.length, padded);
    }
}
//?}
