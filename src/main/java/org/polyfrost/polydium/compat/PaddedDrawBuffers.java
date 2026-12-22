package org.polyfrost.polydium.compat;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.lwjgl.opengl.GL20C;
import org.lwjgl.system.MemoryUtil;

/**
 * Hands draw buffer lists to the driver from a zero-padded native block instead of a Java array.
 * <p>
 * AMD's Windows OpenGL driver (26.11.2) reads past the end of the list given to glNamedFramebufferDrawBuffers:
 * 40 bytes for a 5-entry (20-byte) list. For a Java array, LWJGL passes a malloc'd copy of exactly the list's size,
 * so the over-read faults whenever that copy is the last block before an unmapped page. Iris 1.12 sets draw buffers
 * on every pipeline bind, which makes that a crash within an hour of play. With the padding, the over-read stays
 * inside this block and reads GL_NONE.
 */
public final class PaddedDrawBuffers {
    private static final int CAPACITY = 64;
    private static final int MAX_ENTRIES = 16;
    private static long address;

    private PaddedDrawBuffers() {
    }

    /**
     * Copies {@code buffers} into the padded block. Render thread only.
     *
     * @return the block's address, or 0 if the list is too long to pad, in which case pass the array as is
     */
    public static long fill(int[] buffers) {
        if (buffers.length > MAX_ENTRIES)
            return 0L;

        if (address == 0L)
            address = MemoryUtil.nmemCallocChecked(CAPACITY, Integer.BYTES);

        for (int i = 0; i < buffers.length; i++)
            MemoryUtil.memPutInt(address + (long) i * Integer.BYTES, buffers[i]);
        MemoryUtil.memSet(address + (long) buffers.length * Integer.BYTES, 0, (long) (CAPACITY - buffers.length) * Integer.BYTES);
        return address;
    }

    /**
     * Runs {@code glDrawBuffers} with the padded list. Render thread only.
     */
    public static void drawBuffers(int[] buffers, Operation<Void> original) {
        long padded = fill(buffers);
        if (padded == 0L)
            original.call((Object) buffers);
        else
            GL20C.nglDrawBuffers(buffers.length, padded);
    }
}
