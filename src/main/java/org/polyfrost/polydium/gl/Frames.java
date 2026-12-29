package org.polyfrost.polydium.gl;

import org.lwjgl.vulkan.VkCommandBuffer;

/**
 * Recording into the backend's submissions, which are numbered by {@link #serial}.
 */
final class Frames {
    private static final long HANG_NANOS = 5_000_000_000L;

    private Frames() {
    }

    static VkCommandBuffer cmd() {
        return Host.commandBuffer();
    }

    static long serial() {
        return Host.submitIndex();
    }

    /**
     * Command buffer that runs before {@link #cmd}, for objects this submission hasn't used yet.
     */
    static VkCommandBuffer uploadCmd() {
        return Host.initCommandBuffer();
    }

    static void fullBarrier(VkCommandBuffer cmd) {
        Host.barrier(cmd);
    }

    static boolean finished(long serial) {
        return Host.await(serial, 0);
    }

    static boolean waitFor(long serial, long nanos) {
        return Host.await(serial, nanos);
    }

    static void finish(long serial) {
        if (!Host.await(serial, HANG_NANOS)) throw new IllegalStateException("The GPU did not finish its work within 5 seconds");
    }

    static void submit() {
        Host.submit();
    }

    /**
     * Runs the action once the GPU is done with the submission being recorded.
     */
    static void defer(Runnable action) {
        Host.defer(action);
    }
}
