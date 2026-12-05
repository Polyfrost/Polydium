package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.device.DeviceType;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.opengl.GlStateManager;
import it.unimi.dsi.fastutil.objects.ReferenceArrayList;
import java.util.Locale;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL40C;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SodiumGlIndirect {
    public static final int COMMAND_SIZE = 20;
    private static final long RING_SIZE = 4L << 20;
    private static final long PREPARED_GROUP_SIZE = 512L << 10;
    private static final int REPORT_AFTER = 1000;
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");

    public static boolean batchDrawing;

    public static boolean irisTessellation;

    private static int supported = -1;
    private static int persistent = -1;
    private static int deviceCopy = -1;
    private static GpuBuffer ring;
    private static long offset;
    private static final ReferenceArrayList<Batch> pending = new ReferenceArrayList<>();
    private static long generationCounter;
    private static final long[] generation = new long[2];
    private static long scratch;
    private static long scratchSize;
    private static final long[] preparedStart = {-1, -1};
    private static final long[] preparedEnd = new long[2];
    private static int prepares;
    private static long preparedDraws;
    private static long uploadedDraws;

    private SodiumGlIndirect() {
    }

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
        if (!features.multiDrawIndirect() || !features.nonZeroFirstInstance() || isIntelIntegrated(info.vendorName(), info.type())) {
            return false;
        }

        //? if >= 26.3 {
        return info.limits().maxDrawIndirectDrawCount() > 0 && !info.hintsAndWorkarounds().multiDrawIndirectHasKnownIssues();
        //?} else {
        /*return !hasIntelGlMultiDrawIndirectIssues(info.backendName(), info.vendorName(), info.name());
        *///?}
    }

    // Batched multidraw beat MDI on Intel iGPUs on both backends in tester A/Bs.
    static boolean isIntelIntegrated(String vendor, DeviceType type) {
        return type == DeviceType.INTEGRATED && vendor.toLowerCase(Locale.ROOT).contains("intel");
    }

    static boolean hasIntelGlMultiDrawIndirectIssues(String backend, String vendor, String renderer) {
        return "OpenGL".equals(backend)
                && vendor.toLowerCase(Locale.ROOT).contains("intel")
                && !renderer.toLowerCase(Locale.ROOT).contains("arc");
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

        GlStateManager._glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, ((GlBuffer) ring).handle());
        GL15C.nglBufferSubData(GL40C.GL_DRAW_INDIRECT_BUFFER, offset, bytes, commands);
        GpuBufferSlice slice = ring.slice(offset, bytes);
        offset += bytes;
        return slice;
    }
}
//?}
