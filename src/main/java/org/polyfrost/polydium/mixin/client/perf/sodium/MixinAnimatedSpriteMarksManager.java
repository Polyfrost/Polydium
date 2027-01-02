package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.polyfrost.polydium.client.perf.IrisShaders;
import org.polyfrost.polydium.client.perf.SpriteMarks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class MixinAnimatedSpriteMarksManager {
    @Unique
    private final Runnable polydium$marker = this::polydium$markVisibleSprites;
    @Unique
    private boolean polydium$marking;
    @Unique
    private long polydium$shadowTick = -1L;

    @Shadow
    public abstract void tickVisibleRenders();

    @Inject(method = "tickVisibleRenders", at = @At("HEAD"), cancellable = true)
    private void polydium$deferMarks(CallbackInfo ci) {
        if (this.polydium$marking)
            return;

        if (IrisShaders.shadowPass()) {
            if (this.polydium$shadowTick == SpriteMarks.getTick())
                ci.cancel();

            this.polydium$shadowTick = SpriteMarks.getTick();
            return;
        }

        SpriteMarks.defer(this.polydium$marker);
        ci.cancel();
    }

    @Inject(method = "destroy", at = @At("HEAD"))
    private void polydium$dropMarks(CallbackInfo ci) {
        SpriteMarks.cancel(this.polydium$marker);
    }

    @Unique
    private void polydium$markVisibleSprites() {
        this.polydium$marking = true;

        try {
            this.tickVisibleRenders();
        } finally {
            this.polydium$marking = false;
        }
    }
}
