package org.polyfrost.polydium.gl;

import java.util.ArrayDeque;

/**
 * Streaming memory for data used by the submission being recorded: vertices, indices, uniforms, texture staging.
 * Persistently mapped, usable as every kind of buffer.
 */
final class Ring {
    private static final long BLOCK = 4L << 20;
    /**
     * Free blocks beyond this are returned to the driver.
     */
    private static final int KEEP = 8;

    private record Block(long buffer, long allocation, long address) {
    }

    private static final ArrayDeque<Block> FREE = new ArrayDeque<>();

    /**
     * Where the last {@link #alloc} landed.
     */
    static long buffer, offset;

    private static Block current;
    private static long serial, position;

    private Ring() {
    }

    /**
     * Returns the host address and sets {@link #buffer} and {@link #offset}. Valid until this submission completes.
     */
    static long alloc(long size, int alignment) {
        if (serial != Frames.serial()) nextBlock();
        long start = position + alignment - 1 & -alignment;
        if (start + size > BLOCK) {
            if (size > BLOCK / 2) {
                Memory.createBuffer(size, true, false);
                buffer = Memory.handle;
                offset = 0;
                Memory.destroyBuffer(Memory.handle, Memory.allocation);
                return Memory.mapped;
            }
            nextBlock();
            start = 0;
        }
        position = start + size;
        buffer = current.buffer;
        offset = start;
        return current.address + start;
    }

    private static void nextBlock() {
        Block next = FREE.poll();
        if (next == null) {
            Memory.createBuffer(BLOCK, true, false);
            next = new Block(Memory.handle, Memory.allocation, Memory.mapped);
        }
        Block block = next;
        current = block;
        position = 0;
        serial = Frames.serial();
        Frames.defer(() -> {
            if (FREE.size() >= KEEP) Memory.destroyBuffer(block.buffer, block.allocation);
            else FREE.push(block);
        });
    }
}
