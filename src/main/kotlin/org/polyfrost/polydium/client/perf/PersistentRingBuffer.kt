package org.polyfrost.polydium.client.perf

//? if >= 1.21.8 {
import com.mojang.renderpearl.api.buffers.GpuBuffer
import net.minecraft.client.renderer.MappableRingBuffer

import java.nio.ByteBuffer

interface PersistentRingBuffer {
    fun `polydium$persistentData`(buffer: GpuBuffer): ByteBuffer?

    fun `polydium$releasePersistentViews`()
}

object PersistentRingBuffers {
    @JvmStatic fun persistentData(ring: MappableRingBuffer?, buffer: GpuBuffer): ByteBuffer? = if (ring is PersistentRingBuffer) ring.`polydium$persistentData`(buffer) else null

    @JvmStatic fun release(ring: MappableRingBuffer) {
        if (ring is PersistentRingBuffer) ring.`polydium$releasePersistentViews`()
    }
}
//?}
