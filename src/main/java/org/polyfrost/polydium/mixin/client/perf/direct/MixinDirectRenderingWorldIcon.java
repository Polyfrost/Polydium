package org.polyfrost.polydium.mixin.client.perf.direct;

import java.nio.file.Path;
import net.minecraft.client.renderer.GameRenderer;
import org.polyfrost.polydium.client.perf.DirectRendering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// The world icon is read from the main target halfway through the frame, before the HUD is drawn, so it is retaken in a frame drawn offscreen.
@Mixin(GameRenderer.class)
public abstract class MixinDirectRenderingWorldIcon {
    @Shadow
    private long lastScreenshotAttempt;

    @Inject(method = "takeAutoScreenshot", at = @At("HEAD"), cancellable = true)
    private void polydium$retakeOffscreen(Path file, CallbackInfo ci) {
        if (DirectRendering.active()) {
            DirectRendering.requestOffscreen();
            this.lastScreenshotAttempt = 0L;
            ci.cancel();
        }
    }
}
