package org.polyfrost.polydium.client.perf;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import org.lwjgl.system.MemoryUtil;

/** The vertex ranges of a mesh buffer that hold plants, in the order they were written. */
public final class PlantQuads {
    private final IntArrayList ranges = new IntArrayList();

    public void clear() {
        this.ranges.clear();
    }

    public boolean isEmpty() {
        return this.ranges.isEmpty();
    }

    public void add(int start, int end) {
        if (start >= end)
            return;

        int last = this.ranges.size() - 1;

        if (last >= 0 && start <= this.ranges.getInt(last)) {
            this.ranges.set(last, Math.max(this.ranges.getInt(last), end));
            return;
        }

        this.ranges.add(start);
        this.ranges.add(end);
    }

    public int vertices() {
        int vertices = 0;

        for (int range = 0; range < this.ranges.size(); range += 2)
            vertices += this.ranges.getInt(range + 1) - this.ranges.getInt(range);

        return vertices;
    }

    /** Moves the plants before the rest. Both keep their order, since overlays on the same plane depend on it. */
    public void moveToFront(long address, int vertices, int stride) {
        if (this.ranges.isEmpty() || this.ranges.size() == 2 && this.ranges.getInt(0) == 0)
            return;

        long size = (long) vertices * stride;
        long copy = MemoryUtil.nmemAllocChecked(size);

        MemoryUtil.memCopy(address, copy, size);

        long front = address;
        long back = address + (long) this.vertices() * stride;
        long read = copy;

        for (int range = 0; range < this.ranges.size(); range += 2) {
            long start = copy + (long) this.ranges.getInt(range) * stride;
            long end = copy + (long) this.ranges.getInt(range + 1) * stride;

            MemoryUtil.memCopy(read, back, start - read);
            back += start - read;
            MemoryUtil.memCopy(start, front, end - start);
            front += end - start;
            read = end;
        }

        MemoryUtil.memCopy(read, back, copy + size - read);
        MemoryUtil.nmemFree(copy);
    }
}
