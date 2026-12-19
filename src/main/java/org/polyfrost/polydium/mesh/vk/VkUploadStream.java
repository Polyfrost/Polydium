package org.polyfrost.polydium.mesh.vk;

//? if >= 1.21.11 {
import com.mojang.renderpearl.api.buffers.GpuBuffer;
//? if >= 26.2 {
import com.mojang.renderpearl.api.buffers.TransientMemory;
import com.mojang.renderpearl.backend.vulkan.VulkanCommandEncoder;
import com.mojang.renderpearl.backend.vulkan.VulkanGpuBuffer;
//?} else {
/*import org.polyfrost.polydium.vulkan.VulkanCommandEncoder;
import org.polyfrost.polydium.vulkan.VulkanGpuBuffer;
import org.polyfrost.polydium.vulkan.compat.TransientMemory;
*///?}
import it.unimi.dsi.fastutil.longs.Long2LongRBTreeMap;
import it.unimi.dsi.fastutil.longs.Long2LongSortedMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.polyfrost.polydium.mesh.buffers.Buffer;
import org.polyfrost.polydium.mesh.buffers.UploadStream;

import java.util.Arrays;

final class VkUploadStream implements UploadStream {
    private static final long BLOCK_BYTES = 4L << 20;
    private static final int KEPT_BLOCKS = 4;
    private static final int FIELDS = 5;

    private long[] blockAddress = new long[4];
    private long[] blockCapacity = new long[4];
    private long[] blockUsed = new long[4];
    private int blocks;
    private int allocated;

    private long[] uploads = new long[FIELDS * 256];
    private int count;

    private VkBufferCopy.Buffer regions = VkBufferCopy.calloc(64);
    private final Long2ObjectOpenHashMap<Long2LongRBTreeMap> written = new Long2ObjectOpenHashMap<>();

    @Override
    public long upload(Buffer buffer, long destOffset, long size) {
        if (size <= 0 || destOffset < 0 || destOffset + size > buffer.getSize()) {
            throw new IllegalArgumentException("Upload of " + size + " bytes at " + destOffset + " outside a " + buffer.getSize() + " byte buffer");
        }

        int block = this.blocks - 1;
        if (block < 0 || this.blockUsed[block] + size > this.blockCapacity[block]) {
            block = this.newBlock(Math.max(BLOCK_BYTES, size));
        }
        long offset = this.blockUsed[block];
        this.blockUsed[block] += size;

        if (this.uploads.length < (this.count + 1) * FIELDS) {
            this.uploads = Arrays.copyOf(this.uploads, this.uploads.length * 2);
        }
        int base = this.count++ * FIELDS;
        this.uploads[base] = block;
        this.uploads[base + 1] = offset;
        this.uploads[base + 2] = ((VkMeshDevice.VkBuffer) buffer).vk();
        this.uploads[base + 3] = destOffset;
        this.uploads[base + 4] = size;
        return this.blockAddress[block] + offset;
    }

    private int newBlock(long capacity) {
        int block = this.blocks;
        if (block < this.allocated && this.blockCapacity[block] < capacity) {
            MemoryUtil.nmemFree(this.blockAddress[block]);
            this.blockAddress[block] = MemoryUtil.nmemAlloc(capacity);
            this.blockCapacity[block] = capacity;
        } else if (block == this.allocated) {
            if (block == this.blockAddress.length) {
                int length = block * 2;
                this.blockAddress = Arrays.copyOf(this.blockAddress, length);
                this.blockCapacity = Arrays.copyOf(this.blockCapacity, length);
                this.blockUsed = Arrays.copyOf(this.blockUsed, length);
            }
            this.blockAddress[block] = MemoryUtil.nmemAlloc(capacity);
            this.blockCapacity[block] = capacity;
            this.allocated++;
        }
        this.blockUsed[block] = 0L;
        return this.blocks++;
    }

    boolean flush(VkCommandBuffer commands, TransientMemory staging) {
        if (this.count == 0) {
            this.release();
            return false;
        }

        long[] stagingBuffer = new long[this.blocks];
        long[] stagingOffset = new long[this.blocks];
        for (int block = 0; block < this.blocks; block++) {
            long used = this.blockUsed[block];
            if (used == 0L)
                continue;
            try (var view = staging.allocateStaging(used, 16L, GpuBuffer.USAGE_COPY_SRC)) {
                MemoryUtil.memCopy(this.blockAddress[block], MemoryUtil.memAddress(view.data()), used);
                stagingBuffer[block] = ((VulkanGpuBuffer) view.slice().buffer()).vkBuffer();
                stagingOffset[block] = view.slice().offset();
            }
        }

        long source = 0L;
        long target = 0L;
        int pending = 0;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            for (int i = 0; i < this.count; i++) {
                int base = i * FIELDS;
                int block = (int) this.uploads[base];
                long src = stagingBuffer[block];
                long dst = this.uploads[base + 2];
                long dstOffset = this.uploads[base + 3];
                long size = this.uploads[base + 4];

                boolean overlap = this.overlaps(dst, dstOffset, dstOffset + size);
                if (pending > 0 && (overlap || src != source || dst != target)) {
                    this.copy(commands, source, target, pending);
                    pending = 0;
                }
                if (overlap) {
                    VulkanCommandEncoder.memoryBarrier(commands, stack);
                    this.clearWritten();
                }
                Long2LongRBTreeMap ranges = this.written.get(dst);
                if (ranges == null)
                    this.written.put(dst, ranges = new Long2LongRBTreeMap());
                ranges.put(dstOffset, dstOffset + size);

                source = src;
                target = dst;
                if (pending == this.regions.capacity()) {
                    VkBufferCopy.Buffer grown = VkBufferCopy.calloc(pending * 2);
                    MemoryUtil.memCopy(this.regions.address(), grown.address(), (long) pending * VkBufferCopy.SIZEOF);
                    this.regions.free();
                    this.regions = grown;
                }
                this.regions.get(pending++).set(stagingOffset[block] + this.uploads[base + 1], dstOffset, size);
            }
            this.copy(commands, source, target, pending);
        }

        this.clearWritten();
        this.release();
        return true;
    }

    private void clearWritten() {
        for (Long2LongRBTreeMap ranges : this.written.values())
            ranges.clear();
    }

    private void copy(VkCommandBuffer commands, long source, long target, int regions) {
        VK10.vkCmdCopyBuffer(commands, source, target, this.regions.position(0).limit(regions));
        this.regions.clear();
    }

    private boolean overlaps(long buffer, long start, long end) {
        Long2LongRBTreeMap ranges = this.written.get(buffer);
        if (ranges == null || ranges.isEmpty())
            return false;
        Long2LongSortedMap below = ranges.headMap(start + 1);
        if (!below.isEmpty() && below.get(below.lastLongKey()) > start)
            return true;
        Long2LongSortedMap above = ranges.tailMap(start);
        return !above.isEmpty() && above.firstLongKey() < end;
    }

    void release() {
        for (int block = KEPT_BLOCKS; block < this.allocated; block++)
            MemoryUtil.nmemFree(this.blockAddress[block]);
        this.allocated = Math.min(this.allocated, KEPT_BLOCKS);
        this.blocks = 0;
        this.count = 0;
    }

    void delete() {
        for (int block = 0; block < this.allocated; block++)
            MemoryUtil.nmemFree(this.blockAddress[block]);
        this.allocated = 0;
        this.blocks = 0;
        this.count = 0;
        this.regions.free();
    }
}
//?}
