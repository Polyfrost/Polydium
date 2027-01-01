package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.compat.PaddedDrawBuffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlPaddedDrawBuffers {
    @Unique
    @WrapOperation(method = /*? if >= 26.4 {*/"beginSubpass"/*?} else {*//*"createRenderPass"*//*?}*/, at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V"))
    private void polydium$padDrawBuffers(int[] buffers, Operation<Void> original) {
        PaddedDrawBuffers.drawBuffers(buffers, original);
    }

    //? if >= 26.4 {
    @Unique
    @WrapOperation(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers(I)V"))
    private void polydium$padClearDrawBuffer(int buffer, Operation<Void> original) {
        PaddedDrawBuffers.drawBuffer(buffer, original);
    }
    //?}
}
//?}
