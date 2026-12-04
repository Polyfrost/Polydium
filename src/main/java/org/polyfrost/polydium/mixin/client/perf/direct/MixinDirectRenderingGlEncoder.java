package org.polyfrost.polydium.mixin.client.perf.direct;

//? if >= 1.21.5 {
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL30C;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.joml.Vector4fc;
//?} else {
/*import net.minecraft.util.ARGB;
*///?}

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinDirectRenderingGlEncoder {
    @Inject(method = "clearColorTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$clearWindowColor(GpuTexture texture, /*? if >= 26.2 {*/Vector4fc/*?} else {*//*int*//*?}*/ color, CallbackInfo ci) {
        if (!DirectRendering.active() || !DirectRendering.isMainColor(texture))
            return;

        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
        DirectRendering.drewToWindow();
        //? if >= 26.2 {
        GL11C.glClearColor(color.x(), color.y(), color.z(), color.w());
        //?} else {
        /*GL11C.glClearColor(ARGB.redFloat(color), ARGB.greenFloat(color), ARGB.blueFloat(color), ARGB.alphaFloat(color));
        *///?}
        GlStateManager._disableScissorTest();
        GlStateManager._colorMask(/*? if >= 26.1 {*/15/*?} else {*//*true, true, true, true*//*?}*/);
        GlStateManager._clear(GL11C.GL_COLOR_BUFFER_BIT);
        ci.cancel();
    }

    @Inject(method = "clearDepthTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$clearWindowDepth(GpuTexture texture, double depth, CallbackInfo ci) {
        if (!DirectRendering.active() || !DirectRendering.isMainDepth(texture))
            return;

        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
        DirectRendering.drewToWindow();
        GL11C.glClearDepth(depth);
        GlStateManager._depthMask(true);
        GlStateManager._disableScissorTest();
        GlStateManager._clear(GL11C.GL_DEPTH_BUFFER_BIT);
        ci.cancel();
    }

    @Inject(method = "copyTextureToBuffer", at = @At("HEAD"))
    private void polydium$readToBuffer(CallbackInfo ci, @Local(argsOnly = true) GpuTexture source) {
        DirectRendering.mainRead(source);
    }

    @Inject(method = "copyTextureToTexture", at = @At("HEAD"))
    private void polydium$readToTexture(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) GpuTexture source, @Local(argsOnly = true, ordinal = 1) GpuTexture destination) {
        DirectRendering.mainRead(source);
        DirectRendering.mainRead(destination);
    }

    //? if >= 26.2 {
    @Inject(method = "presentTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$skipWindowCopy(CallbackInfo ci) {
        if (DirectRendering.takeWindowPresent())
            ci.cancel();
    }
    //?}

    // The window has no color attachments, only its back buffer, which stays selected as long as glDrawBuffers is not called on it.
    //? if >= 26.3 {
    @WrapOperation(method = "createRenderPass", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V"))
    //?} else if >= 26.2 {
    /*@WrapOperation(method = "trySetup", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/GL33C;glDrawBuffers([I)V"))
    *///?}
    //? if >= 26.2 {
    private void polydium$keepBackBuffer(int[] buffers, Operation<Void> original) {
        if (!DirectRendering.windowPass())
            original.call(buffers);
    }
    //?}
}
//?}
