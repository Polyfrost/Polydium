package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.renderpearl.api.commands.GpuFence;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import java.util.function.Supplier;

// Buffers written once and read by one game frame. A buffer comes back once the fence after its frame has signaled, and is
// closed when nothing has needed it for a while.
public final class FrameBufferPool<B extends AutoCloseable> {
    static final int MAX_IDLE_FRAMES = 120;

    private final IntFunction<B> factory;
    private final Supplier<GpuFence> fences;
    private final List<Entry<B>> free = new ArrayList<>();
    private final ArrayDeque<Pending<B>> pending = new ArrayDeque<>();
    private List<Entry<B>> used = new ArrayList<>();

    private static final class Entry<B> {
        private final B buffer;
        private final int size;
        private int idle;

        private Entry(B buffer, int size) {
            this.buffer = buffer;
            this.size = size;
        }
    }

    private record Pending<B>(List<Entry<B>> buffers, GpuFence fence) {
    }

    public FrameBufferPool(IntFunction<B> factory, Supplier<GpuFence> fences) {
        this.factory = factory;
        this.fences = fences;
    }

    public B acquire(int size) {
        for (int i = this.free.size() - 1; i >= 0; i--) {
            if (this.free.get(i).size == size) {
                Entry<B> entry = this.free.remove(i);
                entry.idle = 0;
                this.used.add(entry);
                return entry.buffer;
            }
        }
        Entry<B> entry = new Entry<>(this.factory.apply(size), size);
        this.used.add(entry);
        return entry.buffer;
    }

    public void endFrame() {
        if (!this.used.isEmpty()) {
            this.pending.add(new Pending<>(this.used, this.fences.get()));
            this.used = new ArrayList<>(2);
        }
        for (int i = this.free.size() - 1; i >= 0; i--) {
            if (++this.free.get(i).idle > MAX_IDLE_FRAMES) {
                close(this.free.remove(i).buffer);
            }
        }
        while (!this.pending.isEmpty() && this.pending.peek().fence.awaitCompletion(0L)) {
            Pending<B> done = this.pending.remove();
            done.fence.close();
            this.free.addAll(done.buffers);
        }
    }

    // The game is closing: whatever the GPU still reads, the device destroys only once it is done
    public void close() {
        while (!this.pending.isEmpty()) {
            Pending<B> last = this.pending.remove();
            last.fence.close();
            this.free.addAll(last.buffers);
        }
        this.free.addAll(this.used);
        this.used.clear();
        while (!this.free.isEmpty()) {
            close(this.free.remove(this.free.size() - 1).buffer);
        }
    }

    private static void close(AutoCloseable buffer) {
        try {
            buffer.close();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to close a frame buffer", e);
        }
    }
}
//?}
