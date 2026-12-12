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
    private static final ReferenceOpenHashSet<Object> rotated = new ReferenceOpenHashSet<>();
    private static ReferenceOpenHashSet<Object> repeated = new ReferenceOpenHashSet<>();
    private static ReferenceOpenHashSet<Object> repeating = new ReferenceOpenHashSet<>();
    private static Batch pending;
    private static int epoch;

    public static GpuFence defer(Object owner) {
        if (!rotated.add(owner)) {
            repeated.add(owner);
        }
        if (repeating.contains(owner)) {
            return own();
        }
        if (!owners.add(owner)) {
            flush();
            repeating.add(owner);
            return own();
        }
        if (pending == null) {
            pending = new Batch();
        }
        pending.refs++;
        return new Handle(pending);
    }

    private static GpuFence own() {
        Batch batch = new Batch();
        batch.refs = 1;
        batch.fence = factory.get();
        batch.epoch = epoch;
        return new Handle(batch);
    }

    public static void swapped() {
        epoch++;
    }

    public static void endFrame() {
        flush();
        ReferenceOpenHashSet<Object> last = repeating;
        repeating = repeated;
        repeated = last;
        repeated.clear();
        rotated.clear();
    }

    public static void flush() {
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
                flush();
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
