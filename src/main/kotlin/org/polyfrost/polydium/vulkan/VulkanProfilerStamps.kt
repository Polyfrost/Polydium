package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast

import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.client.perf.gpuprofile.GpuStamps

class VulkanProfilerStamps(size: Int) : GpuStamps {
    private val device = VulkanDevice.current()

    private val pools: Array<VulkanQueryPool?>
    private val nanosPerTick: Double
    private val validBits: Int

    init {
        validBits = GpuStamps.vulkanTimestampBits(device.vkDevice(), device.graphicsQueue().queueFamilyIndex)
        pools = arrayOfNulls<VulkanQueryPool>(GpuStamps.pools(size))

        try {
            for (i in pools.indices)
                pools[i] = device.createTimestampQueryPool(Math.min(GpuStamps.POOL_SIZE, size - i * GpuStamps.POOL_SIZE)).uncheckedCast<VulkanQueryPool>()
        } catch (error: Throwable) {
            close()
            throw error
        }

        nanosPerTick = device.getDeviceInfo().timestampPeriod.toDouble()
    }

    // the constructor fills every slot
    private fun pool(index: Int): VulkanQueryPool = pools[index].uncheckedCast()

    override fun write(query: Int, context: Any?) {
        VulkanSync.writeTimestamp(context.uncheckedCast<VkCommandBuffer>(), ALL_COMMANDS, pool(query / GpuStamps.POOL_SIZE).vkQueryPool(), query % GpuStamps.POOL_SIZE)
    }

    override fun accepts(context: Any?): Boolean = context is VkCommandBuffer

    override fun read(first: Int, count: Int, nanos: LongArray): Boolean = GpuStamps.readPools(first, count, nanos, validBits, nanosPerTick) { pool, query, n -> pool(pool).getValues(query, n) }

    override fun recycle(first: Int, count: Int) {
        var start = 0
        var chunk: Int
        while (start < count) {
            val query = first + start

            chunk = GpuStamps.chunk(query, count - start, GpuStamps.POOL_SIZE)
            VK12.vkResetQueryPool(device.vkDevice(), pool(query / GpuStamps.POOL_SIZE).vkQueryPool(), query % GpuStamps.POOL_SIZE, chunk)
            start += chunk
        }
    }

    override fun close() {
        for (pool in pools) {
            pool?.close()
        }
    }

    companion object {
        private const val ALL_COMMANDS = 0x10000L
    }
}
