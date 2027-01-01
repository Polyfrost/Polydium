package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkBufferViewCreateInfo
import org.lwjgl.vulkan.VkDevice

import java.nio.LongBuffer

fun interface TexelViewCache {
    fun `polydium$texelViews`(): Views

    class Views {
        private val entries = LongArray(MAX_VIEWS * 4)
        private var count = 0

        fun reuse(info: VkBufferViewCreateInfo, view: LongBuffer): Boolean {
            val cached = this.find(info.offset(), info.range(), info.format())
            if (cached == 0L) {
                return false
            }
            view.put(0, cached)
            return true
        }

        fun store(info: VkBufferViewCreateInfo, view: Long): Boolean = this.store(info.offset(), info.range(), info.format(), view)

        fun find(offset: Long, range: Long, format: Int): Long {
            for (i in 0 until this.count) {
                val base = i * 4
                if (this.entries[base] == offset && this.entries[base + 1] == range && this.entries[base + 2] == format.toLong()) {
                    return this.entries[base + 3]
                }
            }
            return 0L
        }

        fun store(offset: Long, range: Long, format: Int, view: Long): Boolean {
            if (this.count == MAX_VIEWS) {
                return false
            }
            val base = this.count++ * 4
            this.entries[base] = offset
            this.entries[base + 1] = range
            this.entries[base + 2] = format.toLong()
            this.entries[base + 3] = view
            return true
        }

        fun destroy(device: VkDevice) {
            for (i in 0 until this.count) {
                VK10.vkDestroyBufferView(device, this.entries[i * 4 + 3], null)
            }
            this.count = 0
        }

        companion object {
            private const val MAX_VIEWS = 8
        }
    }
}
//?}
