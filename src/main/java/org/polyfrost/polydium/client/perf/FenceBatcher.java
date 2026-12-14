package org.polyfrost.polydium.client.perf;

//? if >= 1.21.8 && < 26.2 {
/*import com.mojang.renderpearl.api.commands.GpuFence;
import com.mojang.blaze3d.systems.RenderSystem;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.function.Supplier;
import org.lwjgl.opengl.GL11;

public final class FenceBatcher {
    static Supplier<GpuFence> factory = () -> RenderSystem.getDevice().createCommandEncoder().createFence();
    static Runnable glFlush = GL11::glFlush;

    private static final ReferenceOpenHashSet<Object> owners = new ReferenceOpenHashSet<>();
    private static Batch pending;
    private static int epoch;
    private static boolean afterSwap;

    public static GpuFence defer(Object owner) {
        if (!afterSwap) {
            return factory.get();
        }
        if (!owners.add(owner)) {
            fencePending();
            owners.add(owner);
        }
        if (pending == null) {
            pending = new Batch();
        }
        pending.refs++;
        return new Handle(pending);
    }

    public static void swapped() {
        epoch++;
        afterSwap = true;
    }

    public static void flush() {
        afterSwap = false;
        fencePending();
    }

    private static void fencePending() {
        owners.clear();
        Batch batch = pending;
        if (batch == null) {
            return;
        }
        pending = null;
        if (batch.refs > 0) {
            batch.fence = factory.get();
            batch.epoch = epoch;
        }
    }

    private static final class Batch {
        GpuFence fence;
        int refs;
        int epoch;
        boolean signaled;
    }

    private static final class Handle implements GpuFence {
        private Batch batch;

        Handle(Batch batch) {
            this.batch = batch;
        }

        @Override
        public boolean awaitCompletion(long timeout) {
            Batch b = batch;
            if (b.signaled) {
                return true;
            }
            if (b.fence == null) {
                fencePending();
            }
            if (b.epoch == epoch) {
                // the fence is still queued, and drivers like Intel's and Apple's never signal it before a flush
                glFlush.run();
                epoch++;
            }
            return b.signaled = b.fence.awaitCompletion(timeout);
        }

        @Override
        public void close() {
            Batch b = batch;
            if (b == null) {
                return;
            }
            batch = null;
            if (--b.refs == 0 && b.fence != null) {
                b.fence.close();
            }
        }
    }
}
*///?}
