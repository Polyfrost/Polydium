/*
 * Copied from Nvidium (https://github.com/MCRcortex/nvidium), branch 26.3,
 * src/main/java/me/cortex/nvidium/util/BufferArena.java
 * Copyright (C) Cortex and the Nvidium contributors
 * Modified for Polydium.
 * SPDX-License-Identifier: LGPL-3.0-only
 */
package org.polyfrost.polydium.mesh.util;

import org.polyfrost.polydium.mesh.buffers.UploadStream;

import org.polyfrost.polydium.mesh.Nvidium;
import org.polyfrost.polydium.mesh.buffers.MeshDevice;
import org.polyfrost.polydium.mesh.buffers.IDeviceMappedBuffer;
import org.polyfrost.polydium.mesh.buffers.ISparseBuffer;

public class BufferArena {
    SegmentedManager segments = new SegmentedManager();
    private final MeshDevice device;
    public final IDeviceMappedBuffer buffer;
    public final IDeviceMappedBuffer[] buffers;
    public final long quadsPerBuffer;
    private long totalQuads;
    private final int vertexFormatSize;
    private final long bufferBytes;

    private long memory_size;
    private boolean canGrow = true;

    public BufferArena(MeshDevice device, long memory, int vertexFormatSize) {
        this(device, 1, memory, vertexFormatSize);
    }

    public BufferArena(MeshDevice device, int bufferCount, long bufferBytes, int vertexFormatSize) {
        this.device = device;
        this.vertexFormatSize = vertexFormatSize;
        this.bufferBytes = bufferBytes;
        if (Nvidium.SUPPORTS_PERSISTENT_SPARSE_ADDRESSABLE_BUFFER) {
            buffer = device.createSparseBuffer(80000000000L);
            buffers = new IDeviceMappedBuffer[]{buffer};
            quadsPerBuffer = Long.MAX_VALUE;
        } else {
            quadsPerBuffer = bufferBytes/(4L*this.vertexFormatSize);
            buffers = new IDeviceMappedBuffer[bufferCount];
            buffers[0] = device.createDeviceOnlyMappedBuffer(bufferBytes);
            this.memory_size = bufferBytes;
            buffer = buffers[0];
            this.segments.setLimit(bufferCount * quadsPerBuffer);
        }
        this.reserve(1);
        long[] fillers = new long[buffers.length];
        for (int k = 1; k < buffers.length; k++) {
            fillers[k] = this.reserve((int) (k * quadsPerBuffer - this.segments.getSize()));
            this.reserve(1);
        }
        for (int k = 1; k < buffers.length; k++)
            this.free((int) fillers[k]);
    }

    private long reserve(int quadCount) {
        long addr = segments.alloc(quadCount);
        totalQuads += quadCount;
        return addr;
    }

    public int allocQuads(int quadCount) {
        int addr = (int) segments.alloc(quadCount);
        if (addr == SegmentedManager.SIZE_LIMIT) {
            return addr;
        }
        int index = (int) (Integer.toUnsignedLong(addr) / quadsPerBuffer);
        if (buffers[index] == null) {
            if (!this.canGrow) {
                segments.free(addr);
                return (int) SegmentedManager.SIZE_LIMIT;
            }
            try {
                buffers[index] = device.createDeviceOnlyMappedBuffer(bufferBytes);
            } catch (Throwable throwable) {
                Nvidium.LOGGER.error("Failed to create terrain buffer {} of {} MB, terrain stays in {} MB", index, bufferBytes >> 20, memory_size >> 20, throwable);
                this.canGrow = false;
                segments.free(addr);
                return (int) SegmentedManager.SIZE_LIMIT;
            }
            memory_size += bufferBytes;
        }
        totalQuads += quadCount;
        if (buffer instanceof ISparseBuffer psab) {
            psab.ensureAllocated(Integer.toUnsignedLong(addr) * 4L * vertexFormatSize, quadCount * 4L * vertexFormatSize);
        }
        return addr;
    }

    public void free(int addr) {
        int count = segments.free(addr);
        totalQuads -= count;
        if (buffer instanceof ISparseBuffer psab) {
            psab.deallocate(Integer.toUnsignedLong(addr) * 4L * vertexFormatSize, count * 4L * vertexFormatSize);
        }
    }

    public long upload(UploadStream stream, int addr) {
        long quad = Integer.toUnsignedLong(addr);
        return stream.upload(buffers[(int) (quad / quadsPerBuffer)], (quad % quadsPerBuffer)*4L*vertexFormatSize, (int) segments.getSize(addr)*4*vertexFormatSize);
    }

    public void delete() {
        for (IDeviceMappedBuffer b : buffers)
            if (b != null) b.delete();
    }

    public int getAllocatedMB() {
        if (buffer instanceof ISparseBuffer psab) {
            return (int) ((psab.getPagesCommitted() * ISparseBuffer.PAGE_SIZE) / (1024 * 1024));
        } else {
            return (int) (memory_size/(1024*1024));
        }
    }

    public int getUsedMB() {
        return (int) ((totalQuads * vertexFormatSize * 4)/(1024*1024));
    }

    public long getMemoryUsed() {
        if (buffer instanceof ISparseBuffer psab) {
            return (psab.getPagesCommitted() * ISparseBuffer.PAGE_SIZE);
        } else {
            return memory_size;
        }
    }

    public float getFragmentation() {
        long expected = totalQuads * vertexFormatSize * 4;
        return (float) ((double)expected/getMemoryUsed());
    }

    public boolean canReuse(int addr, int quads) {
        return this.segments.getSize(addr) == quads;
    }
}
