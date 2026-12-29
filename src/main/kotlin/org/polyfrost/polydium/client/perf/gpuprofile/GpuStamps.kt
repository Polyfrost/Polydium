package org.polyfrost.polydium.client.perf.gpuprofile

import java.util.OptionalLong
//? if >= 1.21.11 {
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkQueueFamilyProperties

import java.nio.IntBuffer
//?}

interface GpuStamps {
    fun interface PoolReader {
        fun values(pool: Int, query: Int, count: Int): Array<OptionalLong>
    }

    /**
     * Records the commands that a write to this context would flush first. They can be sampled themselves, so they have to
     * be done before the caller picks its query.
     */
    fun settle(context: Any?) {
    }

    fun write(query: Int, context: Any?)

    fun accepts(context: Any?): Boolean = true

    fun read(first: Int, count: Int, nanos: LongArray): Boolean

    fun recycle(first: Int, count: Int) {
    }

    fun close()

    companion object {
        const val POOL_SIZE = 4096
        const val READ_CHUNK = 1024

        @JvmStatic fun pools(size: Int): Int = (size + POOL_SIZE - 1) / POOL_SIZE

        @JvmStatic fun chunk(query: Int, remaining: Int, limit: Int): Int = Math.min(Math.min(limit, remaining), POOL_SIZE - query % POOL_SIZE)

        @JvmStatic fun ticksSince(first: Long, ticks: Long, validBits: Int): Long {
            val unused = 64 - validBits

            return ((ticks - first) shl unused) shr unused
        }

        @JvmStatic fun readPools(first: Int, count: Int, nanos: LongArray, validBits: Int, nanosPerTick: Double, reader: PoolReader): Boolean {
            var origin = 0L

            var start = 0
            var chunk: Int
            while (start < count) {
                val query = first + start
                val values: Array<OptionalLong>

                chunk = chunk(query, count - start, READ_CHUNK)
                values = reader.values(query / POOL_SIZE, query % POOL_SIZE, chunk)

                for (i in 0 until chunk) {
                    if (values[i].isEmpty)
                        return false

                    if (start + i == 0)
                        origin = values[i].asLong

                    nanos[start + i] = Math.round(ticksSince(origin, values[i].asLong, validBits) * nanosPerTick)
                }
                start += chunk
            }

            return true
        }

        //? if >= 1.21.11 {
        @JvmStatic fun vulkanTimestampBits(device: VkDevice, queueFamily: Int): Int {
            val bits: Int

            val stack = MemoryStack.stackPush()
            try {
                val count = stack.mallocInt(1)

                VK10.vkGetPhysicalDeviceQueueFamilyProperties(device.physicalDevice, count, null)

                val families = VkQueueFamilyProperties.malloc(count.get(0), stack)

                VK10.vkGetPhysicalDeviceQueueFamilyProperties(device.physicalDevice, count, families)
                bits = families.get(queueFamily).timestampValidBits()
            } finally {
                stack.close()
            }

            if (bits == 0)
                throw UnsupportedOperationException("the graphics queue cannot write timestamps (timestampValidBits is 0)")

            return bits
        }
        //?}
    }
}
