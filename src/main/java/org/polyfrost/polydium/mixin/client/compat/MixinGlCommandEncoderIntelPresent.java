package org.polyfrost.polydium.mixin.client.compat;

//? if >= 1.21.5 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import org.polyfrost.polydium.compat.IntelSafePresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlCommandEncoderIntelPresent {
    @WrapOperation(method = "presentTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;blitFrameBuffers(IIIIIIIIIIII)V"))
    private void polydium$drawInsteadOfBlit(DirectStateAccess dsa, int srcFbo, int dstFbo, int srcX0, int srcY0, int srcX1, int srcY1,
                                            int dstX0, int dstY0, int dstX1, int dstY1, int mask, int filter, Operation<Void> original) {
        if (IntelSafePresent.enabled() && IntelSafePresent.present(srcFbo, dstFbo, srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1))
            return;

        original.call(dsa, srcFbo, dstFbo, srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }
}
//?}
