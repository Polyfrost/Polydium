package org.polyfrost.polydium.vulkan.compat

import java.util.OptionalLong

interface GpuQueryPool : AutoCloseable {
    fun size(): Int

    fun getValue(index: Int): OptionalLong

    fun getValues(index: Int, count: Int): Array<OptionalLong>

    override fun close()
}
