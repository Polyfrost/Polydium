package org.polyfrost.polydium.compat

import com.llamalad7.mixinextras.injector.wrapoperation.Operation
import org.lwjgl.opengl.GL11C
import org.lwjgl.opengl.GL20C
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.Platform

/**
 * Hands draw buffer lists to the driver from a zero-padded native block instead of a Java array.
 *
 * AMD's Windows OpenGL driver (26.11.2) reads past the end of the list given to glNamedFramebufferDrawBuffers:
 * 40 bytes for a 5-entry (20-byte) list. For a Java array, LWJGL passes a malloc'd copy of exactly the list's size,
 * so the over-read faults whenever that copy is the last block before an unmapped page. Iris 1.12 sets draw buffers
 * on every pipeline bind, which makes that a crash within an hour of play. With the padding, the over-read stays
 * inside this block and reads GL_NONE.
 */
object PaddedDrawBuffers {
    private const val CAPACITY = 64
    private const val MAX_ENTRIES = 16
    private val single = IntArray(1)
    private var address = 0L

    /**
     * Copies [buffers] into the padded block. Render thread only.
     *
     * @return the block's address, or 0 if the driver is not affected or the list is too long to pad, in which case pass
     * the array as is
     */
    @JvmStatic
    fun fill(buffers: IntArray): Long = if (Driver.OVER_READS) pad(buffers) else 0L

    internal fun pad(buffers: IntArray): Long {
        if (buffers.size > MAX_ENTRIES) return 0L
        if (address == 0L) address = MemoryUtil.nmemCallocChecked(CAPACITY.toLong(), Int.SIZE_BYTES.toLong())

        for (i in buffers.indices) MemoryUtil.memPutInt(address + i.toLong() * Int.SIZE_BYTES, buffers[i])
        MemoryUtil.memSet(address + buffers.size.toLong() * Int.SIZE_BYTES, 0, (CAPACITY - buffers.size).toLong() * Int.SIZE_BYTES)
        return address
    }

    /** Runs `glDrawBuffers` with the padded list. Render thread only. */
    @JvmStatic
    fun drawBuffers(buffers: IntArray, original: Operation<Void>) {
        val padded = fill(buffers)
        if (padded == 0L) original.call(buffers) else GL20C.nglDrawBuffers(buffers.size, padded)
    }

    /** Runs `glDrawBuffers` with a padded list of one. Render thread only. */
    @JvmStatic
    fun drawBuffer(buffer: Int, original: Operation<Void>) {
        if (Driver.OVER_READS) {
            single[0] = buffer
            GL20C.nglDrawBuffers(1, pad(single))
        } else {
            original.call(buffer)
        }
    }

    private object Driver {
        @JvmField
        val OVER_READS = Platform.get() == Platform.WINDOWS && GL11C.glGetString(GL11C.GL_VENDOR) == "ATI Technologies Inc."
    }
}
