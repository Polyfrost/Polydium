package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.objects.ObjectArrayList;

import java.util.function.Consumer;

/**
 * Closed vertex buffers waiting for a request of exactly the same size. Render thread only. A buffer has one owner at
 * a time and rests for a few frames, so the GPU is done with it before new vertices are written.
 */
public final class MalilibBufferPool<T> {
    public static final long MAX_SIZE = 16 * 1024;
    public static final int MAX_POOLED = 256;
    public static final int REST_FRAMES = 3;
    public static final int IDLE_FRAMES = 600;

    private final ObjectArrayList<Entry<T>> released = new ObjectArrayList<>();
    private final Consumer<T> closer;

    private record Entry<T>(T buffer, long size, long frame) {
    }

    public MalilibBufferPool(Consumer<T> closer) {
        this.closer = closer;
    }

    public T take(long size, long frame) {
        for (int i = 0; i < this.released.size(); i++) {
            Entry<T> entry = this.released.get(i);
            if (frame - entry.frame < REST_FRAMES) {
                return null;
            }
            if (entry.size == size) {
                this.released.remove(i);
                return entry.buffer;
            }
        }
        return null;
    }

    /** False when the caller keeps the buffer and must close it. */
    public boolean release(T buffer, long size, long frame) {
        if (size > MAX_SIZE) {
            return false;
        }
        while (!this.released.isEmpty() && (this.released.size() >= MAX_POOLED || frame - this.released.get(0).frame > IDLE_FRAMES)) {
            this.closer.accept(this.released.remove(0).buffer);
        }
        this.released.add(new Entry<>(buffer, size, frame));
        return true;
    }
}
