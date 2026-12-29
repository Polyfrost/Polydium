package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
//? if >= 26.2 && < 26.3 {
/*import com.mojang.blaze3d.vulkan.VulkanBindGroupLayout
*///?} else if < 26.2 {
/*import org.polyfrost.polydium.vulkan.VulkanBindGroupLayout
*///?}
import it.unimi.dsi.fastutil.objects.ReferenceList
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkExtent2D
import org.lwjgl.vulkan.VkOffset2D
import org.lwjgl.vulkan.VkRect2D
import org.lwjgl.vulkan.VkViewport

import java.util.Arrays
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

//? if >= 26.2 && < 26.3 {
/*interface VulkanLayoutSlots {
    fun `polydium$slots`(): IntArray {
        throw UnsupportedOperationException()
    }
}
*///?}

object VulkanDynamicState {
    private var commandBuffer = 0L
    private var viewportSet = false
    private var viewportX = 0f
    private var viewportY = 0f
    private var viewportWidth = 0f
    private var viewportHeight = 0f
    private var viewportMinDepth = 0f
    private var viewportMaxDepth = 0f
    private var scissorSet = false
    private var scissorX = 0
    private var scissorY = 0
    private var scissorWidth = 0
    private var scissorHeight = 0
    private var pipeline = 0L
    private var descriptorLayout = 0L
    private var descriptorCount = -1
    private var descriptors = arrayOfNulls<Any>(16)
    private var sameDescriptors = false

    @JvmField val NO_SLOTS: Array<Any?> = arrayOfNulls(0)
    private val SLOTS = ConcurrentHashMap<String, Int>()
    private val NEXT_SLOT = AtomicInteger()

    @JvmStatic fun reset() {
        commandBuffer = 0L
        viewportSet = false
        scissorSet = false
        pipeline = 0L
        forgetDescriptors()
    }

    @JvmStatic fun forgetPipeline() {
        pipeline = 0L
    }

    @JvmStatic fun changesPipeline(buffer: Long, boundPipeline: Long): Boolean {
        if (buffer == commandBuffer && boundPipeline == pipeline) {
            return false
        }
        track(buffer)
        pipeline = boundPipeline
        return true
    }

    @JvmStatic fun forgetDescriptors() {
        if (descriptorCount > 0) {
            Arrays.fill(descriptors, 0, descriptorCount, null)
        }
        descriptorLayout = 0L
        descriptorCount = -1
    }

    @JvmStatic fun changesDescriptors(buffer: Long, layout: Long, values: ReferenceList<Any>): Boolean {
        val count = values.size
        beginDescriptors(buffer, layout, count)
        for (index in 0 until count) {
            if (!descriptor(index, count, values[index])) {
                return true
            }
        }
        return endDescriptors(layout, count)
    }

    @JvmStatic fun changesViewport(buffer: Long, x: Float, y: Float, width: Float, height: Float, minDepth: Float, maxDepth: Float): Boolean {
        if (buffer == commandBuffer && viewportSet && x == viewportX && y == viewportY && width == viewportWidth
            && height == viewportHeight && minDepth == viewportMinDepth && maxDepth == viewportMaxDepth) {
            return false
        }
        track(buffer)
        viewportSet = true
        viewportX = x
        viewportY = y
        viewportWidth = width
        viewportHeight = height
        viewportMinDepth = minDepth
        viewportMaxDepth = maxDepth
        return true
    }

    @JvmStatic fun changesScissor(buffer: Long, x: Int, y: Int, width: Int, height: Int): Boolean {
        if (buffer == commandBuffer && scissorSet && x == scissorX && y == scissorY && width == scissorWidth && height == scissorHeight) {
            return false
        }
        track(buffer)
        scissorSet = true
        scissorX = x
        scissorY = y
        scissorWidth = width
        scissorHeight = height
        return true
    }

    @JvmStatic fun changesViewport(buffer: VkCommandBuffer, firstViewport: Int, viewports: VkViewport.Buffer): Boolean {
        if (firstViewport != 0 || viewports.remaining() != 1) {
            reset()
            return true
        }
        val viewport = viewports.address()
        return changesViewport(buffer.address(), VkViewport.nx(viewport), VkViewport.ny(viewport), VkViewport.nwidth(viewport),
            VkViewport.nheight(viewport), VkViewport.nminDepth(viewport), VkViewport.nmaxDepth(viewport))
    }

    @JvmStatic fun changesScissor(buffer: VkCommandBuffer, firstScissor: Int, scissors: VkRect2D.Buffer): Boolean {
        if (firstScissor != 0 || scissors.remaining() != 1) {
            reset()
            return true
        }
        val scissor = scissors.address()
        return changesScissor(buffer.address(), VkOffset2D.nx(scissor + VkRect2D.OFFSET), VkOffset2D.ny(scissor + VkRect2D.OFFSET),
            VkExtent2D.nwidth(scissor + VkRect2D.EXTENT), VkExtent2D.nheight(scissor + VkRect2D.EXTENT))
    }

    @JvmStatic fun slot(name: String): Int {
        val slot = SLOTS[name]
        return slot ?: SLOTS.computeIfAbsent(name) { _ -> NEXT_SLOT.getAndIncrement() }
    }

    @JvmStatic fun setSlot(initialSlots: Array<Any?>, name: String, value: Any?): Array<Any?> {
        var slots = initialSlots
        val slot = slot(name)
        if (slot >= slots.size) {
            if (value == null) {
                return slots
            }
            slots = Arrays.copyOf(slots, Math.max(slot, NEXT_SLOT.get()) + 8)
        }
        slots[slot] = value
        return slots
    }

    //? if < 26.3 {
    /*@JvmStatic fun slots(entries: List<VulkanBindGroupLayout.Entry>): IntArray {
        val slots = IntArray(entries.size)
        for (index in slots.indices) {
            slots[index] = slot(entries[index].name)
        }
        return slots
    }

    @JvmStatic fun changesDescriptors(buffer: Long, layout: Long, entries: List<VulkanBindGroupLayout.Entry>, slots: IntArray, textureSlots: Array<Any?>, uniformSlots: Array<Any?>): Boolean {
        val count = entries.size
        beginDescriptors(buffer, layout, count)
        for (index in 0 until count) {
            val values = if (entries[index].type == VulkanBindGroupLayout.VulkanBindGroupEntryType.SAMPLED_IMAGE) textureSlots else uniformSlots
            val slot = slots[index]
            if (!descriptor(index, count, if (slot < values.size) values[slot] else null)) {
                return true
            }
        }
        return endDescriptors(layout, count)
    }
    *///?}

    @JvmStatic private fun beginDescriptors(buffer: Long, layout: Long, count: Int) {
        sameDescriptors = buffer == commandBuffer && layout == descriptorLayout && count == descriptorCount
        if (!sameDescriptors) {
            track(buffer)
            forgetDescriptors()
            if (descriptors.size < count) {
                descriptors = arrayOfNulls<Any>(count)
            }
        }
    }

    @JvmStatic private fun descriptor(index: Int, count: Int, value: Any?): Boolean {
        if (value == null) {
            Arrays.fill(descriptors, 0, count, null)
            descriptorLayout = 0L
            descriptorCount = -1
            return false
        }
        val current = descriptors[index]
        if (!sameDescriptors || current == null || !current.equals(value)) {
            sameDescriptors = false
            descriptors[index] = value
        }
        return true
    }

    @JvmStatic private fun endDescriptors(layout: Long, count: Int): Boolean {
        if (sameDescriptors) {
            return false
        }
        descriptorLayout = layout
        descriptorCount = count
        return true
    }

    class Bindings {
        private var vertexBuffer = 0L
        private var vertexOffset = 0L
        private var indexBuffer = 0L
        private var indexOffset = 0L
        private var indexType = 0

        fun changesVertexBuffer(slot: Int, buffer: Long, offset: Long): Boolean {
            if (slot != 0) {
                return true
            }
            if (buffer == this.vertexBuffer && offset == this.vertexOffset) {
                return false
            }
            this.vertexBuffer = buffer
            this.vertexOffset = offset
            return true
        }

        fun changesIndexBuffer(buffer: Long, offset: Long, type: Int): Boolean {
            if (buffer == this.indexBuffer && offset == this.indexOffset && type == this.indexType) {
                return false
            }
            this.indexBuffer = buffer
            this.indexOffset = offset
            this.indexType = type
            return true
        }
    }

    @JvmStatic private fun track(buffer: Long) {
        if (buffer != commandBuffer) {
            commandBuffer = buffer
            viewportSet = false
            scissorSet = false
            pipeline = 0L
            forgetDescriptors()
        }
    }
}
//?}
