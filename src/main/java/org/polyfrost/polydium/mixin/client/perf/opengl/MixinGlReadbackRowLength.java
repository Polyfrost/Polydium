package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import org.lwjgl.opengl.GL12C;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlReadbackRowLength {
    @Inject(
            //? if >= 26.4 {
            method = "copyTextureToBuffer(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;JIIIII)V",
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glReadPixels(IIIIIIJ)V", shift = At.Shift.AFTER)
            //?} else {
            /*method = "copyTextureToBuffer(Lcom/mojang/renderpearl/api/textures/GpuTexture;Lcom/mojang/renderpearl/api/buffers/GpuBuffer;JLjava/lang/Runnable;IIIII)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlStateManager;_readPixels(IIIIIIJ)V", shift = At.Shift.AFTER)
            *///?}
    )
    private void polydium$resetPackRowLength(CallbackInfo ci) {
        GL12C.glPixelStorei(GL12C.GL_PACK_ROW_LENGTH, 0);
    }
}
//?}
