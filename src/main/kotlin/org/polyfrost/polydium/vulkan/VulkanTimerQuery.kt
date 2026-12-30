package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.systems.GpuQuery
import org.lwjgl.vulkan.VkCommandBuffer
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.client.perf.gpuprofile.GpuStamps
import java.util.OptionalLong

class VulkanTimerQuery(private val device: VulkanDevice) : GpuQuery {
    private var pool: VulkanQueryPool? = if (device.timestampValidBits() == 0) null else VulkanQueryPool(device, 2)

    fun write(commandBuffer: VkCommandBuffer, index: Int) {
        val pool = this.pool ?: return

        VulkanSync.writeTimestamp(commandBuffer, ALL_COMMANDS, pool.vkQueryPool(), index)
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

    companion object {
        private const val ALL_COMMANDS = 0x10000L
    }
}
