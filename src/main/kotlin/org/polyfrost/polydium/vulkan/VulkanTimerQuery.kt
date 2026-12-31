package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.systems.GpuQuery
import org.polyfrost.polydium.client.perf.gpuprofile.GpuStamps
import java.util.OptionalLong

class VulkanTimerQuery(private val device: VulkanDevice) : GpuQuery {
    private var pool: VulkanQueryPool? = if (device.timestampValidBits() == 0) null else VulkanQueryPool(device, 2)

    fun write(encoder: VulkanCommandEncoder, index: Int) {
        encoder.writeTimestamp(this.pool ?: return, index)
    }

    override fun getValue(): OptionalLong {
        val pool = this.pool ?: return OptionalLong.empty()
        val nanos = LongArray(2)
        val ready = GpuStamps.readPools(0, 2, nanos, device.timestampValidBits(), device.getDeviceInfo().timestampPeriod.toDouble()) { _, query, count -> pool.getValues(query, count) }

        return if (ready) OptionalLong.of(nanos[1].coerceAtLeast(1L)) else OptionalLong.empty()
    }

    override fun close() {
        pool?.close()
        pool = null
    }
}
