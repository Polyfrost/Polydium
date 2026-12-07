package org.polyfrost.polydium.mixin.client.compat;

//? if >= 1.21.4 && < 1.21.5 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import org.lwjgl.opengl.GL33C;
import org.polyfrost.polydium.compat.IntelSafePresent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RenderTarget.class)
public abstract class MixinRenderTargetIntelPresent {
    @Shadow
    public int frameBufferId;

    @WrapOperation(method = "blitToScreen(II)V", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/GlStateManager;_glBlitFrameBuffer(IIIIIIIIII)V"))
    private void polydium$drawInsteadOfBlit(int srcX0, int srcY0, int srcX1, int srcY1, int dstX0, int dstY0, int dstX1, int dstY1,
                                            int mask, int filter, Operation<Void> original) {
        if (IntelSafePresent.enabled() && IntelSafePresent.present(this.frameBufferId, GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING),
                srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1))
            return;

        original.call(srcX0, srcY0, srcX1, srcY1, dstX0, dstY0, dstX1, dstY1, mask, filter);
    }
}
*///?}
