package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memPutInt;

import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL32C;

/**
 * Fences, flushes and debug entry points.
 */
public final class GlSync {
    private GlSync() {
    }

    /**
     * Commands go out at the end of the frame; submitting earlier would only cost time.
     */
    public static void glFlush() {
    }

    public static void glFinish() {
        Frames.finish(Frames.serial());
    }

    private static int polls;
    /**
     * Serial of the submission that each fence was created in.
     */
    private static final Long2LongOpenHashMap FENCES = new Long2LongOpenHashMap();
    private static long nextFence = 1;

    public static long glFenceSync(int condition, int flags) {
        FENCES.put(nextFence, Frames.serial());
        return nextFence++;
    }

    public static boolean nglIsSync(long sync) {
        return FENCES.containsKey(sync);
    }

    public static void nglDeleteSync(long sync) {
        FENCES.remove(sync);
    }

    /**
     * Polling must not cost a submission, as the fence goes out with the frame. A loop that spins on it still has to end.
     */
    private static void polled(long serial) {
        if (serial != Frames.serial()) {
            polls = 0;
        } else if (++polls > 256) {
            polls = 0;
            Frames.submit();
        }
    }

    public static int nglClientWaitSync(long sync, int flags, long timeout) {
        if (!FENCES.containsKey(sync)) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return GL32C.GL_WAIT_FAILED;
        }
        long serial = FENCES.get(sync);
        if (serial < Frames.serial() && Frames.finished(serial)) return GL32C.GL_ALREADY_SIGNALED;
        if (timeout == 0) {
            polled(serial);
            return GL32C.GL_TIMEOUT_EXPIRED;
        }
        return Frames.waitFor(serial, timeout) ? GL32C.GL_CONDITION_SATISFIED : GL32C.GL_TIMEOUT_EXPIRED;
    }

    public static void nglWaitSync(long sync, int flags, long timeout) {
    }

    public static void nglGetSynciv(long sync, int name, int size, long length, long values) {
        if (!FENCES.containsKey(sync)) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        long serial = FENCES.get(sync);
        if (name == GL32C.GL_SYNC_STATUS) polled(serial);
        int value = switch (name) {
            case GL32C.GL_OBJECT_TYPE -> GL32C.GL_SYNC_FENCE;
            case GL32C.GL_SYNC_STATUS -> serial < Frames.serial() && Frames.finished(serial) ? GL32C.GL_SIGNALED : GL32C.GL_UNSIGNALED;
            case GL32C.GL_SYNC_CONDITION -> GL32C.GL_SYNC_GPU_COMMANDS_COMPLETE;
            default -> 0;
        };
        if (size > 0) memPutInt(values, value);
        if (length != 0) memPutInt(length, 1);
    }

    public static void glMemoryBarrier(int barriers) {
        Passes.barrier();
    }

    public static void glMemoryBarrierByRegion(int barriers) {
        Passes.barrier();
    }

    public static void nglDebugMessageControl(int source, int type, int severity, int count, long ids, boolean enabled) {
    }

    public static void nglDebugMessageControlARB(int source, int type, int severity, int count, long ids, boolean enabled) {
    }

    public static void nglDebugMessageCallback(long callback, long user) {
    }

    public static void nglDebugMessageInsert(int source, int type, int id, int severity, int length, long message) {
    }

    public static int nglGetDebugMessageLog(int count, int size, long sources, long types, long ids, long severities, long lengths, long messages) {
        return 0;
    }

    public static void nglPushDebugGroup(int source, int id, int length, long message) {
    }

    public static void glPopDebugGroup() {
    }

    public static void nglObjectLabel(int identifier, int name, int length, long label) {
    }

    public static void nglGetObjectLabel(int identifier, int name, int size, long length, long label) {
        if (length != 0) memPutInt(length, 0);
    }

    public static void nglObjectPtrLabel(long pointer, int length, long label) {
    }

    public static void nglLabelObjectEXT(int type, int name, int length, long label) {
    }

    public static void nglPushGroupMarkerEXT(int length, long marker) {
    }

    public static void glPopGroupMarkerEXT() {
    }

    public static void nglInsertEventMarkerEXT(int length, long marker) {
    }

    public static int glGetGraphicsResetStatus() {
        return GL11C.GL_NO_ERROR;
    }

    public static int glGetError() {
        int error = GlState.error;
        GlState.error = GL11C.GL_NO_ERROR;
        return error;
    }
}
