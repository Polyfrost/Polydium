package org.polyfrost.polydium.client.perf

//? if >= 26.2 {
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.renderpearl.api.buffers.GpuBuffer
import java.nio.ByteBuffer
import java.util.function.BiConsumer
import java.util.function.IntFunction
import org.joml.Matrix4fc
import org.lwjgl.system.MemoryUtil

// On StagedVertexBuffer.Draw
interface InstancedDraw {
    fun `polydium$instanced`(): InstancedFrame.Batch? {
        throw UnsupportedOperationException()
    }

    fun `polydium$setInstanced`(first: InstancedFrame.Batch?) {
        throw UnsupportedOperationException()
    }
}

// The mobs one prepared feature frame draws from GPU meshes, grouped by vanilla draw and model. Everything here is reused,
// so a steady frame allocates nothing.
class InstancedFrame {
    class Batch {
        // both are only null while the batch is unused
        @JvmField internal var model: InstancedModel? = null

        @JvmField internal var pipeline: RenderPipeline? = null

        @JvmField internal var next: Batch? = null

        @JvmField internal var count = 0

        @JvmField internal var firstByte = 0

        @JvmField internal var instances = IntArray(16 * INSTANCE_INTS)

        internal fun add(color: Int, overlay: Int, light: Int, firstPart: Int) {
            val at = this.count++ * INSTANCE_INTS
            if (at == this.instances.size) {
                this.instances = this.instances.copyOf(at * 2)
            }
            this.instances[at] = color
            this.instances[at + 1] = overlay
            this.instances[at + 2] = light
            this.instances[at + 3] = firstPart
        }
    }

    private val batches = ArrayList<Batch>()
    private var batchCount = 0
    private var instanceCount = 0
    private var partCount = 0

    // both are only null once the frame is closed
    private var matrices: ByteBuffer? = MemoryUtil.memAlloc(MIN_BUFFER_BYTES)
    private var instances: ByteBuffer? = MemoryUtil.memAlloc(MIN_BUFFER_BYTES)

    @JvmField internal var matrixBuffer: GpuBuffer? = null

    @JvmField internal var instanceBuffer: GpuBuffer? = null

    val isEmpty: Boolean get() = this.batchCount == 0

    fun add(draw: InstancedDraw, model: InstancedModel, pipeline: RenderPipeline, pose: Matrix4fc, light: Int, overlay: Int, color: Int) {
        var last: Batch? = null
        var batch = draw.`polydium$instanced`()
        while (batch != null && batch.model !== model) {
            last = batch
            batch = batch.next
        }
        if (batch == null) {
            batch = this.nextBatch()
            batch.model = model
            batch.pipeline = pipeline
            if (last == null) {
                draw.`polydium$setInstanced`(batch)
            } else {
                last.next = batch
            }
        }
        val bytes = (this.partCount + model.slotCount()) * InstancedModel.MATRIX_BYTES
        var matrices = open(this.matrices)
        if (bytes > matrices.capacity()) {
            matrices = MemoryUtil.memRealloc(matrices, bufferSize(bytes))
            this.matrices = matrices
        }
        model.writeMatrices(pose, MemoryUtil.memAddress0(matrices) + this.partCount.toLong() * InstancedModel.MATRIX_BYTES)
        // ARGB to the RGBA bytes the vertex format wants
        batch.add((color and 0xFF00FF00.toInt()) or ((color and 0xFF) shl 16) or ((color ushr 16) and 0xFF), overlay, light, this.partCount)
        this.partCount += model.slotCount()
        this.instanceCount++
    }

    private fun nextBatch(): Batch {
        if (this.batchCount == this.batches.size) {
            this.batches.add(Batch())
        }
        return this.batches[this.batchCount++]
    }

    // Outside render passes only
    internal fun upload(buffers: IntFunction<GpuBuffer>, writer: BiConsumer<GpuBuffer, ByteBuffer>) {
        val packed = this.packInstances()
        val matrixBuffer = buffers.apply(bufferSize(this.matrixBytes().remaining()))
        this.matrixBuffer = matrixBuffer
        writer.accept(matrixBuffer, this.matrixBytes())
        val instanceBuffer = buffers.apply(bufferSize(packed.remaining()))
        this.instanceBuffer = instanceBuffer
        writer.accept(instanceBuffer, packed)
    }

    internal fun matrixBytes(): ByteBuffer = open(this.matrices).clear().limit(this.partCount * InstancedModel.MATRIX_BYTES)

    internal fun packInstances(): ByteBuffer {
        val bytes = this.instanceCount * InstancedPipelines.INSTANCE_BYTES
        var instances = open(this.instances)
        if (bytes > instances.capacity()) {
            instances = MemoryUtil.memRealloc(instances, bufferSize(bytes))
            this.instances = instances
        }
        instances.clear()
        for (i in 0 until this.batchCount) {
            val batch = this.batches[i]
            batch.firstByte = instances.position()
            for (at in 0 until batch.count * INSTANCE_INTS) {
                instances.putInt(batch.instances[at])
            }
        }
        return instances.flip()
    }

    fun clear() {
        for (i in 0 until this.batchCount) {
            val batch = this.batches[i]
            batch.model = null
            batch.pipeline = null
            batch.next = null
            batch.count = 0
        }
        this.batchCount = 0
        this.instanceCount = 0
        this.partCount = 0
        this.matrixBuffer = null
        this.instanceBuffer = null
    }

    // Not usable afterwards. The GPU buffers belong to the pool.
    internal fun close() {
        this.clear()
        MemoryUtil.memFree(this.matrices)
        MemoryUtil.memFree(this.instances)
        this.matrices = null
        this.instances = null
    }

    private fun open(buffer: ByteBuffer?): ByteBuffer = checkNotNull(buffer) { "The frame is closed" }

    companion object {
        internal const val MIN_BUFFER_BYTES = 1 shl 16
        private const val INSTANCE_INTS = InstancedPipelines.INSTANCE_BYTES / 4

        internal fun bufferSize(bytes: Int): Int = maxOf(MIN_BUFFER_BYTES, if (bytes <= 1) 1 else Integer.highestOneBit(bytes - 1) shl 1)
    }
}
//?}
