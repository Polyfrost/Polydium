package org.polyfrost.polydium.client.perf;

import java.util.Locale;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL40C;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.device.DeviceType;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
//?} else {
/*import java.util.Objects;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GLCapabilities;
//? if >= 1.21.8 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import java.nio.ByteBuffer;
import net.minecraft.client.renderer.MappableRingBuffer;
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin;
import org.polyfrost.polydium.mixin.client.perf.GlBufferAccessor;
//?}
*///?}

public final class SodiumGlIndirect {
    public static final int COMMAND_SIZE = 20;
    private static final long RING_SIZE = 4L << 20;
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");

    private static int supported = -1;
    private static long offset;
    private static long scratch;
    private static long scratchSize;

    private SodiumGlIndirect() {
    }

    public static boolean allowsMultiDrawIndirect(boolean multiDrawIndirect, boolean nonZeroFirstInstance, String vendor) {
        return multiDrawIndirect && nonZeroFirstInstance && !isIntel(vendor);
    }

    // Batched multidraw beat MDI on every Intel GPU tested (iGPUs and Arc A770) on both backends.
    static boolean isIntel(String vendor) {
        return vendor.toLowerCase(Locale.ROOT).contains("intel");
    }

    //? if >= 26.2 {
    private static final long PREPARED_GROUP_SIZE = 512L << 10;
    private static final int REPORT_AFTER = 1000;

    public static boolean batchDrawing;

    public static boolean irisTessellation;

    private static int persistent = -1;
    private static int deviceCopy = -1;
    private static GpuBuffer ring;
    private static final ReferenceArrayList<Batch> pending = new ReferenceArrayList<>();
    private static long generationCounter;
    private static final long[] generation = new long[2];
    private static final long[] preparedStart = {-1, -1};
    private static final long[] preparedEnd = new long[2];
    private static int prepares;
    private static long preparedDraws;
    private static long uploadedDraws;

    public interface Batch {
        long polydium$commands();

        int polydium$commandBytes();

        void polydium$prepared(GpuBufferSlice commands, long generation);
    }

    private static int context() {
        return IrisShaders.shadowPass() ? 1 : 0;
    }

    public static long generation() {
        return generation[context()];
    }

    private static boolean persistent() {
        if (persistent < 0) {
            persistent = RenderSystem.getDevice().getDeviceInfo().features().persistentMapping() ? 1 : 0;
        }

        return persistent == 1;
    }

    private static boolean deviceCopy() {
        if (deviceCopy < 0) {
            var info = RenderSystem.getDevice().getDeviceInfo();
            deviceCopy = copiesToDevice(info.type(), info.name()) ? 1 : 0;
        }

        return deviceCopy == 1;
    }

    static boolean copiesToDevice(DeviceType type, String renderer) {
        return (type == DeviceType.DISCRETE || type == DeviceType.OTHER) && !renderer.startsWith("Mesa Intel");
    }

    public static boolean canPrepare() {
        return supported();
    }

    public static void beginPrepare() {
        int context = context();
        generation[context] = ++generationCounter;
        pending.clear();
        preparedStart[context] = -1;
        if (prepares < REPORT_AFTER && ++prepares == REPORT_AFTER) {
            LOGGER.info("Sodium GL indirect terrain: {} path, {} of {} draws prepared",
                    persistent() ? deviceCopy() ? "device copy" : "mapped" : "buffer sub-data", preparedDraws, preparedDraws + uploadedDraws);
        }
    }

    public static void countDraw(boolean prepared) {
        if (prepares < REPORT_AFTER) {
            if (prepared) {
                preparedDraws++;
            } else {
                uploadedDraws++;
            }
        }
    }

    public static void queue(Batch batch) {
        if (batch.polydium$commands() != 0) {
            pending.add(batch);
        }
    }

    public static void flushPrepared() {
        int count = pending.size();
        if (count == 0) {
            return;
        }

        try {
            if (persistent()) {
                prepareTransient(count, deviceCopy());
            } else {
                uploadToRing(count);
            }
        } finally {
            pending.clear();
        }
    }

    private static void uploadToRing(int count) {
        long total = 0;
        for (int i = 0; i < count; i++) {
            total += pending.get(i).polydium$commandBytes();
        }

        if (total > scratchSize) {
            scratch = MemoryUtil.nmemRealloc(scratch, total);
            scratchSize = total;
        }

        long written = 0;
        for (int i = 0; i < count; i++) {
            Batch batch = pending.get(i);
            int bytes = batch.polydium$commandBytes();
            MemoryUtil.memCopy(batch.polydium$commands(), scratch + written, bytes);
            written += bytes;
        }

        GpuBufferSlice target = ringUpload(scratch, Math.toIntExact(total));
        int context = context();
        preparedStart[context] = target.offset();
        preparedEnd[context] = target.offset() + total;
        written = 0;
        for (int i = 0; i < count; i++) {
            Batch batch = pending.get(i);
            int bytes = batch.polydium$commandBytes();
            batch.polydium$prepared(target.slice(written, bytes), generation[context]);
            written += bytes;
        }
    }

    private static void prepareTransient(int count, boolean copy) {
        var encoder = RenderSystem.getDevice().createCommandEncoder();
        var memory = encoder.transientMemory();
        long prepared = generation[context()];
        int start = 0;
        while (start < count) {
            long total = pending.get(start).polydium$commandBytes();
            int end = start + 1;
            while (end < count && total + pending.get(end).polydium$commandBytes() <= PREPARED_GROUP_SIZE) {
                total += pending.get(end).polydium$commandBytes();
                end++;
            }

            GpuBufferSlice target;
            GpuBufferSlice source;
            try (GpuBufferSlice.MappedView view = copy
                    ? memory.allocateStaging(total, 4, GpuBuffer.USAGE_COPY_SRC)
                    : memory.allocateGpuMapped(total, 4, GpuBuffer.USAGE_INDIRECT_PARAMETERS)) {
                source = view.slice();
                target = copy ? memory.allocateGpu(total, 4, GpuBuffer.USAGE_INDIRECT_PARAMETERS | GpuBuffer.USAGE_COPY_DST) : source;
                long dst = MemoryUtil.memAddress(view.data());
                long written = 0;
                for (int i = start; i < end; i++) {
                    Batch batch = pending.get(i);
                    int bytes = batch.polydium$commandBytes();
                    MemoryUtil.memCopy(batch.polydium$commands(), dst + written, bytes);
                    batch.polydium$prepared(target.slice(written, bytes), prepared);
                    written += bytes;
                }
            }

            if (copy) {
                encoder.copyToBuffer(source, target);
            }
            start = end;
        }
    }

    public static boolean supported() {
        if (supported < 0) {
            supported = vanillaAllowsMultiDrawIndirect() ? 1 : 0;
        }

        return supported == 1;
    }

    public static boolean vanillaAllowsMultiDrawIndirect() {
        var info = RenderSystem.getDevice().getDeviceInfo();
        var features = info.features();
        //? if >= 26.3 {
        return allowsMultiDrawIndirect(features.multiDrawIndirect(), features.nonZeroFirstInstance(), info.vendorName())
                && info.limits().maxDrawIndirectDrawCount() > 0 && !info.hintsAndWorkarounds().multiDrawIndirectHasKnownIssues();
        //?} else {
        /*return allowsMultiDrawIndirect(features.multiDrawIndirect(), features.nonZeroFirstInstance(), info.vendorName());
        *///?}
    }

    public static GpuBufferSlice upload(long commands, int bytes) {
        if (persistent()) {
            return RenderSystem.getDevice().createCommandEncoder().transientMemory()
                    .uploadGpu(MemoryUtil.memByteBuffer(commands, bytes), 4, GpuBuffer.USAGE_INDIRECT_PARAMETERS);
        }

        return ringUpload(commands, bytes);
    }

    private static GpuBufferSlice ringUpload(long commands, int bytes) {
        if (ring == null || ring.size() < bytes) {
            if (ring != null) {
                ring.close();
            }

            ring = RenderSystem.getDevice().createBuffer(() -> "Polydium Sodium indirect commands",
                    GpuBuffer.USAGE_INDIRECT_PARAMETERS | GpuBuffer.USAGE_COPY_DST, Math.max(RING_SIZE, bytes));
            offset = 0;
        }

        if (offset + bytes > ring.size()) {
            offset = 0;
        }

        for (int context = 0; context < 2; context++) {
            if (preparedStart[context] >= 0 && offset < preparedEnd[context] && offset + bytes > preparedStart[context]) {
                generation[context] = ++generationCounter;
                preparedStart[context] = -1;
            }
        }

        //? if >= 26.4 {
        GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, ((GlBuffer) ring).handle());
        //?} else
        //GlStateManager._glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, ((GlBuffer) ring).handle());
        GL15C.nglBufferSubData(GL40C.GL_DRAW_INDIRECT_BUFFER, offset, bytes, commands);
        GpuBufferSlice slice = ring.slice(offset, bytes);
        offset += bytes;
        return slice;
    }
    //?} else {
    /*private static int ring;
    private static long ringSize;

    public static boolean supported() {
        if (supported < 0) {
            GLCapabilities caps = GL.getCapabilities();
            supported = allowsMultiDrawIndirect(caps.OpenGL43 || caps.GL_ARB_multi_draw_indirect, caps.OpenGL42 || caps.GL_ARB_base_instance,
                    Objects.toString(GL11C.glGetString(GL11C.GL_VENDOR), "")) ? 1 : 0;
            LOGGER.info("Sodium GL indirect terrain: {}", supported == 1 ? "enabled" : "unsupported on this driver");
        }

        return supported == 1;
    }

    public static void multiDrawElementsIndirect(int mode, int indexType, int indexStride, long pointers, long counts, long baseVertices, int size) {
        int bytes = size * COMMAND_SIZE;
        //? if >= 1.21.8 {
        int mappedOffset = reserveMapped(bytes);
        if (mappedOffset >= 0) {
            writeCommands(MemoryUtil.memAddress(mappedData, mappedOffset), indexStride, pointers, counts, baseVertices, size);
            GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, mappedHandle);
            GL43C.nglMultiDrawElementsIndirect(mode, indexType, mappedOffset, size, 0);
            GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, 0);
            return;
        }
        //?}
        if (bytes > scratchSize) {
            scratch = MemoryUtil.nmemRealloc(scratch, bytes);
            scratchSize = bytes;
        }
        writeCommands(scratch, indexStride, pointers, counts, baseVertices, size);

        if (ring == 0) {
            ring = GL15C.glGenBuffers();
        }
        GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, ring);
        if (ringSize == 0 || offset + bytes > ringSize) {
            ringSize = Math.max(Math.max(ringSize, RING_SIZE), bytes);
            GL15C.nglBufferData(GL40C.GL_DRAW_INDIRECT_BUFFER, ringSize, 0L, GL15C.GL_STREAM_DRAW);
            offset = 0;
        }

        GL15C.nglBufferSubData(GL40C.GL_DRAW_INDIRECT_BUFFER, offset, bytes, scratch);
        GL43C.nglMultiDrawElementsIndirect(mode, indexType, offset, size, 0);
        GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, 0);
        offset += bytes;
    }

    private static void writeCommands(long target, int indexStride, long pointers, long counts, long baseVertices, int size) {
        int shift = Integer.numberOfTrailingZeros(indexStride);
        for (int i = 0; i < size; i++) {
            long command = target + (long) i * COMMAND_SIZE;
            MemoryUtil.memPutInt(command, MemoryUtil.memGetInt(counts + ((long) i << 2)));
            MemoryUtil.memPutInt(command + 4, 1);
            MemoryUtil.memPutInt(command + 8, (int) (MemoryUtil.memGetAddress(pointers + ((long) i << 3)) >>> shift));
            MemoryUtil.memPutInt(command + 12, MemoryUtil.memGetInt(baseVertices + ((long) i << 2)));
            MemoryUtil.memPutInt(command + 16, 0);
        }
    }

    //? if >= 1.21.8 {
    private static final int MAPPED_MAX_SIZE = 16 << 20;

    private static MappableRingBuffer mappedRing;
    private static ByteBuffer mappedData;
    private static int mappedHandle;
    private static int mappedSize = 1 << 20;
    private static int mappedCursor;
    private static long mappedDemand;
    // Without that mixin the persistent mapping is not coherent and needs a flush per write
    private static boolean unmappable = PolydiumMixinPlugin.isDisabled("org.polyfrost.polydium.mixin.client.perf.opengl.MixinGlBufferMapFlags");

    private static int reserveMapped(int bytes) {
        mappedDemand += bytes;
        if (unmappable || mappedRing == null || mappedCursor + (long) bytes > mappedSize) {
            return -1;
        }
        if (mappedData == null) {
            GlBufferAccessor buffer = (GlBufferAccessor) mappedRing.currentBuffer();
            mappedData = buffer.polydium$persistentBuffer();
            mappedHandle = buffer.polydium$handle();
            if (mappedData == null) {
                unmappable = true;
                return -1;
            }
        }
        int start = mappedCursor;
        mappedCursor += bytes;
        return start;
    }

    // Creating and closing buffers changes GL bindings that Sodium tracks, so both happen outside the terrain draws.
    // GL keeps a deleted buffer alive until the queued draws that read it are done.
    public static void endFrame() {
        if (unmappable) {
            closeMapped();
            return;
        }
        if (mappedCursor > 0) {
            mappedRing.rotate();
            mappedCursor = 0;
            mappedData = null;
        }
        int grown = grownSize(mappedSize, mappedDemand);
        if (grown != mappedSize) {
            closeMapped();
            mappedSize = grown;
        }
        if (mappedRing == null && mappedDemand > 0) {
            mappedRing = new MappableRingBuffer(() -> "Polydium Sodium indirect commands", GpuBuffer.USAGE_MAP_WRITE, mappedSize);
        }
        mappedDemand = 0;
    }

    static int grownSize(int size, long demand) {
        return demand <= size ? size : (int) Math.min(MAPPED_MAX_SIZE, Long.highestOneBit(demand - 1) << 1);
    }

    public static void closeMapped() {
        if (mappedRing != null) {
            mappedRing.close();
            mappedRing = null;
        }
        mappedData = null;
        mappedCursor = 0;
    }
    //?}
    *///?}
}
