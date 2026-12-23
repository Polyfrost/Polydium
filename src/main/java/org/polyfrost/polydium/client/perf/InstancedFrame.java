package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

// The mobs one prepared feature frame draws from GPU meshes, grouped by vanilla draw and model. Everything here is reused,
// so a steady frame allocates nothing.
public final class InstancedFrame {
    static final int MIN_BUFFER_BYTES = 1 << 16;

    private static final int INSTANCE_INTS = InstancedPipelines.INSTANCE_BYTES / 4;

    // On StagedVertexBuffer.Draw
    public interface Draw {
        Batch polydium$instanced();

        void polydium$setInstanced(Batch first);
    }

    public static final class Batch {
        InstancedModel model;
        RenderPipeline pipeline;
        Batch next;
        int count;
        int firstByte;
        private int[] instances = new int[16 * INSTANCE_INTS];

        private void add(int color, int overlay, int light, int firstPart) {
            int at = this.count++ * INSTANCE_INTS;
            if (at == this.instances.length) {
                this.instances = Arrays.copyOf(this.instances, at * 2);
            }
            this.instances[at] = color;
            this.instances[at + 1] = overlay;
            this.instances[at + 2] = light;
            this.instances[at + 3] = firstPart;
        }
    }

    private final List<Batch> batches = new ArrayList<>();
    private int batchCount;
    private int instanceCount;
    private int partCount;
    private ByteBuffer matrices = MemoryUtil.memAlloc(MIN_BUFFER_BYTES);
    private ByteBuffer instances = MemoryUtil.memAlloc(MIN_BUFFER_BYTES);

    GpuBuffer matrixBuffer;
    GpuBuffer instanceBuffer;

    public boolean isEmpty() {
        return this.batchCount == 0;
    }

    public void add(Draw draw, InstancedModel model, RenderPipeline pipeline, Matrix4fc pose, int light, int overlay, int color) {
        Batch last = null;
        Batch batch = draw.polydium$instanced();
        while (batch != null && batch.model != model) {
            last = batch;
            batch = batch.next;
        }
        if (batch == null) {
            batch = this.nextBatch();
            batch.model = model;
            batch.pipeline = pipeline;
            if (last == null) {
                draw.polydium$setInstanced(batch);
            } else {
                last.next = batch;
            }
        }
        int bytes = (this.partCount + model.slotCount()) * InstancedModel.MATRIX_BYTES;
        if (bytes > this.matrices.capacity()) {
            this.matrices = MemoryUtil.memRealloc(this.matrices, bufferSize(bytes));
        }
        model.writeMatrices(pose, MemoryUtil.memAddress0(this.matrices) + (long) this.partCount * InstancedModel.MATRIX_BYTES);
        // ARGB to the RGBA bytes the vertex format wants
        batch.add(color & 0xFF00FF00 | (color & 0xFF) << 16 | color >>> 16 & 0xFF, overlay, light, this.partCount);
        this.partCount += model.slotCount();
        this.instanceCount++;
    }

    private Batch nextBatch() {
        if (this.batchCount == this.batches.size()) {
            this.batches.add(new Batch());
        }
        return this.batches.get(this.batchCount++);
    }

    static int bufferSize(int bytes) {
        return Math.max(MIN_BUFFER_BYTES, bytes <= 1 ? 1 : Integer.highestOneBit(bytes - 1) << 1);
    }

    // Outside render passes only
    void upload(IntFunction<GpuBuffer> buffers, BiConsumer<GpuBuffer, ByteBuffer> writer) {
        ByteBuffer packed = this.packInstances();
        this.matrixBuffer = buffers.apply(bufferSize(this.matrixBytes().remaining()));
        writer.accept(this.matrixBuffer, this.matrixBytes());
        this.instanceBuffer = buffers.apply(bufferSize(packed.remaining()));
        writer.accept(this.instanceBuffer, packed);
    }

    ByteBuffer matrixBytes() {
        return this.matrices.clear().limit(this.partCount * InstancedModel.MATRIX_BYTES);
    }

    ByteBuffer packInstances() {
        int bytes = this.instanceCount * InstancedPipelines.INSTANCE_BYTES;
        if (bytes > this.instances.capacity()) {
            this.instances = MemoryUtil.memRealloc(this.instances, bufferSize(bytes));
        }
        this.instances.clear();
        for (int i = 0; i < this.batchCount; i++) {
            Batch batch = this.batches.get(i);
            batch.firstByte = this.instances.position();
            for (int at = 0; at < batch.count * INSTANCE_INTS; at++) {
                this.instances.putInt(batch.instances[at]);
            }
        }
        return this.instances.flip();
    }

    public void clear() {
        for (int i = 0; i < this.batchCount; i++) {
            Batch batch = this.batches.get(i);
            batch.model = null;
            batch.pipeline = null;
            batch.next = null;
            batch.count = 0;
        }
        this.batchCount = 0;
        this.instanceCount = 0;
        this.partCount = 0;
        this.matrixBuffer = null;
        this.instanceBuffer = null;
    }

    // Not usable afterwards. The GPU buffers belong to the pool.
    void close() {
        this.clear();
        MemoryUtil.memFree(this.matrices);
        MemoryUtil.memFree(this.instances);
        this.matrices = null;
        this.instances = null;
    }
}
//?}
