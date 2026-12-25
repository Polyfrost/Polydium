package org.polyfrost.polydium.vulkan.compat

import org.polyfrost.polydium.vulkan.compat.GpuFormat

@JvmRecord data class DeviceLimits(val maxAnisotropy: Int, val minUniformOffsetAlignment: Int, val maxTextureSize: Int, val maxMemoryAllocationSize: Long, val maxMultiDrawDirectInterleavedDrawCount: Int, val maxColorAttachments: Int) {
    fun maxTextureSizeForFormat(format: GpuFormat): Int = Integer.highestOneBit(Math.min(this.maxTextureSize, Math.sqrt(this.maxMemoryAllocationSize.toDouble() / format.blockSize()).toInt()))
}
