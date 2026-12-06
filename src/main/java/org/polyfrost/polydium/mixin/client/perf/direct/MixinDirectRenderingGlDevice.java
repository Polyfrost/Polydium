package org.polyfrost.polydium.mixin.client.perf.direct;

//? if >= 1.21.5 {
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class MixinDirectRenderingGlDevice {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void polydium$checkWindowDepth(CallbackInfo ci) {
        boolean windowBound = GL11C.glGetInteger(GL30C.GL_DRAW_FRAMEBUFFER_BINDING) == 0;

        DirectRendering.glBackend(windowBound ? GL30C.glGetFramebufferAttachmentParameteri(GL30C.GL_DRAW_FRAMEBUFFER, GL11C.GL_DEPTH, GL30C.GL_FRAMEBUFFER_ATTACHMENT_DEPTH_SIZE) : 0);
    }
}
//?}
