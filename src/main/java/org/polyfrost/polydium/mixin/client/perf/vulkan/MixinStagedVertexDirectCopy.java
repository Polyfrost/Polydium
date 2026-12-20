package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 26.2 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.CompactVectorArray;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.DeviceType;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.backend.opengl.GlBuffer;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
import net.minecraft.client.renderer.StagedVertexBuffer;
import org.lwjgl.system.MemoryUtil;
import org.polyfrost.polydium.client.PolydiumToggles;
import org.polyfrost.polydium.client.perf.GlSubData;
import org.polyfrost.polydium.client.perf.VertexCopy;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.nio.BufferOverflowException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

@Mixin(StagedVertexBuffer.class)
public abstract class MixinStagedVertexDirectCopy implements VertexCopy.Owner {
    // Declared before the instance fields: a static initialiser after them makes Mixin drop their initialisers.
    @Unique
    private static final String POLYDIUM$STAGING_MODE = System.getProperty("polydium.stagedUploads", "auto");

    @Unique
    private final VertexCopy polydium$vertexCopy = new VertexCopy();

    @Unique
    private final List<StagedVertexBuffer.Draw> polydium$copiedDraws = new ArrayList<>();

    @Unique
    private static final int POLYDIUM$SUBDATA_MAX_BYTES = 16 * 1024;

    @Unique
    private GpuBufferSlice.MappedView polydium$vertexView;

    @Unique
    private ByteBuffer polydium$subDataStaging;

    @Unique
    private static final int POLYDIUM$STAGED_MIN_BYTES = 256 * 1024;

    @Unique
    private static final int POLYDIUM$PROBE_MAX_BYTES = 256 * 1024;

    @Unique
    private static final int POLYDIUM$PROBE_MIN_BYTES = 64 * 1024;

    @Unique
    private static Boolean polydium$directSlow;

    @Shadow
    @Final
    private StagedVertexBuffer.GpuBufferPool stagingGpuBufferPool;

    @Shadow
    private static CompactVectorArray decodeSortingPoints(StagedVertexBuffer.Draw draw) {
        throw new AssertionError();
    }

    @WrapMethod(method = "uploadDrawsToBuffers")
    private void polydium$writeDirectly(GpuDevice device, List<StagedVertexBuffer.Draw> draws, GpuBuffer vertexGpuBuffer, GpuBuffer indexGpuBuffer, int vertexBufferSize, int indexBufferSize, Operation<Void> original) {
        if (!polydium$isWritable(vertexGpuBuffer)
            || (indexGpuBuffer != null && !polydium$isWritable(indexGpuBuffer))) {
            original.call(device, draws, vertexGpuBuffer, indexGpuBuffer, vertexBufferSize, indexBufferSize);
            return;
        }
        boolean staged = vertexGpuBuffer instanceof VulkanGpuBuffer.Direct
            && vertexBufferSize + indexBufferSize > POLYDIUM$STAGED_MIN_BYTES
            && device.getDeviceInfo().type() == DeviceType.DISCRETE
            && polydium$directWritesSlow(vertexGpuBuffer, vertexBufferSize);
        if (PolydiumToggles.backgroundVertexCopy && VertexCopy.isLevelPrepare() && vertexGpuBuffer instanceof VulkanGpuBuffer.Direct) {
            this.polydium$queueCopies(device, draws, vertexGpuBuffer, indexGpuBuffer, vertexBufferSize, indexBufferSize, staged);
            return;
        }
        if (staged) {
            original.call(device, draws, vertexGpuBuffer, indexGpuBuffer, vertexBufferSize, indexBufferSize);
            return;
        }
        if (Math.max(vertexBufferSize, indexBufferSize) <= POLYDIUM$SUBDATA_MAX_BYTES
            && GlSubData.applies(vertexGpuBuffer) && (indexGpuBuffer == null || GlSubData.applies(indexGpuBuffer))) {
            this.polydium$uploadWithSubData(draws, vertexGpuBuffer, indexGpuBuffer, vertexBufferSize, indexBufferSize);
            return;
        }
        try (GpuBufferSlice.MappedView view = vertexGpuBuffer.slice(0L, vertexBufferSize).map(false, true)) {
            polydium$writeVertices(draws, view.data());
        }
        try (GpuBufferSlice.MappedView view = indexGpuBuffer == null ? null : indexGpuBuffer.slice(0L, indexBufferSize).map(false, true)) {
            polydium$writeIndices(draws, view == null ? null : view.data());
        }
    }

    @Unique
    private static boolean polydium$directWritesSlow(GpuBuffer vertexGpuBuffer, int vertexBufferSize) {
        if ("on".equals(POLYDIUM$STAGING_MODE))
            return true;

        if ("off".equals(POLYDIUM$STAGING_MODE))
            return false;

        Boolean slow = polydium$directSlow;

        if (slow != null)
            return slow;

        int length = Math.min(vertexBufferSize, POLYDIUM$PROBE_MAX_BYTES);

        if (length < POLYDIUM$PROBE_MIN_BYTES)
            return false;

        long best = Long.MAX_VALUE;

        try (GpuBufferSlice.MappedView view = vertexGpuBuffer.slice(0L, length).map(false, true)) {
            long address = MemoryUtil.memAddress(view.data());

            for (int pass = 0; pass < 3; pass++) {
                long start = System.nanoTime();

                MemoryUtil.memSet(address, 0, length);
                best = Math.min(best, System.nanoTime() - start);
            }
        }

        // Writes under 1 GB/s (1 byte per ns) are slow enough that a system memory copy plus a GPU copy wins.
        polydium$directSlow = slow = best > length;
        LoggerFactory.getLogger("polydium/vulkan").info("Direct vertex writes ran at {} GB/s, staging large uploads: {}", String.format("%.2f", (double) length / best), slow);

        return slow;
    }

    @Unique
    private void polydium$uploadWithSubData(List<StagedVertexBuffer.Draw> draws, GpuBuffer vertexGpuBuffer, GpuBuffer indexGpuBuffer, int vertexBufferSize, int indexBufferSize) {
        ByteBuffer staging = this.polydium$subDataStaging;
        if (staging == null) {
            staging = this.polydium$subDataStaging = MemoryUtil.memAlloc(POLYDIUM$SUBDATA_MAX_BYTES);
        }
        staging.clear().limit(vertexBufferSize);
        polydium$writeVertices(draws, staging);
        GlSubData.write(vertexGpuBuffer, 0L, staging.position(0));
        if (indexGpuBuffer == null) {
            polydium$writeIndices(draws, null);
            return;
        }
        staging.clear().limit(indexBufferSize);
        polydium$writeIndices(draws, staging);
        GlSubData.write(indexGpuBuffer, 0L, staging.position(0));
    }

    @Unique
    private static void polydium$writeVertices(List<StagedVertexBuffer.Draw> draws, ByteBuffer buffer) {
        for (StagedVertexBuffer.Draw draw : draws) {
            if (!draw.isEmpty()) {
                MixinStagedDrawAccessor accessor = (MixinStagedDrawAccessor) draw;
                buffer.position(accessor.polydium$vertexOffset());
                for (ByteBufferBuilder.Result slice : accessor.polydium$vertexBufferSlices()) {
                    buffer.put(slice.byteBuffer());
                }
            }
        }
    }

    @Unique
    private static void polydium$writeIndices(List<StagedVertexBuffer.Draw> draws, ByteBuffer buffer) {
        for (StagedVertexBuffer.Draw draw : draws) {
            if (!draw.isEmpty()) {
                MixinStagedDrawAccessor accessor = (MixinStagedDrawAccessor) draw;
                VertexSorting sorting = accessor.polydium$quadSorting();
                if (buffer != null && sorting != null) {
                    MeshData.SortState sortState = new MeshData.SortState(decodeSortingPoints(draw), accessor.polydium$indexType());
                    buffer.position(accessor.polydium$indexOffset());
                    sortState.writeSortedIndexBuffer(buffer, sorting);
                }
                accessor.polydium$freeVertexData();
            }
        }
    }

    @Unique
    private void polydium$queueCopies(GpuDevice device, List<StagedVertexBuffer.Draw> draws, GpuBuffer vertexGpuBuffer, GpuBuffer indexGpuBuffer, int vertexBufferSize, int indexBufferSize, boolean staged) {
        if (this.polydium$vertexView != null)
            throw new IllegalStateException("The previous vertex upload has not finished");

        GpuBuffer stagingBuffer = staged ? this.stagingGpuBufferPool.acquire(device, vertexBufferSize + indexBufferSize) : null;

        this.polydium$vertexView = (staged ? stagingBuffer : vertexGpuBuffer).slice(0L, vertexBufferSize).map(false, true);

        try {
            VertexCopy.track(this);

            ByteBuffer vertices = this.polydium$vertexView.data();

            this.polydium$vertexCopy.begin();

            for (StagedVertexBuffer.Draw draw : draws) {
                if (draw.isEmpty())
                    continue;

                MixinStagedDrawAccessor accessor = (MixinStagedDrawAccessor) draw;

                this.polydium$copiedDraws.add(draw);
                vertices.position(accessor.polydium$vertexOffset());

                for (ByteBufferBuilder.Result slice : accessor.polydium$vertexBufferSlices())
                    this.polydium$queueCopy(slice, vertices);
            }

            this.polydium$vertexCopy.seal();

            if (indexGpuBuffer == null) {
                if (staged)
                    device.createCommandEncoder().copyToBuffer(stagingBuffer.slice(0L, vertexBufferSize), vertexGpuBuffer.slice(0L, vertexBufferSize));

                return;
            }

            GpuBufferSlice indexTarget = staged ? stagingBuffer.slice(vertexBufferSize, indexBufferSize) : indexGpuBuffer.slice(0L, indexBufferSize);

            try (GpuBufferSlice.MappedView view = indexTarget.map(false, true)) {
                ByteBuffer buffer = view.data();

                for (StagedVertexBuffer.Draw draw : draws) {
                    MixinStagedDrawAccessor accessor = (MixinStagedDrawAccessor) draw;

                    if (draw.isEmpty() || accessor.polydium$quadSorting() == null)
                        continue;

                    MeshData.SortState sortState = new MeshData.SortState(decodeSortingPoints(draw), accessor.polydium$indexType());

                    buffer.position(accessor.polydium$indexOffset());
                    sortState.writeSortedIndexBuffer(buffer, accessor.polydium$quadSorting());
                }
            }

            if (staged) {
                CommandEncoder encoder = device.createCommandEncoder();

                encoder.copyToBuffer(stagingBuffer.slice(0L, vertexBufferSize), vertexGpuBuffer.slice(0L, vertexBufferSize));
                encoder.copyToBuffer(indexTarget, indexGpuBuffer.slice(0L, indexBufferSize));
            }
        } catch (Throwable thrown) {
            try {
                this.polydium$finishVertexCopy();
            } catch (Throwable suppressed) {
                thrown.addSuppressed(suppressed);
            }

            throw thrown;
        }
    }

    @Unique
    private void polydium$queueCopy(ByteBufferBuilder.Result slice, ByteBuffer buffer) {
        int size = slice.size();
        int start = buffer.position();

        if (size > buffer.remaining())
            throw new BufferOverflowException();

        this.polydium$vertexCopy.add(MemoryUtil.memAddress(slice.byteBuffer()), MemoryUtil.memAddress(buffer), size);
        buffer.position(start + size);
    }

    @ModifyVariable(method = "getVertexBuilder", at = @At("HEAD"), argsOnly = true)
    private StagedVertexBuffer.Draw polydium$finishBeforeReuse(StagedVertexBuffer.Draw draw) {
        this.polydium$finishVertexCopy();

        return draw;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void polydium$finishBeforeClose(CallbackInfo ci) {
        this.polydium$finishVertexCopy();
        if (this.polydium$subDataStaging != null) {
            MemoryUtil.memFree(this.polydium$subDataStaging);
            this.polydium$subDataStaging = null;
        }
    }

    @Override
    public void polydium$finishVertexCopy() {
        if (this.polydium$vertexView == null)
            return;

        try {
            this.polydium$vertexCopy.finish();
        } finally {
            GpuBufferSlice.MappedView view = this.polydium$vertexView;

            this.polydium$vertexView = null;
            VertexCopy.untrack(this);

            try {
                view.close();
            } finally {
                for (StagedVertexBuffer.Draw draw : this.polydium$copiedDraws)
                    ((MixinStagedDrawAccessor) draw).polydium$freeVertexData();

                this.polydium$copiedDraws.clear();
            }
        }
    }

    @Unique
    private static boolean polydium$isWritable(GpuBuffer buffer) {
        return (buffer instanceof VulkanGpuBuffer.Direct || buffer instanceof GlBuffer.Direct) && (buffer.usage() & GpuBuffer.USAGE_MAP_WRITE) != 0;
    }
}
//?}
