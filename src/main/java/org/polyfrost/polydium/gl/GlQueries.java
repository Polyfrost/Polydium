package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memCopy;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memPutInt;

import java.nio.LongBuffer;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.opengl.GL44C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkQueryPoolCreateInfo;

/**
 * Occlusion and timer queries.
 */
public final class GlQueries {
    private static final int POOL_SIZE = 256;

    private static final class Pool {
        final int type;
        long[] handles = {};
        final ArrayDeque<Integer> free = new ArrayDeque<>();

        Pool(int type) {
            this.type = type;
        }

        long handle(int slot) {
            return handles[slot / POOL_SIZE];
        }
    }

    private static final class Query {
        int target;
        /**
         * Pool slots: one per submission for occlusion, begin and end for elapsed time, one for a timestamp.
         */
        int[] slots = new int[2];
        int used;
        long serial;
        long result;
        boolean ready = true;
        boolean polled;
    }

    private static final Pool OCCLUSION = new Pool(VK12.VK_QUERY_TYPE_OCCLUSION);
    private static final Pool TIME = new Pool(VK12.VK_QUERY_TYPE_TIMESTAMP);
    private static final HashMap<Integer, Query> QUERIES = new HashMap<>();
    private static int nextName = 1;
    private static @Nullable Query occlusion, elapsed;
    /**
     * Whether the command buffer has an open query for {@link #occlusion}.
     */
    private static boolean recording;

    private GlQueries() {
    }

    private static int slot(Pool pool) {
        if (pool.free.isEmpty()) grow(pool);
        int slot = pool.free.poll();
        VK12.vkResetQueryPool(Vk.device, pool.handle(slot), slot % POOL_SIZE, 1);
        return slot;
    }

    private static void grow(Pool pool) {
        int count = pool.handles.length;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer out = stack.mallocLong(1);
            Vk.check(VK12.vkCreateQueryPool(Vk.device, VkQueryPoolCreateInfo.calloc(stack).sType$Default().queryType(pool.type).queryCount(POOL_SIZE), null, out), "create a query pool");
            pool.handles = Arrays.copyOf(pool.handles, count + 1);
            pool.handles[count] = out.get(0);
        }
        for (int i = 0; i < POOL_SIZE; i++) pool.free.add(count * POOL_SIZE + i);
    }

    private static Pool pool(Query query) {
        return query.target == GL33C.GL_TIME_ELAPSED || query.target == GL33C.GL_TIMESTAMP ? TIME : OCCLUSION;
    }

    private static void addSlot(Query query, int slot) {
        if (query.used == query.slots.length) query.slots = Arrays.copyOf(query.slots, query.used * 2);
        query.slots[query.used++] = slot;
    }

    private static void restart(Query query, int target) {
        releaseSlots(query);
        query.target = target;
        query.ready = false;
        query.polled = false;
        query.result = 0;
    }

    private static void releaseSlots(Query query) {
        if (query.used == 0) return;
        Pool pool = pool(query);
        int[] slots = Arrays.copyOf(query.slots, query.used);
        query.used = 0;
        Frames.defer(() -> {
            for (int slot : slots) pool.free.add(slot);
        });
    }

    public static void nglGenQueries(int count, long names) {
        for (int i = 0; i < count; i++) {
            QUERIES.put(nextName, new Query());
            memPutInt(names + i * 4L, nextName++);
        }
    }

    public static void nglDeleteQueries(int count, long names) {
        for (int i = 0; i < count; i++) {
            Query query = QUERIES.get(memGetInt(names + i * 4L));
            if (query == null) continue;
            if (query == occlusion || query == elapsed) glEndQuery(query.target);
            releaseSlots(query);
            QUERIES.remove(memGetInt(names + i * 4L));
        }
    }

    public static boolean glIsQuery(int name) {
        return QUERIES.containsKey(name);
    }

    public static void glBeginQuery(int target, int name) {
        Query query = QUERIES.computeIfAbsent(name, n -> new Query());
        restart(query, target);
        if (target == GL33C.GL_TIME_ELAPSED) {
            elapsed = query;
            timestamp(query);
        } else {
            Passes.end();
            pause();
            occlusion = query;
        }
    }

    // shortcut: counts only what raw OpenGL draws, hook the backend's passes when a mod queries Minecraft's own draws
    private static void open(Query query) {
        int slot = slot(OCCLUSION);
        addSlot(query, slot);
        boolean precise = query.target == GL15C.GL_SAMPLES_PASSED && Vk.occlusionQueryPrecise;
        VK12.vkCmdBeginQuery(Frames.cmd(), OCCLUSION.handle(slot), slot % POOL_SIZE, precise ? VK12.VK_QUERY_CONTROL_PRECISE_BIT : 0);
        recording = true;
    }

    /**
     * Ends the open occlusion query before the backend records something or submits. It continues in a new slot. Has to be
     * outside a pass, like {@link #unpause}.
     */
    static void pause() {
        if (occlusion == null || !recording) return;
        int slot = occlusion.slots[occlusion.used - 1];
        VK12.vkCmdEndQuery(Frames.cmd(), OCCLUSION.handle(slot), slot % POOL_SIZE);
        occlusion.serial = Frames.serial();
        recording = false;
    }

    static void unpause() {
        if (occlusion != null && !recording) open(occlusion);
    }

    private static void timestamp(Query query) {
        int slot = slot(TIME);
        addSlot(query, slot);
        // a timestamp may be written inside a pass
        VK12.vkCmdWriteTimestamp(Frames.cmd(), VK12.VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT, TIME.handle(slot), slot % POOL_SIZE);
        query.serial = Frames.serial();
    }

    public static void glEndQuery(int target) {
        if (target == GL33C.GL_TIME_ELAPSED) {
            if (elapsed != null) timestamp(elapsed);
            elapsed = null;
        } else if (occlusion != null) {
            Passes.end();
            pause();
            occlusion = null;
        }
    }

    public static void glQueryCounter(int name, int target) {
        Query query = QUERIES.computeIfAbsent(name, n -> new Query());
        restart(query, target);
        timestamp(query);
    }

    private static boolean poll(Query query, boolean wait) {
        if (query.ready) return true;
        if (query == occlusion || query == elapsed) return false;
        if (wait) Frames.finish(query.serial);
        else if (query.serial != 0 && !Frames.finished(query.serial)) {
            // GL promises that polling in a loop ends, so a repeated poll submits the query. One poll per frame costs nothing.
            if (query.polled && query.serial == Frames.serial()) Frames.submit();
            query.polled = true;
            return false;
        }
        long total = 0;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            LongBuffer value = stack.mallocLong(1);
            long previous = 0;
            for (int i = 0; i < query.used; i++) {
                int slot = query.slots[i];
                // MoltenVK can publish a timestamp after the submission it belongs to has completed.
                int flags = VK12.VK_QUERY_RESULT_64_BIT | (wait ? VK12.VK_QUERY_RESULT_WAIT_BIT : 0);
                int status = VK12.vkGetQueryPoolResults(Vk.device, pool(query).handle(slot), slot % POOL_SIZE, 1, value, 8, flags);
                if (status == VK12.VK_NOT_READY) return false;
                Vk.check(status, "read a query");
                total = query.target == GL33C.GL_TIME_ELAPSED ? value.get(0) - previous : query.target == GL33C.GL_TIMESTAMP ? value.get(0) : total + value.get(0);
                previous = value.get(0);
            }
        }
        query.result = pool(query) == TIME ? (long) (total * (double) Vk.timestampPeriod) : query.target == GL15C.GL_SAMPLES_PASSED ? total : total != 0 ? 1 : 0;
        query.ready = true;
        return true;
    }

    /**
     * Value of a query parameter, or -1 when GL_QUERY_RESULT_NO_WAIT has nothing to report.
     */
    private static long value(int name, int parameter) {
        Query query = QUERIES.get(name);
        if (query == null) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return 0;
        }
        return switch (parameter) {
            case GL15C.GL_QUERY_RESULT_AVAILABLE -> poll(query, false) ? 1 : 0;
            case GL15C.GL_QUERY_RESULT -> poll(query, true) ? query.result : 0;
            default -> poll(query, false) ? query.result : -1;
        };
    }

    /**
     * Writes a result to memory, or to the query buffer when one is bound and {@code out} is an offset. Negative ones aren't there yet.
     */
    private static void store(long value, int bytes, long out) {
        if (value < 0) return;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            long source = stack.nlong(value);
            if (GlState.queryBuffer != null) GlBuffers.nglBufferSubData(GL44C.GL_QUERY_BUFFER, out, bytes, source);
            else memCopy(source, out, bytes);
        }
    }

    public static void nglGetQueryObjectiv(int name, int parameter, long out) {
        store(Math.min(value(name, parameter), Integer.MAX_VALUE), 4, out);
    }

    public static void nglGetQueryObjectuiv(int name, int parameter, long out) {
        store(Math.min(value(name, parameter), 0xFFFFFFFFL), 4, out);
    }

    public static void nglGetQueryObjecti64v(int name, int parameter, long out) {
        store(value(name, parameter), 8, out);
    }

    public static void nglGetQueryObjectui64v(int name, int parameter, long out) {
        nglGetQueryObjecti64v(name, parameter, out);
    }

    public static void nglGetQueryiv(int target, int parameter, long out) {
        Query current = target == GL33C.GL_TIME_ELAPSED ? elapsed : occlusion;
        int result = 0;
        if (parameter == GL15C.GL_QUERY_COUNTER_BITS) {
            result = 64;
        } else if (current != null && (target == current.target)) {
            for (var entry : QUERIES.entrySet()) if (entry.getValue() == current) result = entry.getKey();
        }
        memPutInt(out, result);
    }

    // shortcut: conditional rendering always draws, which GL allows for the NO_WAIT modes
    public static void glBeginConditionalRender(int name, int mode) {
    }

    public static void glEndConditionalRender() {
    }
}
