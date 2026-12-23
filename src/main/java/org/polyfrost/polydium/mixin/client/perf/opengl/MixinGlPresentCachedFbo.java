package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import com.mojang.renderpearl.backend.opengl.DirectStateAccess;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import org.lwjgl.system.Platform;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.GlPresentCache;
import org.polyfrost.polydium.client.perf.NvidiaGl;
import org.polyfrost.polydium.compat.Mods;
//? if >= 26.4
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
//? if >= 26.4
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla attaches the frame's texture to the shared drawFbo on every present (clears and copies reattach that FBO in
 * between), so the driver validates the FBO again before each present blit. Presents from an FBO of its own instead,
 * reattached only when a different texture, GL id or level is presented. Same texture, same blit,
 * same picture. Slipstream on macOS presents from drawFbo itself, so it keeps the vanilla path.
 *
 * The attachment and the blit are two hooks, and either alone would present the wrong framebuffer's contents, so the
 * own FBO is used only once the blit hook has been seen running, and only for a present whose attachment hook ran (see
 * GlPresentCache). A present cancelled at its head (MixinGlMinimizedPresent) runs neither hook and leaves the cache as it
 * was. The FBO comes from DirectStateAccessFboInvoker, a required dependency in PolydiumMixinPlugin; it is deleted when
 * the switch is off at a present, and when the encoder closes with its device (before 26.2 it lives as long as the context).
 */
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlPresentCachedFbo {
    @Unique
    private static final boolean polydium$slipstreamPresents = Platform.get() == Platform.MACOSX && Mods.loaded("slipstream");
    @Unique
    private final GlPresentCache polydium$present = new GlPresentCache();
    //? if >= 26.4 {
    @Shadow
    @Final
    private GlStateManager stateManager;
    //?}

    @Inject(method = "presentTexture", at = @At("HEAD"))
    private void polydium$beginPresent(CallbackInfo ci) {
        this.polydium$present.begin();
    }

    //? if >= 26.4 {
    @WrapOperation(method = "presentTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;bindFrameBufferTextures(IIIIII)V"), require = 0)
    private void polydium$attachOnce(DirectStateAccess dsa, int fbo, int color, int depth, int stencil, int mipLevel, int bindSlot, Operation<Void> original,
    //?} else {
    /*@WrapOperation(method = "presentTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;bindFrameBufferTextures(IIIII)V"), require = 0)
    private void polydium$attachOnce(DirectStateAccess dsa, int fbo, int color, int depth, int mipLevel, int bindSlot, Operation<Void> original,
    *///?}
                                     @Local(argsOnly = true) GpuTextureView view) {
        boolean enabled = PolydiumToggles.glPresentCachedFbo && NvidiaGl.active() && !polydium$slipstreamPresents && dsa instanceof DirectStateAccessFboInvoker;
        int target = this.polydium$present.attach(enabled, fbo, view.texture(), color, mipLevel,
                () -> ((DirectStateAccessFboInvoker) dsa).polydium$createFrameBufferObject(), /*? if >= 26.4 {*/this.stateManager/*?} else {*//*GlStateManager*//*?}*/::_glDeleteFramebuffers);
        if (target != GlPresentCache.ATTACHED)
            original.call(dsa, target, color, depth, /*? if >= 26.4 {*/stencil, /*?}*/mipLevel, bindSlot);
    }

    @ModifyArg(method = "presentTexture", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/DirectStateAccess;blitFrameBuffers(IIIIIIIIIIII)V"), index = 0, require = 0)
    private int polydium$blitFromCached(int source) {
        return this.polydium$present.blitSource(source);
    }

    // From 26.2 the encoder is closed with its device; before, it has no close and lives as long as the GL context.
    @Inject(method = "close", at = @At("HEAD"), require = 0)
    private void polydium$releasePresentFbo(CallbackInfo ci) {
        this.polydium$present.release(/*? if >= 26.4 {*/this.stateManager/*?} else {*//*GlStateManager*//*?}*/::_glDeleteFramebuffers);
    }
}
//?}
