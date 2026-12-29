package org.polyfrost.polydium.gl;

import static org.lwjgl.system.MemoryUtil.memCopy;
import static org.lwjgl.system.MemoryUtil.memGetAddress;
import static org.lwjgl.system.MemoryUtil.memGetInt;
import static org.lwjgl.system.MemoryUtil.memPutAddress;
import static org.lwjgl.system.MemoryUtil.memPutInt;
import static org.lwjgl.system.MemoryUtil.memPutLong;
import static org.lwjgl.system.MemoryUtil.nmemAlloc;
import static org.lwjgl.system.MemoryUtil.nmemFree;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import org.jspecify.annotations.Nullable;
import org.lwjgl.opengl.GL11C;
import org.lwjgl.opengl.GL15C;
import org.lwjgl.opengl.GL21C;
import org.lwjgl.opengl.GL30C;
import org.lwjgl.opengl.GL31C;
import org.lwjgl.opengl.GL40C;
import org.lwjgl.opengl.GL43C;
import org.lwjgl.opengl.GL44C;
import org.lwjgl.opengl.GL46C;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkCommandBuffer;

/**
 * Buffer objects.
 */
public final class GlBuffers {
    private static final int MIN_CLASS = 8;
    private static final int MAX_CLASS = 24;
    /**
     * Bytes of idle host-visible storage kept per size class.
     */
    private static final long KEEP_BYTES = 16L << 20;

    private record Storage(long buffer, long allocation, long mapped, long size) {
    }

    // Java can't create arrays of a generic type
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static final ArrayDeque<Storage>[] POOL = new ArrayDeque[MAX_CLASS + 1];

    private static GlBuffer[] table = new GlBuffer[256];
    /**
     * Buffers of the backend's that were used here.
     */
    private static final HashMap<Integer, GlBuffer> SHARED = new HashMap<>();
    private static final ArrayDeque<Integer> FREE_NAMES = new ArrayDeque<>();
    private static int nextName = 1;
    static {
        for (int i = MIN_CLASS; i <= MAX_CLASS; i++) POOL[i] = new ArrayDeque<>();
    }

    private GlBuffers() {
    }

    private static @Nullable GlBuffer shared(int name) {
        GlBuffer known = SHARED.get(name);
        if (known != null) return known;
        Host.Buffer host = Host.buffer(name);
        if (host == null) return null;
        GlBuffer buffer = new GlBuffer(name);
        buffer.shared = buffer.immutable = true;
        buffer.vkBuffer = host.buffer();
        buffer.size = buffer.capacity = host.size();
        buffer.mapped = host.mapped();
        buffer.usage = GL15C.GL_DYNAMIC_DRAW;
        SHARED.put(name, buffer);
        return buffer;
    }

    static void forget(int name) {
        GlBuffer buffer = SHARED.remove(name);
        if (buffer == null) return;
        unbind(buffer);
        freeClientMap(buffer);
        buffer.vkBuffer = buffer.mapped = 0;
    }

    /**
     * Moves a binding of a vertex array from one buffer to another.
     */
    static @Nullable GlBuffer hold(@Nullable GlBuffer old, @Nullable GlBuffer next) {
        if (next != null) next.holders++;
        if (old != null && --old.holders == 0 && old.deleted) release(old);
        return next;
    }

    static @Nullable GlBuffer get(int name) {
        if (name >= SharedNames.FIRST) return shared(name);
        return name > 0 && name < table.length ? table[name] : null;
    }

    private static int newName() {
        Integer reused = FREE_NAMES.poll();
        return reused != null ? reused : nextName++;
    }

    /**
     * Buffer with this name, which bind calls create on first use.
     */
    static @Nullable GlBuffer create(int name) {
        if (name == 0) return null;
        if (name >= SharedNames.FIRST) return shared(name);
        if (name >= table.length) table = Arrays.copyOf(table, Math.max(name + 1, table.length * 2));
        GlBuffer buffer = table[name];
        if (buffer == null) {
            buffer = table[name] = new GlBuffer(name);
            // Compat GL lets callers invent names.
            if (name >= nextName) nextName = name + 1;
        }
        return buffer;
    }

    private static void attach(GlBuffer buffer, long size, boolean host, boolean cached) {
        int sizeClass = Math.max(MIN_CLASS, 64 - Long.numberOfLeadingZeros(Math.max(size, 1) - 1));
        if (host && !cached && sizeClass <= MAX_CLASS) {
            Storage storage = POOL[sizeClass].poll();
            if (storage == null) {
                long capacity = 1L << sizeClass;
                Memory.createBuffer(capacity, true, false);
                storage = new Storage(Memory.handle, Memory.allocation, Memory.mapped, capacity);
            }
            buffer.vkBuffer = storage.buffer;
            buffer.allocation = storage.allocation;
            buffer.mapped = storage.mapped;
            buffer.capacity = storage.size;
        } else {
            Memory.createBuffer(size, host, cached);
            buffer.vkBuffer = Memory.handle;
            buffer.allocation = Memory.allocation;
            buffer.mapped = Memory.mapped;
            buffer.capacity = Math.max(size, 4);
        }
        buffer.hostCached = cached;
        buffer.offset = 0;
        buffer.lastUsed = buffer.uploadSerial = buffer.gpuWritten = 0;
        moved(buffer);
    }

    private static void moved(GlBuffer buffer) {
        buffer.version++;
        GlState.dirty |= Dirty.VERTEX | Dirty.DESCRIPTORS;
    }

    private static void release(GlBuffer buffer) {
        if (buffer.allocation == 0) return;
        long size = buffer.capacity;
        boolean pooled = buffer.mapped != 0 && !buffer.hostCached && Long.bitCount(size) == 1 && size >= 1L << MIN_CLASS && size <= 1L << MAX_CLASS;
        if (!pooled) {
            Memory.destroyBuffer(buffer.vkBuffer, buffer.allocation);
        } else {
            Storage storage = new Storage(buffer.vkBuffer, buffer.allocation, buffer.mapped, size);
            if (busy(buffer)) Frames.defer(() -> recycle(storage));
            else recycle(storage);
        }
        buffer.vkBuffer = buffer.allocation = buffer.mapped = buffer.capacity = 0;
        moved(buffer);
    }

    private static void recycle(Storage storage) {
        ArrayDeque<Storage> pool = POOL[63 - Long.numberOfLeadingZeros(storage.size)];
        if (pool.size() * storage.size >= KEEP_BYTES && pool.size() > 1) Memory.destroyBuffer(storage.buffer, storage.allocation);
        else pool.push(storage);
    }

    /**
     * Whether commands that are not known to be finished touch the storage.
     */
    private static boolean busy(GlBuffer buffer) {
        if (buffer.shared) return true;
        long last = Math.max(buffer.lastUsed, buffer.uploadSerial);
        return last >= Frames.serial() || !Frames.finished(last);
    }

    /**
     * Replaces the storage: the GL way to avoid a stall.
     */
    static void data(GlBuffer buffer, long size, long data, int usage) {
        buffer.usage = usage;
        boolean host = Vk.unifiedMemory || usage != GL15C.GL_STATIC_DRAW || size <= 4096;
        boolean fits = buffer.allocation != 0 && buffer.capacity >= size && buffer.capacity <= Math.max(size * 4, 1 << MIN_CLASS)
                && buffer.mapped != 0 == host && !buffer.hostCached;
        if (!fits || busy(buffer)) {
            release(buffer);
            attach(buffer, size, host, false);
        } else if (buffer.size != size) {
            moved(buffer);
        }
        buffer.size = size;
        buffer.clientMap = 0;
        if (data != 0 && size > 0) write(buffer, 0, size, data);
    }

    /**
     * Writes bytes so that recorded commands still see the old ones.
     */
    private static void write(GlBuffer buffer, long offset, long size, long data) {
        if (buffer.mapped != 0) {
            if (!busy(buffer)) {
                memCopy(data, buffer.mapped + offset, size);
                return;
            }
            if (offset == 0 && size == buffer.size && !buffer.immutable) {
                release(buffer);
                attach(buffer, size, true, false);
                memCopy(data, buffer.mapped, size);
                return;
            }
        }
        long staging = Ring.alloc(size, 16);
        memCopy(data, staging, size);
        copy(Ring.buffer, Ring.offset, null, buffer, offset, size);
    }

    /**
     * Buffer to buffer copy, placed before the frame's draws when nothing drew from the destination yet.
     */
    private static void copy(long source, long sourceOffset, GlBuffer sourceObject, GlBuffer target, long offset, long size) {
        boolean early = !target.shared && (sourceObject == null || !sourceObject.shared) && target.lastUsed < Frames.serial() && target.gpuWritten < Frames.serial()
                && (sourceObject == null || sourceObject.gpuWritten < Frames.serial());
        VkCommandBuffer cmd;
        if (early) {
            cmd = Frames.uploadCmd();
            // an earlier upload may have written either side
            Frames.fullBarrier(cmd);
            target.uploadSerial = Frames.serial();
            if (sourceObject != null) sourceObject.uploadSerial = Frames.serial();
        } else {
            cmd = Passes.transfer();
            target.lastUsed = target.gpuWritten = Frames.serial();
            if (sourceObject != null) sourceObject.lastUsed = Frames.serial();
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkBufferCopy.Buffer region = VkBufferCopy.malloc(1, stack);
            region.srcOffset(sourceOffset).dstOffset(target.offset + offset).size(size);
            VK12.vkCmdCopyBuffer(cmd, source, target.vkBuffer, region);
        }
        // the CPU may read it before anything else is recorded
        if (early && target.mapped != 0) Frames.fullBarrier(cmd);
    }

    /**
     * Makes the storage host visible, keeping its contents.
     */
    private static void makeHostVisible(GlBuffer buffer, boolean cached) {
        if (buffer.mapped != 0) return;
        long source = buffer.vkBuffer;
        long allocation = buffer.allocation;
        GlBuffer old = new GlBuffer(0);
        old.gpuWritten = buffer.gpuWritten;
        attach(buffer, buffer.size, true, cached);
        copy(source, 0, old, buffer, 0, buffer.size);
        Memory.destroyBuffer(source, allocation);
        Frames.finish(Frames.serial());
    }

    static @Nullable GlBuffer bound(int target) {
        return switch (target) {
            case GL15C.GL_ARRAY_BUFFER -> GlState.arrayBuffer;
            case GL15C.GL_ELEMENT_ARRAY_BUFFER -> GlState.vertexArray.elementBuffer;
            case GL21C.GL_PIXEL_PACK_BUFFER -> GlState.pixelPackBuffer;
            case GL21C.GL_PIXEL_UNPACK_BUFFER -> GlState.pixelUnpackBuffer;
            case GL31C.GL_COPY_READ_BUFFER -> GlState.copyReadBuffer;
            case GL31C.GL_COPY_WRITE_BUFFER -> GlState.copyWriteBuffer;
            case GL40C.GL_DRAW_INDIRECT_BUFFER -> GlState.drawIndirectBuffer;
            case GL43C.GL_DISPATCH_INDIRECT_BUFFER -> GlState.dispatchIndirectBuffer;
            case GL46C.GL_PARAMETER_BUFFER -> GlState.parameterBuffer;
            case GL31C.GL_UNIFORM_BUFFER -> GlState.uniformBuffer;
            case GL43C.GL_SHADER_STORAGE_BUFFER -> GlState.storageBuffer;
            case GL31C.GL_TEXTURE_BUFFER -> GlState.textureBuffer;
            case GL44C.GL_QUERY_BUFFER -> GlState.queryBuffer;
            default -> {
                GlState.fail(GL11C.GL_INVALID_ENUM);
                yield null;
            }
        };
    }

    private static @Nullable GlBuffer boundOrError(int target) {
        GlBuffer buffer = bound(target);
        if (buffer == null) GlState.fail(GL11C.GL_INVALID_OPERATION);
        return buffer;
    }

    private static @Nullable GlBuffer namedOrError(int name) {
        GlBuffer buffer = create(name);
        if (buffer == null) GlState.fail(GL11C.GL_INVALID_OPERATION);
        return buffer;
    }

    public static void glBindBuffer(int target, int name) {
        GlBuffer buffer = create(name);
        switch (target) {
            case GL15C.GL_ARRAY_BUFFER -> GlState.arrayBuffer = buffer;
            case GL15C.GL_ELEMENT_ARRAY_BUFFER -> {
                GlState.vertexArray.bindElements(buffer);
                GlState.dirty |= Dirty.VERTEX;
            }
            case GL21C.GL_PIXEL_PACK_BUFFER -> GlState.pixelPackBuffer = buffer;
            case GL21C.GL_PIXEL_UNPACK_BUFFER -> GlState.pixelUnpackBuffer = buffer;
            case GL31C.GL_COPY_READ_BUFFER -> GlState.copyReadBuffer = buffer;
            case GL31C.GL_COPY_WRITE_BUFFER -> GlState.copyWriteBuffer = buffer;
            case GL40C.GL_DRAW_INDIRECT_BUFFER -> GlState.drawIndirectBuffer = buffer;
            case GL43C.GL_DISPATCH_INDIRECT_BUFFER -> GlState.dispatchIndirectBuffer = buffer;
            case GL46C.GL_PARAMETER_BUFFER -> GlState.parameterBuffer = buffer;
            case GL31C.GL_UNIFORM_BUFFER -> GlState.uniformBuffer = buffer;
            case GL43C.GL_SHADER_STORAGE_BUFFER -> GlState.storageBuffer = buffer;
            case GL31C.GL_TEXTURE_BUFFER -> GlState.textureBuffer = buffer;
            case GL44C.GL_QUERY_BUFFER -> GlState.queryBuffer = buffer;
            default -> GlState.fail(GL11C.GL_INVALID_ENUM);
        }
    }

    public static void glBindBufferBase(int target, int index, int name) {
        bindIndexed(target, index, name, 0, 0);
    }

    public static void glBindBufferRange(int target, int index, int name, long offset, long size) {
        bindIndexed(target, index, name, offset, size);
    }

    private static void bindIndexed(int target, int index, int name, long offset, long size) {
        glBindBuffer(target, name);
        GlBuffer buffer = get(name);
        GlBuffer[] buffers;
        long[] offsets, sizes;
        if (target == GL31C.GL_UNIFORM_BUFFER) {
            buffers = GlState.uniformBuffers;
            offsets = GlState.uniformOffsets;
            sizes = GlState.uniformSizes;
        } else if (target == GL43C.GL_SHADER_STORAGE_BUFFER) {
            buffers = GlState.storageBuffers;
            offsets = GlState.storageOffsets;
            sizes = GlState.storageSizes;
        } else {
            return;
        }
        if (index < 0 || index >= buffers.length) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        if (buffers[index] == buffer && offsets[index] == offset && sizes[index] == size) return;
        buffers[index] = buffer;
        offsets[index] = offset;
        sizes[index] = size;
        GlState.dirty |= Dirty.DESCRIPTORS;
    }

    public static void nglGenBuffers(int count, long names) {
        for (int i = 0; i < count; i++) memPutInt(names + i * 4L, newName());
    }

    public static void nglCreateBuffers(int count, long names) {
        nglGenBuffers(count, names);
        for (int i = 0; i < count; i++) create(memGetInt(names + i * 4L));
    }

    public static boolean glIsBuffer(int name) {
        return get(name) != null;
    }

    public static void nglDeleteBuffers(int count, long names) {
        for (int i = 0; i < count; i++) {
            int name = memGetInt(names + i * 4L);
            if (name <= 0) continue;
            if (name >= SharedNames.FIRST) {
                forget(name);
                continue;
            }
            GlBuffer buffer = get(name);
            if (buffer != null) {
                unbind(buffer);
                freeClientMap(buffer);
                buffer.deleted = true;
                if (buffer.holders == 0) release(buffer);
                table[name] = null;
                FREE_NAMES.add(name);
            } else if (name < nextName && !FREE_NAMES.contains(name)) {
                FREE_NAMES.add(name);
            }
        }
    }

    private static void unbind(GlBuffer buffer) {
        if (GlState.arrayBuffer == buffer) GlState.arrayBuffer = null;
        if (GlState.pixelPackBuffer == buffer) GlState.pixelPackBuffer = null;
        if (GlState.pixelUnpackBuffer == buffer) GlState.pixelUnpackBuffer = null;
        if (GlState.copyReadBuffer == buffer) GlState.copyReadBuffer = null;
        if (GlState.copyWriteBuffer == buffer) GlState.copyWriteBuffer = null;
        if (GlState.drawIndirectBuffer == buffer) GlState.drawIndirectBuffer = null;
        if (GlState.dispatchIndirectBuffer == buffer) GlState.dispatchIndirectBuffer = null;
        if (GlState.parameterBuffer == buffer) GlState.parameterBuffer = null;
        if (GlState.uniformBuffer == buffer) GlState.uniformBuffer = null;
        if (GlState.storageBuffer == buffer) GlState.storageBuffer = null;
        if (GlState.textureBuffer == buffer) GlState.textureBuffer = null;
        if (GlState.queryBuffer == buffer) GlState.queryBuffer = null;
        for (int i = 0; i < GlState.uniformBuffers.length; i++) if (GlState.uniformBuffers[i] == buffer) GlState.uniformBuffers[i] = null;
        for (int i = 0; i < GlState.storageBuffers.length; i++) if (GlState.storageBuffers[i] == buffer) GlState.storageBuffers[i] = null;
        GlVertexArray array = GlState.vertexArray;
        if (array.elementBuffer == buffer) array.bindElements(null);
        for (int i = 0; i < GlVertexArray.ATTRIBUTES; i++) if (array.buffer[i] == buffer) array.bind(i, null);
        GlState.dirty |= Dirty.VERTEX | Dirty.DESCRIPTORS;
    }

    private static void bufferData(@Nullable GlBuffer buffer, long size, long data, int usage) {
        if (buffer == null) return;
        if (buffer.immutable || size < 0) {
            GlState.fail(size < 0 ? GL11C.GL_INVALID_VALUE : GL11C.GL_INVALID_OPERATION);
            return;
        }
        freeClientMap(buffer);
        data(buffer, size, data, usage);
    }

    public static void nglBufferData(int target, long size, long data, int usage) {
        bufferData(boundOrError(target), size, data, usage);
    }

    public static void nglNamedBufferData(int name, long size, long data, int usage) {
        bufferData(namedOrError(name), size, data, usage);
    }

    private static void subData(@Nullable GlBuffer buffer, long offset, long size, long data) {
        if (buffer == null || size <= 0 || data == 0) return;
        if (offset < 0 || offset + size > buffer.size) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        write(buffer, offset, size, data);
    }

    public static void nglBufferSubData(int target, long offset, long size, long data) {
        subData(boundOrError(target), offset, size, data);
    }

    public static void nglNamedBufferSubData(int name, long offset, long size, long data) {
        subData(namedOrError(name), offset, size, data);
    }

    private static void storage(@Nullable GlBuffer buffer, long size, long data, int flags) {
        if (buffer == null) return;
        release(buffer);
        boolean host = Vk.unifiedMemory || (flags & (GL30C.GL_MAP_READ_BIT | GL30C.GL_MAP_WRITE_BIT)) != 0;
        attach(buffer, size, host, (flags & GL30C.GL_MAP_READ_BIT) != 0);
        buffer.size = size;
        buffer.immutable = true;
        buffer.usage = GL15C.GL_DYNAMIC_DRAW;
        if (data != 0) write(buffer, 0, size, data);
    }

    public static void nglBufferStorage(int target, long size, long data, int flags) {
        storage(boundOrError(target), size, data, flags);
    }

    public static void nglNamedBufferStorage(int name, long size, long data, int flags) {
        storage(namedOrError(name), size, data, flags);
    }

    private static void getSubData(@Nullable GlBuffer buffer, long offset, long size, long data) {
        if (buffer == null || size <= 0 || offset < 0 || offset + size > buffer.size) return;
        memCopy(readable(buffer) + offset, data, size);
    }

    public static void nglGetBufferSubData(int target, long offset, long size, long data) {
        getSubData(boundOrError(target), offset, size, data);
    }

    public static void nglGetNamedBufferSubData(int name, long offset, long size, long data) {
        getSubData(namedOrError(name), offset, size, data);
    }

    private static void waitForWrites(GlBuffer buffer) {
        // the backend's own barriers don't include the CPU, but the layer ends every submission that it records to with one that does
        if (buffer.shared) Passes.transfer();
        long last = buffer.shared ? Frames.serial() : Math.max(buffer.gpuWritten, buffer.uploadSerial);
        if (last > 0) Frames.finish(last);
    }

    public static void glCopyBufferSubData(int read, int write, long readOffset, long writeOffset, long size) {
        copy(boundOrError(read), boundOrError(write), readOffset, writeOffset, size);
    }

    public static void glCopyNamedBufferSubData(int read, int write, long readOffset, long writeOffset, long size) {
        copy(namedOrError(read), namedOrError(write), readOffset, writeOffset, size);
    }

    private static void copy(@Nullable GlBuffer source, @Nullable GlBuffer target, long readOffset, long writeOffset, long size) {
        if (source == null || target == null || size <= 0) return;
        if (readOffset < 0 || writeOffset < 0 || readOffset + size > source.size || writeOffset + size > target.size) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        copy(source.vkBuffer, source.offset + readOffset, source, target, writeOffset, size);
    }

    /**
     * Fills a range with a repeated texel, which Vulkan does for four bytes at a time.
     */
    private static void clear(@Nullable GlBuffer buffer, int internalFormat, long offset, long size, int format, int type, long data) {
        PixelFormats.Format texel = PixelFormats.of(internalFormat);
        if (buffer == null || size <= 0) return;
        if (texel == null || texel.texelBits() == 0) {
            GlState.fail(GL11C.GL_INVALID_ENUM);
            return;
        }
        if (offset < 0 || offset + size > buffer.size) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return;
        }
        int bytes = texel.texelBits() / 8, order = PixelFormats.clientOrder(format);
        int from = data == 0 ? 0 : PixelFormats.pixelSize(order, type);
        boolean same = data == 0 || from == bytes, uniform = true;
        for (int i = 4; same && data != 0 && i < bytes; i += 4) uniform &= memGetInt(data + i) == memGetInt(data);
        if (same && uniform && (offset & 3) == 0 && (size & 3) == 0 && (data == 0 || bytes >= 4)) {
            VkCommandBuffer cmd = Passes.transfer();
            VK12.vkCmdFillBuffer(cmd, buffer.vkBuffer, buffer.offset + offset, size, data == 0 ? 0 : memGetInt(data));
            buffer.lastUsed = buffer.gpuWritten = Frames.serial();
            return;
        }
        if (!same) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return;
        }
        long pattern = nmemAlloc(size);
        for (long i = 0; i < size; i += bytes) memCopy(data, pattern + i, Math.min(bytes, size - i));
        write(buffer, offset, size, pattern);
        nmemFree(pattern);
    }

    public static void nglClearBufferData(int target, int internalFormat, int format, int type, long data) {
        GlBuffer buffer = boundOrError(target);
        clear(buffer, internalFormat, 0, buffer == null ? 0 : buffer.size, format, type, data);
    }

    public static void nglClearBufferSubData(int target, int internalFormat, long offset, long size, int format, int type, long data) {
        clear(boundOrError(target), internalFormat, offset, size, format, type, data);
    }

    public static void nglClearNamedBufferData(int name, int internalFormat, int format, int type, long data) {
        GlBuffer buffer = namedOrError(name);
        clear(buffer, internalFormat, 0, buffer == null ? 0 : buffer.size, format, type, data);
    }

    public static void nglClearNamedBufferSubData(int name, int internalFormat, long offset, long size, int format, int type, long data) {
        clear(namedOrError(name), internalFormat, offset, size, format, type, data);
    }

    public static void nglBindBuffersBase(int target, int first, int count, long names) {
        for (int i = 0; i < count; i++) glBindBufferBase(target, first + i, names == 0 ? 0 : memGetInt(names + i * 4L));
    }

    public static void nglBindBuffersRange(int target, int first, int count, long names, long offsets, long sizes) {
        for (int i = 0; i < count; i++) {
            if (names == 0) glBindBufferBase(target, first + i, 0);
            else glBindBufferRange(target, first + i, memGetInt(names + i * 4L), memGetAddress(offsets + i * 8L), memGetAddress(sizes + i * 8L));
        }
    }

    private static long mapAll(@Nullable GlBuffer buffer, int access) {
        if (buffer == null) return 0;
        int bits = switch (access) {
            case GL15C.GL_READ_ONLY -> GL30C.GL_MAP_READ_BIT;
            case GL15C.GL_WRITE_ONLY -> GL30C.GL_MAP_WRITE_BIT;
            default -> GL30C.GL_MAP_READ_BIT | GL30C.GL_MAP_WRITE_BIT;
        };
        return map(buffer, 0, buffer.size, bits);
    }

    public static long nglMapBuffer(int target, int access) {
        return mapAll(boundOrError(target), access);
    }

    public static long nglMapNamedBuffer(int name, int access) {
        return mapAll(namedOrError(name), access);
    }

    private static long mapRange(@Nullable GlBuffer buffer, long offset, long length, int access) {
        if (buffer == null) return 0;
        if (offset < 0 || length <= 0 || offset + length > buffer.size) {
            GlState.fail(GL11C.GL_INVALID_VALUE);
            return 0;
        }
        return map(buffer, offset, length, access);
    }

    public static long nglMapBufferRange(int target, long offset, long length, int access) {
        return mapRange(boundOrError(target), offset, length, access);
    }

    public static long nglMapNamedBufferRange(int name, long offset, long length, int access) {
        return mapRange(namedOrError(name), offset, length, access);
    }

    private static long map(GlBuffer buffer, long offset, long length, int access) {
        if (buffer.mapLength != 0 || (buffer.shared && buffer.mapped == 0)) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return 0;
        }
        boolean read = (access & GL30C.GL_MAP_READ_BIT) != 0;
        if ((access & GL30C.GL_MAP_INVALIDATE_BUFFER_BIT) != 0 && !buffer.immutable && (buffer.mapped == 0 || busy(buffer))) {
            long size = buffer.size;
            release(buffer);
            attach(buffer, size, true, false);
        }
        buffer.mapOffset = offset;
        buffer.mapLength = length;
        buffer.mapAccess = access;
        makeHostVisible(buffer, read);
        if (read) waitForWrites(buffer);
        boolean direct = (access & (GL30C.GL_MAP_UNSYNCHRONIZED_BIT | GL44C.GL_MAP_PERSISTENT_BIT)) != 0
                || (access & GL30C.GL_MAP_WRITE_BIT) == 0 || !busy(buffer);
        if (direct) return buffer.mapped + offset;
        buffer.clientMap = nmemAlloc(length);
        if ((access & GL30C.GL_MAP_INVALIDATE_RANGE_BIT) == 0) memCopy(buffer.mapped + offset, buffer.clientMap, length);
        return buffer.clientMap;
    }

    private static void flushRange(@Nullable GlBuffer buffer, long offset, long length) {
        if (buffer != null && buffer.clientMap != 0) write(buffer, buffer.mapOffset + offset, length, buffer.clientMap + offset);
    }

    public static void glFlushMappedBufferRange(int target, long offset, long length) {
        flushRange(boundOrError(target), offset, length);
    }

    public static void glFlushMappedNamedBufferRange(int name, long offset, long length) {
        flushRange(namedOrError(name), offset, length);
    }

    private static boolean unmap(@Nullable GlBuffer buffer) {
        if (buffer == null) return false;
        if (buffer.mapLength == 0) {
            GlState.fail(GL11C.GL_INVALID_OPERATION);
            return false;
        }
        if (buffer.clientMap != 0 && (buffer.mapAccess & GL30C.GL_MAP_WRITE_BIT) != 0 && (buffer.mapAccess & GL30C.GL_MAP_FLUSH_EXPLICIT_BIT) == 0) {
            write(buffer, buffer.mapOffset, buffer.mapLength, buffer.clientMap);
        }
        freeClientMap(buffer);
        return true;
    }

    public static boolean glUnmapBuffer(int target) {
        return unmap(boundOrError(target));
    }

    public static boolean glUnmapNamedBuffer(int name) {
        return unmap(namedOrError(name));
    }

    private static void freeClientMap(GlBuffer buffer) {
        if (buffer.clientMap != 0) nmemFree(buffer.clientMap);
        buffer.clientMap = 0;
        buffer.mapLength = 0;
    }

    public static void glInvalidateBufferData(int name) {
    }

    public static void glInvalidateBufferSubData(int name, long offset, long length) {
    }

    private static long parameter(GlBuffer buffer, int name) {
        return switch (name) {
            case GL15C.GL_BUFFER_SIZE -> buffer.size;
            case GL15C.GL_BUFFER_USAGE -> buffer.usage;
            case GL15C.GL_BUFFER_MAPPED -> buffer.mapLength != 0 ? 1 : 0;
            case GL15C.GL_BUFFER_ACCESS -> GL15C.GL_READ_WRITE;
            case GL30C.GL_BUFFER_ACCESS_FLAGS -> buffer.mapAccess;
            case GL30C.GL_BUFFER_MAP_OFFSET -> buffer.mapOffset;
            case GL30C.GL_BUFFER_MAP_LENGTH -> buffer.mapLength;
            case GL44C.GL_BUFFER_IMMUTABLE_STORAGE -> buffer.immutable ? 1 : 0;
            default -> 0;
        };
    }

    private static void intParameter(@Nullable GlBuffer buffer, int name, long out) {
        if (buffer != null) memPutInt(out, (int) parameter(buffer, name));
    }

    public static void nglGetBufferParameteriv(int target, int name, long out) {
        intParameter(boundOrError(target), name, out);
    }

    public static void nglGetNamedBufferParameteriv(int buffer, int name, long out) {
        intParameter(namedOrError(buffer), name, out);
    }

    private static void longParameter(@Nullable GlBuffer buffer, int name, long out) {
        if (buffer != null) memPutLong(out, parameter(buffer, name));
    }

    public static void nglGetBufferParameteri64v(int target, int name, long out) {
        longParameter(boundOrError(target), name, out);
    }

    public static void nglGetNamedBufferParameteri64v(int buffer, int name, long out) {
        longParameter(namedOrError(buffer), name, out);
    }

    private static void pointer(@Nullable GlBuffer buffer, long out) {
        if (buffer == null) return;
        long address = buffer.mapLength == 0 ? 0 : buffer.clientMap != 0 ? buffer.clientMap : buffer.mapped + buffer.mapOffset;
        memPutAddress(out, address);
    }

    public static void nglGetBufferPointerv(int target, int name, long out) {
        pointer(boundOrError(target), out);
    }

    public static void nglGetNamedBufferPointerv(int buffer, int name, long out) {
        pointer(namedOrError(buffer), out);
    }

    /**
     * Address the CPU can read the current contents from; waits for the GPU only when it wrote them.
     */
    static long readable(GlBuffer buffer) {
        if (buffer.shared && buffer.mapped == 0) {
            Memory.createBuffer(buffer.size, true, true);
            long target = Memory.handle, allocation = Memory.allocation, address = Memory.mapped;
            VkCommandBuffer cmd = Passes.transfer();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                VkBufferCopy.Buffer region = VkBufferCopy.malloc(1, stack);
                region.srcOffset(0).dstOffset(0).size(buffer.size);
                VK12.vkCmdCopyBuffer(cmd, buffer.vkBuffer, target, region);
            }
            Frames.finish(Frames.serial());
            // deferred, so the caller can still read it
            Memory.destroyBuffer(target, allocation);
            return address;
        }
        waitForWrites(buffer);
        makeHostVisible(buffer, true);
        return buffer.mapped;
    }
}
