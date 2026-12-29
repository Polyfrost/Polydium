package org.polyfrost.polydium.gl;

import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryUtil;

/**
 * Native copies of Java arrays for the array overloads of OpenGL functions. Small ones reuse one scratch block.
 */
public final class NativeArrays {
    private static final int SCRATCH_SIZE = 65536;
    private static final long SCRATCH = MemoryUtil.nmemAllocChecked(SCRATCH_SIZE);
    private static int used;

    private NativeArrays() {
    }

    private static long allocate(long bytes) {
        int start = used + 15 & -16;
        if (start + bytes > SCRATCH_SIZE) return MemoryUtil.nmemAllocChecked(bytes);
        used = start + (int) bytes;
        return SCRATCH + start;
    }

    private static void release(long address) {
        if (address >= SCRATCH && address < SCRATCH + SCRATCH_SIZE) used = 0;
        else MemoryUtil.nmemFree(address);
    }

    public static long in(float @Nullable [] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 2);
        MemoryUtil.memFloatBuffer(address, array.length).put(array);
        return address;
    }

    public static void out(long address, float @Nullable [] array) {
        if (array == null) return;
        MemoryUtil.memFloatBuffer(address, array.length).get(array);
        release(address);
    }

    public static void free(long address, float @Nullable [] array) {
        if (array != null) release(address);
    }

    public static long in(int @Nullable [] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 2);
        MemoryUtil.memIntBuffer(address, array.length).put(array);
        return address;
    }

    public static void out(long address, int @Nullable [] array) {
        if (array == null) return;
        MemoryUtil.memIntBuffer(address, array.length).get(array);
        release(address);
    }

    public static void free(long address, int @Nullable [] array) {
        if (array != null) release(address);
    }

    public static long in(short @Nullable [] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 1);
        MemoryUtil.memShortBuffer(address, array.length).put(array);
        return address;
    }

    public static void out(long address, short @Nullable [] array) {
        if (array == null) return;
        MemoryUtil.memShortBuffer(address, array.length).get(array);
        release(address);
    }

    public static void free(long address, short @Nullable [] array) {
        if (array != null) release(address);
    }

    public static long in(double @Nullable [] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 3);
        MemoryUtil.memDoubleBuffer(address, array.length).put(array);
        return address;
    }

    public static void out(long address, double @Nullable [] array) {
        if (array == null) return;
        MemoryUtil.memDoubleBuffer(address, array.length).get(array);
        release(address);
    }

    public static void free(long address, double @Nullable [] array) {
        if (array != null) release(address);
    }

    public static long in(long @Nullable [] array) {
        if (array == null) return 0;
        long address = allocate((long) array.length << 3);
        MemoryUtil.memLongBuffer(address, array.length).put(array);
        return address;
    }

    public static void out(long address, long @Nullable [] array) {
        if (array == null) return;
        MemoryUtil.memLongBuffer(address, array.length).get(array);
        release(address);
    }

    public static void free(long address, long @Nullable [] array) {
        if (array != null) release(address);
    }
}
