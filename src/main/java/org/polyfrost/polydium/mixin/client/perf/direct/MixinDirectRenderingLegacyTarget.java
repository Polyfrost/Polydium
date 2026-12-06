package org.polyfrost.polydium.mixin.client.perf.direct;

//? if < 1.21.5 {
/*import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL30C;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(RenderTarget.class)
public abstract class MixinDirectRenderingLegacyTarget {
    @Shadow
    public int viewWidth;

    @Shadow
    public int viewHeight;

    @Inject(method = "bindWrite", at = @At("HEAD"), cancellable = true)
    private void polydium$bindWindow(boolean setViewport, CallbackInfo ci) {
        if (DirectRendering.active() && this.polydium$isMain()) {
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
            DirectRendering.drewToWindow();

            if (setViewport)
                GlStateManager._viewport(0, 0, this.viewWidth, this.viewHeight);

            ci.cancel();
        }
    }

    @Inject(method = {"getColorTextureId", "getDepthTextureId"}, at = @At("HEAD"))
    private void polydium$textureRead(CallbackInfoReturnable<Integer> cir) {
        if (this.polydium$isMain())
            DirectRendering.requestOffscreen();
    }

    @Inject(method = "bindRead", at = @At("HEAD"))
    private void polydium$bindRead(CallbackInfo ci) {
        if (this.polydium$isMain())
            DirectRendering.requestOffscreen();
    }

    @Inject(method = "copyDepthFrom", at = @At("HEAD"))
    private void polydium$copyDepth(RenderTarget source, CallbackInfo ci) {
        if (this.polydium$isMain() || polydium$isMain(source))
            DirectRendering.requestOffscreen();
    }

    @Unique
    private boolean polydium$isMain() {
        return polydium$isMain((RenderTarget) (Object) this);
    }

    @Unique
    private static boolean polydium$isMain(RenderTarget target) {
        Minecraft minecraft = Minecraft.getInstance();

        return minecraft != null && minecraft.getMainRenderTarget() == target;
    }
}
*///?}
