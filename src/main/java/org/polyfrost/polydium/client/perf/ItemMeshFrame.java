//~ identifier
package org.polyfrost.polydium.client.perf;

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.joml.Matrix4fc;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.IntFunction;

// The items one prepared feature frame draws from meshes: one batch per render type and group, whatever the models are.
// Every instance draws up to CHUNK_QUADS quads, so a bigger model takes several. Everything here is reused.
public final class ItemMeshFrame {
    static final int CHUNK_QUADS = 16;
    // Three matrix rows, four tints, overlay, light, first quad, quad count
    static final int RECORD_BYTES = 80;

    private static final int FIRST_BYTES = RECORD_BYTES * 256;

    // On StagedVertexBuffer.Draw
    public interface Draw {
        Batch polydium$itemBatch();

        void polydium$setItemBatch(Batch first);
    }

    public static final class Batch {
        RenderType type;
        RenderPipeline pipeline;
        ItemMeshFrame frame;
        Batch next;
        int count;
        int mostQuads;
        int firstByte;
        private long records;
        private int capacity;

        void add(ItemMesh mesh, Matrix4fc pose, int light, int overlay, int[] tints) {
            int chunks = (mesh.quadCount + CHUNK_QUADS - 1) / CHUNK_QUADS;
            this.reserve((this.count + chunks) * RECORD_BYTES);
            long at = this.records + (long) this.count * RECORD_BYTES;
            MemoryUtil.memPutFloat(at, pose.m00());
            MemoryUtil.memPutFloat(at + 4L, pose.m10());
            MemoryUtil.memPutFloat(at + 8L, pose.m20());
            MemoryUtil.memPutFloat(at + 12L, pose.m30());
            MemoryUtil.memPutFloat(at + 16L, pose.m01());
            MemoryUtil.memPutFloat(at + 20L, pose.m11());
            MemoryUtil.memPutFloat(at + 24L, pose.m21());
            MemoryUtil.memPutFloat(at + 28L, pose.m31());
            MemoryUtil.memPutFloat(at + 32L, pose.m02());
            MemoryUtil.memPutFloat(at + 36L, pose.m12());
            MemoryUtil.memPutFloat(at + 40L, pose.m22());
            MemoryUtil.memPutFloat(at + 44L, pose.m32());
            for (int i = 0; i < ItemMesh.MAX_TINTS; i++) {
                int color = i < tints.length ? tints[i] : -1;
                // ARGB to the RGBA bytes the vertex format wants
                MemoryUtil.memPutInt(at + 48L + i * 4L, color & 0xFF00FF00 | (color & 0xFF) << 16 | color >>> 16 & 0xFF);
            }
            MemoryUtil.memPutInt(at + 64L, overlay);
            MemoryUtil.memPutInt(at + 68L, light);
            for (int i = 0; i < chunks; i++) {
                long chunk = at + (long) i * RECORD_BYTES;
                if (i > 0) {
                    MemoryUtil.memCopy(at, chunk, RECORD_BYTES);
                }
                MemoryUtil.memPutInt(chunk + 72L, mesh.firstQuad + i * CHUNK_QUADS);
                MemoryUtil.memPutInt(chunk + 76L, Math.min(CHUNK_QUADS, mesh.quadCount - i * CHUNK_QUADS));
            }
            this.count += chunks;
            this.mostQuads = Math.max(this.mostQuads, Math.min(CHUNK_QUADS, mesh.quadCount));
        }

        private void reserve(int bytes) {
            if (bytes > this.capacity) {
                this.capacity = Math.max(FIRST_BYTES, Integer.highestOneBit(bytes) << 1);
                this.records = MemoryUtil.nmemReallocChecked(this.records, this.capacity);
            }
        }
    }

    private final List<Batch> batches = new ArrayList<>();
    private int batchCount;
    private int groupStart;
    private ByteBuffer staging;

    GpuBuffer buffer;

    public boolean isEmpty() {
        return this.batchCount == 0;
    }

    // Groups are drawn at different times, so a batch belongs to one
    public void beginGroup() {
        this.groupStart = this.batchCount;
    }

    Batch find(RenderType type) {
        for (int i = this.groupStart; i < this.batchCount; i++) {
            if (this.batches.get(i).type == type) {
                return this.batches.get(i);
            }
        }
        return null;
    }

    // Drawn with this vanilla draw, before its vertices
    Batch start(RenderType type, RenderPipeline pipeline, Draw draw) {
        if (this.batchCount == this.batches.size()) {
            this.batches.add(new Batch());
        }
        Batch batch = this.batches.get(this.batchCount++);
        batch.type = type;
        batch.pipeline = pipeline;
        batch.frame = this;
        batch.next = draw.polydium$itemBatch();
        draw.polydium$setItemBatch(batch);
        return batch;
    }

    ByteBuffer pack() {
        int bytes = 0;
        for (int i = 0; i < this.batchCount; i++) {
            bytes += this.batches.get(i).count * RECORD_BYTES;
        }
        if (this.staging == null || bytes > this.staging.capacity()) {
            this.staging = MemoryUtil.memRealloc(this.staging, InstancedFrame.bufferSize(bytes));
        }
        int at = 0;
        for (int i = 0; i < this.batchCount; i++) {
            Batch batch = this.batches.get(i);
            batch.firstByte = at;
            MemoryUtil.memCopy(batch.records, MemoryUtil.memAddress0(this.staging) + at, (long) batch.count * RECORD_BYTES);
            at += batch.count * RECORD_BYTES;
        }
        return this.staging.clear().limit(bytes);
    }

    // Outside render passes only
    void upload(IntFunction<GpuBuffer> buffers, BiConsumer<GpuBuffer, ByteBuffer> writer) {
        ByteBuffer packed = this.pack();
        this.buffer = buffers.apply(InstancedFrame.bufferSize(packed.remaining()));
        writer.accept(this.buffer, packed);
    }

    public void clear() {
        for (int i = 0; i < this.batchCount; i++) {
            Batch batch = this.batches.get(i);
            batch.type = null;
            batch.pipeline = null;
            batch.next = null;
            batch.count = 0;
            batch.mostQuads = 0;
        }
        this.batchCount = 0;
        this.groupStart = 0;
        this.buffer = null;
    }

    // Not usable afterwards. The GPU buffer belongs to the pool.
    void close() {
        this.clear();
        for (Batch batch : this.batches) {
            MemoryUtil.nmemFree(batch.records);
        }
        this.batches.clear();
        MemoryUtil.memFree(this.staging);
        this.staging = null;
    }
}
//?}
