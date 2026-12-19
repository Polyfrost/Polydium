package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.3 && < 26.4 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.GlTransientMemory;
import org.polyfrost.polydium.client.perf.GlMinimized;
import org.polyfrost.polydium.client.perf.GlStalledSubmit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlStalledSubmit implements GlStalledSubmit.Encoder {
    @Unique
    private static final Logger polydium$LOGGER = LoggerFactory.getLogger("polydium/perf");

    @Unique
    private static final long polydium$WAIT_SLICE = 100_000_000L;

    @Unique
    private static final long polydium$RESTORE_GRACE = 2_000_000_000L;

    @Shadow
    @Final
    private GlTransientMemory transientMemory;

    @Unique
    private long polydium$stalledIndex = -1L;

    @Unique
    private long polydium$stalledAt;

    @Unique
    private boolean polydium$restored;

    @Unique
    private long polydium$restoredAt;

    @Shadow
    public abstract boolean awaitSubmit(long index, long timeoutNS);

    @Inject(method = "submit", at = @At("HEAD"))
    private void polydium$finishBeforeNextSubmit(CallbackInfo ci) {
        if (this.polydium$stalledIndex < 0L)
            return;

        while (!this.awaitSubmit(this.polydium$stalledIndex, polydium$WAIT_SLICE)) {
        }

        this.polydium$completeStalledSubmit();
    }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlCommandEncoder;awaitSubmit(JJ)Z"))
    private boolean polydium$stopWaitingWhenMinimized(@Coerce Object encoder, long index, long timeout, Operation<Boolean> original) {
        if (!GlMinimized.WINDOWS || timeout != -1L)
            return original.call(encoder, index, timeout);

        long start = System.nanoTime();

        while (!original.call(encoder, index, polydium$WAIT_SLICE)) {
            if (!GlMinimized.isMinimized())
                continue;

            this.polydium$stalledIndex = index;
            this.polydium$stalledAt = start;
            this.polydium$restored = false;
            GlStalledSubmit.stall(this);
            polydium$LOGGER.warn("GPU did not finish frame {} within {} ms while the window is minimized, rendering is paused until it does", index, (System.nanoTime() - start) / 1_000_000L);
            break;
        }

        return true;
    }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlTransientMemory;rotate()V"))
    private void polydium$keepMemoryWhileStalled(GlTransientMemory memory, Operation<Void> original) {
        if (this.polydium$stalledIndex < 0L)
            original.call(memory);
    }

    @Override
    public boolean polydium$finishStalledSubmit() {
        if (!this.awaitSubmit(this.polydium$stalledIndex, 0L)) {
            if (GlMinimized.isMinimized()) {
                this.polydium$restored = false;
                return false;
            }

            long now = System.nanoTime();
            if (!this.polydium$restored) {
                this.polydium$restored = true;
                this.polydium$restoredAt = now;
                polydium$LOGGER.warn("Window restored, GPU still has not finished frame {}", this.polydium$stalledIndex);
            }

            if (now - this.polydium$restoredAt < polydium$RESTORE_GRACE)
                return false;

            while (!this.awaitSubmit(this.polydium$stalledIndex, polydium$WAIT_SLICE)) {
                if (GlMinimized.isMinimized()) {
                    this.polydium$restored = false;
                    return false;
                }
            }
        }

        this.polydium$completeStalledSubmit();
        return true;
    }

    @Unique
    private void polydium$completeStalledSubmit() {
        polydium$LOGGER.info("GPU finished frame {} after {} ms, rendering resumes", this.polydium$stalledIndex, (System.nanoTime() - this.polydium$stalledAt) / 1_000_000L);
        this.polydium$stalledIndex = -1L;
        GlStalledSubmit.clear();
        this.transientMemory.rotate();
    }
}
*///?}
