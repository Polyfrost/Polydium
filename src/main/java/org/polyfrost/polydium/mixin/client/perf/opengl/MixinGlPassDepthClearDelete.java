package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import org.polyfrost.polydium.client.perf.GlPassDepthClear;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * See {@link MixinGlPassDepthClear}. Must apply: without it, a deleted framebuffer's reused id could be cleared in.
 */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlStateManager")
public abstract class MixinGlPassDepthClearDelete {
    @Inject(method = "_glDeleteFramebuffers", at = @At("HEAD"))
    private /*? if < 26.4 {*//*static *//*?}*/void polydium$forgetPass(int framebuffer, CallbackInfo ci) {
        GlPassDepthClear.deleted(framebuffer);
    }
}
//?}
