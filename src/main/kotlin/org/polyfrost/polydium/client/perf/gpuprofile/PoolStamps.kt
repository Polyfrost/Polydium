package org.polyfrost.polydium.client.perf.gpuprofile

//? if >= 26.2 {
import com.mojang.blaze3d.systems.RenderSystem
import com.mojang.renderpearl.api.commands.CommandEncoder
import com.mojang.renderpearl.api.commands.RenderPass
import com.mojang.renderpearl.api.device.GpuDevice
import com.mojang.renderpearl.backend.vulkan.VulkanDevice
import com.mojang.renderpearl.backend.vulkan.VulkanQueryPool
//? if >= 26.3 {
import com.mojang.renderpearl.api.commands.GpuQueryPool
//?} else
/*import com.mojang.blaze3d.systems.GpuQueryPool*/
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkCommandBuffer
import org.polyfrost.polydium.client.perf.VulkanDeferral
import org.polyfrost.polydium.client.perf.VulkanSync
import org.polyfrost.polydium.client.perf.uncheckedCast

internal class PoolStamps internal constructor(size: Int) : GpuStamps {
    private val pools: Array<GpuQueryPool?>
    private val vkPools: LongArray
    private val nanosPerTick: Double
    private val validBits: Int
    private val encoder: CommandEncoder
    private val deferral: VulkanDeferral.Host?

    init {
        val device = RenderSystem.getDevice()

        pools = arrayOfNulls<GpuQueryPool>(GpuStamps.pools(size))
        vkPools = LongArray(pools.size)

        try {
            for (i in pools.indices)
                pools[i] = device.createTimestampQueryPool(Math.min(GpuStamps.POOL_SIZE, size - i * GpuStamps.POOL_SIZE))

            val vulkan = pools[0] as? VulkanQueryPool
            if (vulkan != null) {
                val backend = vulkan.device
                val backendEncoder: Any = backend.createCommandEncoder()

                deferral = backendEncoder as? VulkanDeferral.Host
                validBits = GpuStamps.vulkanTimestampBits(backend.vkDevice(), backend.graphicsQueue().queueFamilyIndex())
            } else {
                deferral = null
                validBits = 64
            }
        } catch (error: Throwable) {
            close()
            throw error
        }

        nanosPerTick = device.deviceInfo.timestampPeriod().toDouble()
        encoder = device.createCommandEncoder()
    }

    // the constructor fills every slot
    private fun pool(index: Int): GpuQueryPool = pools[index].uncheckedCast()

    override fun settle(context: Any?) {
        if (context !is RenderPass && context !is VkCommandBuffer)
            deferral?.`polydium$endSuspendedPass`()
    }

    override fun write(query: Int, context: Any?) {
        val index = query / GpuStamps.POOL_SIZE
        val local = query % GpuStamps.POOL_SIZE
        val pool = pool(index)

        if (context is RenderPass)
            context.writeTimestamp(pool, local)
        else if (context is CommandEncoder)
            context.writeTimestamp(pool, local)
        else if (context is VkCommandBuffer)
            writeRaw(context, index, local)
        else
            encoder.writeTimestamp(pool, local)
    }

    private fun writeRaw(buffer: VkCommandBuffer, index: Int, query: Int) {
        var vkPool = vkPools[index]

        if (vkPool == 0L) {
            vkPool = pools[index].uncheckedCast<VulkanQueryPool>().vkQueryPool()
            vkPools[index] = vkPool
        }

        VK12.vkResetQueryPool(buffer.device, vkPool, query, 1)
        VulkanSync.writeTimestamp(buffer, ALL_COMMANDS, vkPool, query)
    }

    override fun read(first: Int, count: Int, nanos: LongArray): Boolean = GpuStamps.readPools(first, count, nanos, validBits, nanosPerTick) { pool, query, n -> pool(pool).getValues(query, n) }

    override fun close() {
        for (pool in pools) {
            pool?.close()
        }
    }

    companion object {
        private const val ALL_COMMANDS = 0x10000L
    }
}
//?}
