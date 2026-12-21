package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL33C;
//? if >= 26.3 {
import org.lwjgl.sdl.SDLVideo;
//?} else {
/*import org.lwjgl.glfw.GLFW;
*///?}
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

    @Unique
    private static final long polydium$SLOW_WAIT_LOG = 5_000_000_000L;

    @Unique
    private Operation<Void> polydium$rotate;

    @Unique
    private Object polydium$rotateTarget;

    @Shadow
    @Final
    private long[] fences;

    @Unique
    private int polydium$restoreSwaps;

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

        while (!this.polydium$finishStalledSubmit())
            this.awaitSubmit(this.polydium$stalledIndex, polydium$WAIT_SLICE);
    }

    @WrapOperation(method = "submit", at = @At(value = "INVOKE", target = "Lcom/mojang/renderpearl/backend/opengl/GlCommandEncoder;awaitSubmit(JJ)Z"))
    private boolean polydium$stopWaitingWhenMinimized(@Coerce Object encoder, long index, long timeout, Operation<Boolean> original) {
        //? if >= 26.3 {
        if (!GlMinimized.WINDOWS || timeout != -1L)
        //?} else {
        /*if (!GlMinimized.WINDOWS || timeout != Long.MAX_VALUE)
        *///?}
            return original.call(encoder, index, timeout);

        long start = System.nanoTime();
        long nextLog = start + polydium$SLOW_WAIT_LOG;

        while (!original.call(encoder, index, polydium$WAIT_SLICE)) {
            if (!GlMinimized.isMinimized()) {
                long now = System.nanoTime();
                if (now >= nextLog) {
                    nextLog = now + polydium$SLOW_WAIT_LOG;
                    polydium$LOGGER.warn("GPU has not finished frame {} for {} ms, window is not minimized", index, (now - start) / 1_000_000L);
                }
                continue;
            }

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
    private void polydium$keepMemoryWhileStalled(@Coerce Object memory, Operation<Void> original) {
        this.polydium$rotate = original;
        this.polydium$rotateTarget = memory;
        if (this.polydium$stalledIndex < 0L)
            original.call(memory);
    }

    @Override
    public boolean polydium$finishStalledSubmit() {
        if (this.awaitSubmit(this.polydium$stalledIndex, 0L)) {
            this.polydium$completeStalledSubmit(this.polydium$restored
                ? "GPU finished frame {} after {} ms and " + this.polydium$restoreSwaps + " swaps since restore, rendering resumes"
                : "GPU finished frame {} after {} ms, rendering resumes");
            return true;
        }

        if (GlMinimized.isMinimized()) {
            this.polydium$restored = false;
            return false;
        }

        long now = System.nanoTime();
        if (!this.polydium$restored) {
            this.polydium$restored = true;
            this.polydium$restoredAt = now;
            this.polydium$restoreSwaps = 0;
            polydium$LOGGER.warn("Window restored, GPU still has not finished frame {}, swapping buffers to wake the driver", this.polydium$stalledIndex);
        }

        if (now - this.polydium$restoredAt < polydium$RESTORE_GRACE) {
            this.polydium$restoreSwaps++;
            //? if >= 26.3 {
            SDLVideo.SDL_GL_SwapWindow(Minecraft.getInstance().getWindow().handle());
            //?} else {
            /*GLFW.glfwSwapBuffers(Minecraft.getInstance().getWindow().handle());
            *///?}
            return false;
        }

        int slot = (int) (this.polydium$stalledIndex % 2L);
        if (this.fences[slot] != 0L) {
            GL33C.glDeleteSync(this.fences[slot]);
            this.fences[slot] = 0L;
        }

        this.polydium$completeStalledSubmit("GPU still has not finished frame {} after {} ms and " + this.polydium$restoreSwaps + " swaps since restore, dropping its fence and resuming");
        return true;
    }

    @Unique
    private void polydium$completeStalledSubmit(String message) {
        polydium$LOGGER.warn(message, this.polydium$stalledIndex, (System.nanoTime() - this.polydium$stalledAt) / 1_000_000L);
        this.polydium$stalledIndex = -1L;
        GlStalledSubmit.clear();
        this.polydium$rotate.call(this.polydium$rotateTarget);
    }
}
//?}
