package org.polyfrost.polydium.mixin.client.compat;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.opengl.GlSurface;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.compat.SodiumWorkarounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Sodium's INTEL_FRAMEBUFFER_BLIT_CRASH_WHEN_UNFOCUSED workaround only writes its live minimized check into
 * {@code WindowRenderState.isMinimized}. Up to 26.1 vanilla skipped the screen blit on that field; from 26.2 nothing
 * reads it, so the blit reaches the minimizing window and old Intel drivers crash in glBlitFramebuffer.
 */
@Mixin(GlSurface.class)
public abstract class MixinGlSurfaceIntelUnfocusedBlit {
    @Inject(method = "blitFromTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$skipBlitWhileMinimized(CallbackInfo ci) {
        if (SodiumWorkarounds.intelBlitCrashWhenUnfocused() && Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.isMinimized)
            ci.cancel();
    }
}
//?}
