package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.NvidiaGl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * GlStateManager binds a GL_FRAMEBUFFER switch as two driver calls, one for the read target and one for the draw
 * target. When both change, binds GL_FRAMEBUFFER once instead, which sets both (the GL spec defines it that way) and
 * leaves the cached bindings the same. One driver call fewer per framebuffer switch.
 */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlStateManager")
public abstract class MixinGlCombinedFramebufferBind {
    @Shadow
    private /*? if < 26.4 {*//*static *//*?}*/int writeFbo;

    @WrapOperation(method = "_glBindFramebuffer", at = {
        @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glBindFramebuffer(II)V", ordinal = 0),
        @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL30;glBindFramebuffer(II)V", ordinal = 0)
    }, require = 0)
    private /*? if < 26.4 {*//*static *//*?}*/void polydium$bindBoth(int readTarget, int framebuffer, Operation<Void> original, @Local(argsOnly = true, ordinal = 0) int target) {
        if (target == 0x8D40 && writeFbo != framebuffer && PolydiumToggles.glCombinedFramebufferBind && NvidiaGl.active()) { // GL_FRAMEBUFFER
            original.call(0x8D40, framebuffer);
            writeFbo = framebuffer; // the draw-target branch after this call then sees nothing to do
            return;
        }
        original.call(readTarget, framebuffer);
    }
}
//?}
