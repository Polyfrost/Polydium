package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//? if < 26.2
//import com.mojang.blaze3d.opengl.GlTextureView;
import com.mojang.renderpearl.api.textures.GpuTexture;
//? if >= 26.2
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
//? if >= 26.2 {
import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment;
import com.mojang.renderpearl.backend.opengl.FrameBufferCache;
//?}
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.lwjgl.opengl.GL33C;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.GlPassDepthClear;
import org.polyfrost.polydium.client.perf.NvidiaGl;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
//? if >= 26.4
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
//? if >= 26.4
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 26.2 {

import java.util.List;
//?}

/**
 * clearDepthTexture attaches the depth texture to the shared drawFbo, binds it, turns its draw buffer off and on,
 * clears and detaches again: seven driver calls on a framebuffer the driver must validate again, twice a frame (before
 * the hand and before the GUI), and the next pass then binds its own framebuffer. Clears the depth in the cached
 * framebuffer of the last render pass that had this depth texture attached instead, with the state vanilla sets: a
 * bind (none when it is still bound) and a glClear, and the next pass on it needs no bind. Only the depth bit is
 * cleared, so its color attachments are untouched.
 *
 * The framebuffer is the one the game's cache returned for the pass's own attachments, not whatever is bound after
 * the pass starts, so it is known to hold that depth texture at level 0: a cached framebuffer keeps the attachments of
 * its key. The entry belongs to this encoder and to the texture object itself, and is dropped when the framebuffer is
 * deleted (MixinGlPassDepthClearDelete, a required dependency in PolydiumMixinPlugin) or the encoder closes; a closed
 * texture, another texture object (even with the old GL id), several levels or layers clear the vanilla way.
 * With Fewer Framebuffer Switches off (or its mixin off), framebuffer 0 is bound again afterwards, as vanilla does.
 *
 * Before 26.2 the color texture's view holds the cache and the encoder has no close: it lives as long as the GL context.
 */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlPassDepthClear {
    @Unique
    private static final String polydium$LAZY_UNBIND = "org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlLazyFramebufferUnbind";
    @Unique
    private static final boolean polydium$lazyUnbindApplied = !PolydiumMixinPlugin.isDisabled(polydium$LAZY_UNBIND) && !PolydiumMixinPlugin.standsDown(polydium$LAZY_UNBIND);
    //? if >= 26.4 {
    @Shadow
    @Final
    private GlStateManager stateManager;
    //?}

    //? if >= 26.2 {
    @WrapOperation(method = /*? if >= 26.4 {*/"beginSubpass"/*?} else {*//*"createRenderPass"*//*?}*/, at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/FrameBufferCache;getFbo(Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;Ljava/util/List;Lcom/mojang/renderpearl/backend/opengl/FrameBufferAttachment;)I"))
    private int polydium$rememberPass(FrameBufferCache cache, DirectStateAccess dsa, List<FrameBufferAttachment> colors, FrameBufferAttachment depth, Operation<Integer> original) {
        int fbo = original.call(cache, dsa, colors, depth);
        if (NvidiaGl.active() && depth != null && depth.fboMipLevel() == 0)
            GlPassDepthClear.pass(this, fbo, depth instanceof GpuTextureView view ? view.texture() : depth);
        return fbo;
    }
    //?} else {
    /*//? if >= 26.1 {
    @WrapOperation(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPassBackend;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlTextureView;getFbo(Lcom/mojang/blaze3d/opengl/DirectStateAccess;Lcom/mojang/blaze3d/textures/GpuTexture;)I"))
    //?} else
    /^@WrapOperation(method = "createRenderPass(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalInt;Lcom/mojang/blaze3d/textures/GpuTextureView;Ljava/util/OptionalDouble;)Lcom/mojang/blaze3d/systems/RenderPass;", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlTextureView;getFbo(Lcom/mojang/blaze3d/opengl/DirectStateAccess;Lcom/mojang/blaze3d/textures/GpuTexture;)I"))^/
    private int polydium$rememberPass(GlTextureView color, DirectStateAccess dsa, GpuTexture depth, Operation<Integer> original) {
        int fbo = original.call(color, dsa, depth);
        // The color view's level is the depth texture's level too. A clear only reaches as far as the smallest attachment.
        if (NvidiaGl.active() && depth != null && color.baseMipLevel() == 0 && color.getWidth(0) >= depth.getWidth(0) && color.getHeight(0) >= depth.getHeight(0))
            GlPassDepthClear.pass(this, fbo, depth);
        return fbo;
    }
    *///?}

    //? if >= 26.4 {
    @Inject(method = "clearDepthTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlDevice;ensureCurrent()V", shift = At.Shift.AFTER), cancellable = true)
    //?} else if >= 26.1 {
    /*@Inject(method = "clearDepthTexture", at = @At("HEAD"), cancellable = true)
    *///?} else
    /*@Inject(method = "clearDepthTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/opengl/GlCommandEncoder;verifyDepthTexture(Lcom/mojang/blaze3d/textures/GpuTexture;)V", shift = At.Shift.AFTER), cancellable = true)*/
    private void polydium$clearInPassFbo(GpuTexture depthTexture, double clearDepth, CallbackInfo ci) {
        if (!PolydiumToggles.glPassDepthClear) return;
        int fbo = GlPassDepthClear.framebufferFor(this, depthTexture, depthTexture.isClosed(), depthTexture.getMipLevels(), depthTexture.getDepthOrLayers());
        if (fbo == 0) return;
        GL33C.glClearDepth(clearDepth);
        //? if >= 26.4 {
        this.stateManager._depthMask(true);
        this.stateManager._disableScissorTest();
        this.stateManager._glBindFramebuffer(0x8D40, fbo); // GL_FRAMEBUFFER, as vanilla binds drawFbo
        //?} else {
        /*GlStateManager._depthMask(true);
        GlStateManager._disableScissorTest();
        GlStateManager._glBindFramebuffer(0x8D40, fbo); // GL_FRAMEBUFFER, as vanilla binds drawFbo
        *///?}
        GlStateManager._clear(256); // GL_DEPTH_BUFFER_BIT
        if (!PolydiumToggles.glLazyFramebufferUnbind || !polydium$lazyUnbindApplied)
            /*? if >= 26.4 {*/this.stateManager/*?} else {*//*GlStateManager*//*?}*/._glBindFramebuffer(0x8D40, 0); // vanilla's unbind at the end of the clear
        ci.cancel();
    }

    //? if >= 26.2 {
    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$forgetPassOnClose(CallbackInfo ci) {
        GlPassDepthClear.closed(this);
    }
    //?}
}
//?}
