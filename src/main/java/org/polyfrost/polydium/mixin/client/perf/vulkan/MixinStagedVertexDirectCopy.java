package org.polyfrost.polydium.mixin.client.perf.vulkan;

import org.jspecify.annotations.Nullable;
//? if >= 26.2 {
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
import org.polyfrost.polydium.client.perf.VertexCopies;
import org.polyfrost.polydium.client.perf.VertexCopyOwner;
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
public abstract class MixinStagedVertexDirectCopy implements VertexCopyOwner {
    @Unique
    private final VertexCopy polydium$vertexCopy = new VertexCopy();

    @Unique
    private final List<StagedVertexBuffer.Draw> polydium$copiedDraws = new ArrayList<>();

    @Unique
    private static final int POLYDIUM$SUBDATA_MAX_BYTES = 16 * 1024;

    @Unique
    private static final int POLYDIUM$STAGED_MIN_BYTES = 256 * 1024;

    @Unique
    private GpuBufferSlice.@Nullable MappedView polydium$vertexView;

    @Unique
    private @Nullable ByteBuffer polydium$subDataStaging;

    @Shadow
    @Final
    private StagedVertexBuffer.GpuBufferPool stagingGpuBufferPool;

    @Shadow
    private static CompactVectorArray decodeSortingPoints(StagedVertexBuffer.Draw draw) {
        throw new AssertionError();
    }

    @Inject(method = "uploadDrawsToBuffers", at = @At("HEAD"), cancellable = true)
    private void polydium$writeDirectly(GpuDevice device, List<StagedVertexBuffer.Draw> draws, GpuBuffer vertexGpuBuffer, @Nullable GpuBuffer indexGpuBuffer, int vertexBufferSize, int indexBufferSize, CallbackInfo ci) {
        if (!polydium$isWritable(vertexGpuBuffer)
                || (indexGpuBuffer != null && !polydium$isWritable(indexGpuBuffer))) {
            return;
        }
        boolean background = PolydiumToggles.backgroundVertexCopy && VertexCopies.isLevelPrepare() && vertexGpuBuffer instanceof VulkanGpuBuffer.Direct;
        boolean stageable = vertexGpuBuffer instanceof VulkanGpuBuffer.Direct
                && vertexBufferSize + indexBufferSize > POLYDIUM$STAGED_MIN_BYTES
                && device.getDeviceInfo().type() == DeviceType.DISCRETE;
        boolean staged = stageable && VertexCopies.stagesLargeUploads();
        boolean measured = stageable && !staged;
        if (staged && !background) {
            return;
        }
        ci.cancel();
        if (background) {
            this.polydium$queueCopies(device, draws, vertexGpuBuffer, indexGpuBuffer, vertexBufferSize, indexBufferSize, staged, measured);
            return;
        }
        if (Math.max(vertexBufferSize, indexBufferSize) <= POLYDIUM$SUBDATA_MAX_BYTES
                && GlSubData.applies(vertexGpuBuffer) && (indexGpuBuffer == null || GlSubData.applies(indexGpuBuffer))) {
            this.polydium$uploadWithSubData(draws, vertexGpuBuffer, indexGpuBuffer, vertexBufferSize, indexBufferSize);
            return;
        }
        try (GpuBufferSlice.MappedView view = vertexGpuBuffer.slice(0L, vertexBufferSize).map(false, true)) {
            long start = System.nanoTime();
            polydium$writeVertices(draws, view.data());
            if (measured) {
                VertexCopies.measureDirectWrite(vertexBufferSize, System.nanoTime() - start);
            }
        }
        try (GpuBufferSlice.MappedView view = indexGpuBuffer == null ? null : indexGpuBuffer.slice(0L, indexBufferSize).map(false, true)) {
            polydium$writeIndices(draws, view == null ? null : view.data());
        }
    }

    @Unique
    private void polydium$uploadWithSubData(List<StagedVertexBuffer.Draw> draws, GpuBuffer vertexGpuBuffer, @Nullable GpuBuffer indexGpuBuffer, int vertexBufferSize, int indexBufferSize) {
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
                buffer.position(draw.vertexOffset);
                for (ByteBufferBuilder.Result slice : draw.vertexBufferSlices) {
                    buffer.put(slice.byteBuffer());
                }
            }
        }
    }

    @Unique
    private static void polydium$writeIndices(List<StagedVertexBuffer.Draw> draws, @Nullable ByteBuffer buffer) {
        for (StagedVertexBuffer.Draw draw : draws) {
            if (!draw.isEmpty()) {
                VertexSorting sorting = draw.quadSorting;
                if (buffer != null && sorting != null) {
                    MeshData.SortState sortState = new MeshData.SortState(decodeSortingPoints(draw), draw.indexType());
                    buffer.position(draw.indexOffset);
                    sortState.writeSortedIndexBuffer(buffer, sorting);
                }
                draw.freeVertexData();
            }
        }
    }

    @Unique
    private void polydium$queueCopies(GpuDevice device, List<StagedVertexBuffer.Draw> draws, GpuBuffer vertexGpuBuffer, @Nullable GpuBuffer indexGpuBuffer, int vertexBufferSize, int indexBufferSize, boolean staged, boolean measured) {
        if (this.polydium$vertexView != null)
            throw new IllegalStateException("The previous vertex upload has not finished");

        GpuBuffer stagingBuffer = staged ? this.stagingGpuBufferPool.acquire(device, vertexBufferSize + indexBufferSize) : null;

        this.polydium$vertexView = (stagingBuffer == null ? vertexGpuBuffer : stagingBuffer).slice(0L, vertexBufferSize).map(false, true);

        try {
            VertexCopies.track(this);

            ByteBuffer vertices = this.polydium$vertexView.data();

            this.polydium$vertexCopy.begin(measured);

            for (StagedVertexBuffer.Draw draw : draws) {
                if (draw.isEmpty())
                    continue;

                this.polydium$copiedDraws.add(draw);
                vertices.position(draw.vertexOffset);

                for (ByteBufferBuilder.Result slice : draw.vertexBufferSlices)
                    this.polydium$queueCopy(slice, vertices);
            }

            this.polydium$vertexCopy.seal();

            if (indexGpuBuffer == null) {
                if (stagingBuffer != null)
                    device.createCommandEncoder().copyToBuffer(stagingBuffer.slice(0L, vertexBufferSize), vertexGpuBuffer.slice(0L, vertexBufferSize));

                return;
            }

            GpuBufferSlice indexTarget = stagingBuffer == null ? indexGpuBuffer.slice(0L, indexBufferSize) : stagingBuffer.slice(vertexBufferSize, indexBufferSize);

            try (GpuBufferSlice.MappedView view = indexTarget.map(false, true)) {
                ByteBuffer buffer = view.data();

                for (StagedVertexBuffer.Draw draw : draws) {

                    if (draw.isEmpty() || draw.quadSorting == null)
                        continue;

                    MeshData.SortState sortState = new MeshData.SortState(decodeSortingPoints(draw), draw.indexType());

                    buffer.position(draw.indexOffset);
                    sortState.writeSortedIndexBuffer(buffer, draw.quadSorting);
                }
            }

            if (stagingBuffer != null) {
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
            VertexCopies.untrack(this);

            try {
                view.close();
            } finally {
                for (StagedVertexBuffer.Draw draw : this.polydium$copiedDraws)
                    draw.freeVertexData();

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
