package org.polyfrost.polydium.client.perf

import java.util.Locale
import org.lwjgl.opengl.GL15C
import org.lwjgl.opengl.GL40C
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.Platform
import org.slf4j.Logger
import org.slf4j.LoggerFactory
//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import com.mojang.renderpearl.api.device.DeviceType
import com.mojang.renderpearl.backend.opengl.GlBuffer
import com.mojang.renderpearl.backend.opengl.GlStateManager
import it.unimi.dsi.fastutil.objects.ReferenceArrayList
//?} else {
/*import java.util.Objects
import org.lwjgl.opengl.GL
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL43C
import org.lwjgl.opengl.GLCapabilities
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfileFlag
import org.polyfrost.polydium.client.perf.gpuprofile.GpuProfiler
*///?}

object SodiumGlIndirect {
    const val COMMAND_SIZE = 20
    private const val RING_SIZE = 4L shl 20

    // Apple's OpenGL has no MDI. Layers that add it, like gla, split the render pass on every indirect draw.
    private val LAYERED_MDI = Platform.get() == Platform.MACOSX
    private val LOGGER = LoggerFactory.getLogger("polydium/perf")

    private var supported = -1
    private var offset = 0L
    private var scratch = 0L
    private var scratchSize = 0L

    @JvmStatic fun allowsMultiDrawIndirect(multiDrawIndirect: Boolean, nonZeroFirstInstance: Boolean, vendor: String): Boolean = multiDrawIndirect && nonZeroFirstInstance && !isIntel(vendor)

    // Batched multidraw beat MDI on every Intel GPU tested (iGPUs and Arc A770) on both backends.
    @JvmStatic internal fun isIntel(vendor: String): Boolean = vendor.lowercase(Locale.ROOT).contains("intel")

    //? if >= 26.2 {
    private const val PREPARED_GROUP_SIZE = 512L shl 10
    private const val REPORT_AFTER = 1000

    @JvmField var batchDrawing = false

    @JvmField var irisTessellation = false

    private var persistent = -1
    private var deviceCopy = -1
    private var ring: GpuBuffer? = null
    private val pending = ReferenceArrayList<Batch>()
    private var generationCounter = 0L
    private val generation = LongArray(2)
    private val preparedStart = longArrayOf(-1L, -1L)
    private val preparedEnd = LongArray(2)
    private var prepares = 0
    private var preparedDraws = 0L
    private var uploadedDraws = 0L

    interface Batch {
        fun `polydium$commands`(): Long

        fun `polydium$commandBytes`(): Int

        fun `polydium$prepared`(commands: GpuBufferSlice, generation: Long)
    }

    @JvmStatic private fun context(): Int = if (IrisShaders.shadowPass()) 1 else 0

    @JvmStatic fun generation(): Long = generation[context()]

    @JvmStatic private fun persistent(): Boolean {
        if (persistent < 0) {
            persistent = if (RenderSystem.getDevice().deviceInfo.features().persistentMapping()) 1 else 0
        }

        return persistent == 1
    }

    @JvmStatic private fun deviceCopy(): Boolean {
        if (deviceCopy < 0) {
            val info = RenderSystem.getDevice().deviceInfo
            deviceCopy = if (copiesToDevice(info.type(), info.name())) 1 else 0
        }

        return deviceCopy == 1
    }

    @JvmStatic internal fun copiesToDevice(type: DeviceType, renderer: String): Boolean = (type == DeviceType.DISCRETE || type == DeviceType.OTHER) && !renderer.startsWith("Mesa Intel")

    @JvmStatic fun canPrepare(): Boolean = supported()

    @JvmStatic fun beginPrepare() {
        val context = context()
        generation[context] = ++generationCounter
        pending.clear()
        preparedStart[context] = -1L
        if (prepares < REPORT_AFTER && ++prepares == REPORT_AFTER) {
            LOGGER.info("Sodium GL indirect terrain: {} path, {} of {} draws prepared",
                if (persistent()) if (deviceCopy()) "device copy" else "mapped" else "buffer sub-data", preparedDraws, preparedDraws + uploadedDraws)
        }
    }

    @JvmStatic fun countDraw(prepared: Boolean) {
        if (prepares < REPORT_AFTER) {
            if (prepared) {
                preparedDraws++
            } else {
                uploadedDraws++
            }
        }
    }

    @JvmStatic fun queue(batch: Batch) {
        if (batch.`polydium$commands`() != 0L) {
            pending.add(batch)
        }
    }

    @JvmStatic fun flushPrepared() {
        val count = pending.size
        if (count == 0) {
            return
        }

        try {
            if (persistent()) {
                prepareTransient(count, deviceCopy())
            } else {
                uploadToRing(count)
            }
        } finally {
            pending.clear()
        }
    }

    @JvmStatic private fun uploadToRing(count: Int) {
        var total = 0L
        for (i in 0 until count) {
            total += pending[i].`polydium$commandBytes`()
        }

        if (total > scratchSize) {
            scratch = MemoryUtil.nmemRealloc(scratch, total)
            scratchSize = total
        }

        var written = 0L
        for (i in 0 until count) {
            val batch = pending[i]
            val bytes = batch.`polydium$commandBytes`()
            MemoryUtil.memCopy(batch.`polydium$commands`(), scratch + written, bytes.toLong())
            written += bytes
        }

        val target = ringUpload(scratch, Math.toIntExact(total))
        val context = context()
        preparedStart[context] = target.offset()
        preparedEnd[context] = target.offset() + total
        written = 0L
        for (i in 0 until count) {
            val batch = pending[i]
            val bytes = batch.`polydium$commandBytes`()
            batch.`polydium$prepared`(target.slice(written, bytes.toLong()), generation[context])
            written += bytes
        }
    }

    @JvmStatic private fun prepareTransient(count: Int, copy: Boolean) {
        val encoder = RenderSystem.getDevice().createCommandEncoder()
        val memory = encoder.transientMemory()
        val prepared = generation[context()]
        var start = 0
        while (start < count) {
            var total = pending[start].`polydium$commandBytes`().toLong()
            var end = start + 1
            while (end < count && total + pending[end].`polydium$commandBytes`() <= PREPARED_GROUP_SIZE) {
                total += pending[end].`polydium$commandBytes`()
                end++
            }

            val source: GpuBufferSlice
            val target: GpuBufferSlice
            val view = if (copy) memory.allocateStaging(total, 4L, GpuBuffer.USAGE_COPY_SRC) else memory.allocateGpuMapped(total, 4L, GpuBuffer.USAGE_INDIRECT_PARAMETERS)
            try {
                source = view.slice()
                target = if (copy) memory.allocateGpu(total, 4L, GpuBuffer.USAGE_INDIRECT_PARAMETERS or GpuBuffer.USAGE_COPY_DST) else source
                val dst = MemoryUtil.memAddress(view.data())
                var written = 0L
                for (i in start until end) {
                    val batch = pending[i]
                    val bytes = batch.`polydium$commandBytes`()
                    MemoryUtil.memCopy(batch.`polydium$commands`(), dst + written, bytes.toLong())
                    batch.`polydium$prepared`(target.slice(written, bytes.toLong()), prepared)
                    written += bytes
                }
            } finally {
                view.close()
            }

            if (copy) {
                encoder.copyToBuffer(source, target)
            }
            start = end
        }
    }

    @JvmStatic fun supported(): Boolean {
        if (supported < 0) {
            supported = if (!LAYERED_MDI && vanillaAllowsMultiDrawIndirect()) 1 else 0
        }

        return supported == 1
    }

    @JvmStatic fun vanillaAllowsMultiDrawIndirect(): Boolean {
        val info = RenderSystem.getDevice().deviceInfo
        val features = info.features()
        //? if >= 26.3 {
        return allowsMultiDrawIndirect(features.multiDrawIndirect(), features.nonZeroFirstInstance(), info.vendorName())
            && info.limits().maxDrawIndirectDrawCount() > 0 && !info.hintsAndWorkarounds().multiDrawIndirectHasKnownIssues()
        //?} else {
        /*return allowsMultiDrawIndirect(features.multiDrawIndirect(), features.nonZeroFirstInstance(), info.vendorName())
        *///?}
    }

    @JvmStatic fun upload(commands: Long, bytes: Int): GpuBufferSlice {
        if (persistent()) {
            return RenderSystem.getDevice().createCommandEncoder().transientMemory()
                .uploadGpu(MemoryUtil.memByteBuffer(commands, bytes), 4L, GpuBuffer.USAGE_INDIRECT_PARAMETERS)
        }

        return ringUpload(commands, bytes)
    }

    @JvmStatic private fun ringUpload(commands: Long, bytes: Int): GpuBufferSlice {
        var ring = this.ring
        if (ring == null || ring.size() < bytes) {
            ring?.close()

            ring = RenderSystem.getDevice().createBuffer({ "Polydium Sodium indirect commands" },
                GpuBuffer.USAGE_INDIRECT_PARAMETERS or GpuBuffer.USAGE_COPY_DST, Math.max(RING_SIZE, bytes.toLong()))
            this.ring = ring
            offset = 0L
        }

        if (offset + bytes > ring.size()) {
            offset = 0L
        }

        for (context in 0 until 2) {
            if (preparedStart[context] >= 0 && offset < preparedEnd[context] && offset + bytes > preparedStart[context]) {
                generation[context] = ++generationCounter
                preparedStart[context] = -1L
            }
        }

        //? if >= 26.4 {
        GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, ring.uncheckedCast<GlBuffer>().handle())
        //?} else
        //GlStateManager._glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, (ring as GlBuffer).handle())
        GL15C.nglBufferSubData(GL40C.GL_DRAW_INDIRECT_BUFFER, offset, bytes.toLong(), commands)
        val slice = ring.slice(offset, bytes.toLong())
        offset += bytes
        return slice
    }
    //?} else {
    /*private var ring = 0
    private var ringSize = 0L

    @JvmStatic fun supported(): Boolean {
        if (supported < 0) {
            val caps = GL.getCapabilities()
            supported = if (!LAYERED_MDI && allowsMultiDrawIndirect(caps.OpenGL43 || caps.GL_ARB_multi_draw_indirect, caps.OpenGL42 || caps.GL_ARB_base_instance,
                    Objects.toString(GL11C.glGetString(GL11C.GL_VENDOR), ""))) 1 else 0
            LOGGER.info("Sodium GL indirect terrain: {}", if (supported == 1) "enabled" else "unsupported on this driver")
        }

        return supported == 1
    }

    @JvmStatic fun multiDrawElementsIndirect(mode: Int, indexType: Int, indexStride: Int, pointers: Long, counts: Long, baseVertices: Long, size: Int) {
        val bytes = size * COMMAND_SIZE
        if (bytes > scratchSize) {
            scratch = MemoryUtil.nmemRealloc(scratch, bytes.toLong())
            scratchSize = bytes.toLong()
        }

        val shift = Integer.numberOfTrailingZeros(indexStride)
        for (i in 0 until size) {
            val command = scratch + i.toLong() * COMMAND_SIZE
            MemoryUtil.memPutInt(command, MemoryUtil.memGetInt(counts + (i.toLong() shl 2)))
            MemoryUtil.memPutInt(command + 4, 1)
            MemoryUtil.memPutInt(command + 8, (MemoryUtil.memGetAddress(pointers + (i.toLong() shl 3)) ushr shift).toInt())
            MemoryUtil.memPutInt(command + 12, MemoryUtil.memGetInt(baseVertices + (i.toLong() shl 2)))
            MemoryUtil.memPutInt(command + 16, 0)
        }

        if (ring == 0) {
            ring = GL15C.glGenBuffers()
        }
        GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, ring)
        if (ringSize == 0L || offset + bytes > ringSize) {
            ringSize = Math.max(Math.max(ringSize, RING_SIZE), bytes.toLong())
            GL15C.nglBufferData(GL40C.GL_DRAW_INDIRECT_BUFFER, ringSize, 0L, GL15C.GL_STREAM_DRAW)
            offset = 0L
        }

        GL15C.nglBufferSubData(GL40C.GL_DRAW_INDIRECT_BUFFER, offset, bytes.toLong(), scratch)
        val profiled = GpuProfileFlag.ENABLED && GpuProfiler.recording
        if (profiled)
            GpuProfiler.beginDraw(null, size)
        GL43C.nglMultiDrawElementsIndirect(mode, indexType, offset, size, 0)
        if (profiled)
            GpuProfiler.end(null)
        GL15C.glBindBuffer(GL40C.GL_DRAW_INDIRECT_BUFFER, 0)
        offset += bytes
    }
    *///?}
}
