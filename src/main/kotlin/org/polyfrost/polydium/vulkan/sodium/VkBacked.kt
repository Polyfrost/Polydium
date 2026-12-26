package org.polyfrost.polydium.vulkan.sodium

import com.mojang.renderpearl.api.buffers.GpuBuffer
import net.caffeinemc.mods.sodium.client.gl.buffer.GlBuffer
import org.polyfrost.polydium.client.perf.uncheckedCast

interface VkBacked {
    fun `polydium$gpu`(): GpuBuffer?

    fun `polydium$gpu`(buffer: GpuBuffer?)
}

// a Sodium buffer gets its GPU buffer before anything draws from it
internal fun gpu(buffer: GlBuffer): GpuBuffer = buffer.uncheckedCast<VkBacked>().`polydium$gpu`().uncheckedCast()
