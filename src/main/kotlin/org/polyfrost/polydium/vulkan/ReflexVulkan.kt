package org.polyfrost.polydium.vulkan

import org.lwjgl.opengl.GL32C
import org.lwjgl.opengl.GL33C
import org.polyfrost.polydium.vulkan.compat.GpuQueryPool

import java.util.OptionalLong

// stands in for the GL timestamp queries Reflex AntiLag times GPU frames with
object ReflexVulkan {
    // Reflex keeps at most ~10 frames of queries alive, so a ring this size never reuses a slot that is still pending
    private const val QUERIES = 256
    private const val RECALIBRATE_NS = 1_000_000_000L

    private var pool: GpuQueryPool? = null
    private var nextQuery = 0
    private var calibratedHostNs = 0L
    private var calibratedGpuNs = 0L

    @JvmStatic private fun pool(): GpuQueryPool = pool ?: VulkanDevice.current().createTimestampQueryPool(QUERIES).also { pool = it }

    @JvmStatic fun glGenQueries(): Int {
        if (!VulkanActive.active) return GL32C.glGenQueries()
        pool()
        val slot = nextQuery
        nextQuery = (nextQuery + 1) % QUERIES
        return slot + 1
    }

    @JvmStatic fun glDeleteQueries(id: Int) {
        if (!VulkanActive.active) GL32C.glDeleteQueries(id)
    }

    @JvmStatic fun glQueryCounter(id: Int, target: Int) {
        if (!VulkanActive.active) GL33C.glQueryCounter(id, target)
        else VulkanDevice.current().createCommandEncoder().writeTimestamp(pool(), id - 1)
    }

    @JvmStatic fun glGetQueryObjecti64(id: Int, pname: Int): Long {
        if (!VulkanActive.active) return GL33C.glGetQueryObjecti64(id, pname)
        val value = pool().getValue(id - 1)
        if (pname == GL33C.GL_QUERY_RESULT_AVAILABLE) return (if (value.isPresent) GL33C.GL_TRUE else GL33C.GL_FALSE).toLong()
        // Reflex reads this only after the result is available; 0 makes it fall back to its CPU-side anchor
        return if (value.isPresent) toNs(value.asLong) else 0L
    }

    @JvmStatic fun glGetInteger64v(pname: Int, data: LongArray) {
        if (!VulkanActive.active) {
            GL33C.glGetInteger64v(pname, data)
            return
        }
        // Reflex reads this every frame, but the Vulkan clock can only be sampled with a blocking submit
        val now = System.nanoTime()
        if (calibratedHostNs == 0L || now - calibratedHostNs >= RECALIBRATE_NS) {
            calibratedGpuNs = toNs(VulkanDevice.current().getTimestampNow())
            calibratedHostNs = System.nanoTime()
        }
        data[0] = calibratedGpuNs + (now - calibratedHostNs)
    }

    @JvmStatic fun glGetQueryiv(target: Int, pname: Int, params: IntArray) {
        if (!VulkanActive.active) GL33C.glGetQueryiv(target, pname, params)
        else params[0] = 64
    }

    @JvmStatic fun glFinish() {
        if (!VulkanActive.active) GL33C.glFinish()
    }

    @JvmStatic private fun toNs(ticks: Long): Long = Math.round(ticks * VulkanDevice.current().getDeviceInfo().timestampPeriod.toDouble())
}
