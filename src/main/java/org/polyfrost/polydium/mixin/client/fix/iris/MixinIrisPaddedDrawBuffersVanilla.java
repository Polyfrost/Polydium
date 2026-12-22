package org.polyfrost.polydium.mixin.client.fix.iris;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if >= 26.4
import org.lwjgl.opengl.GL20C;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinIrisPaddedDrawBuffersVanilla {
    @WrapOperation(method = /*? if >= 26.4 {*/"beginSubpass"/*?} else {*//*"createRenderPass"*//*?}*/, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V"))
    private void polydium$padDrawBuffers(int[] buffers, Operation<Void> original) {
        PaddedDrawBuffers.drawBuffers(buffers, original);
    }

    //? if >= 26.4 {
    @WrapOperation(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers(I)V"))
    private void polydium$padClearDrawBuffer(int buffer, Operation<Void> original) {
        long padded = PaddedDrawBuffers.fill(new int[]{buffer});
        if (padded == 0L)
            original.call(buffer);
        else
            GL20C.nglDrawBuffers(1, padded);
    }
    //?}
}
//?}
