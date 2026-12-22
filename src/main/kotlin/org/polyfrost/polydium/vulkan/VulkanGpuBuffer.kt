package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.VmaPolicy
import org.polyfrost.polydium.vulkan.compat.VkMappedView
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import java.nio.ByteBuffer
import java.nio.LongBuffer
import java.util.Objects
import java.util.function.Supplier
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaAllocationCreateInfo
import org.lwjgl.vulkan.VkBufferCreateInfo

abstract class VulkanGpuBuffer(private val vkBuffer: Long, usage: Int, size: Long) : GpuBuffer(usage, size), Destroyable {
    fun vkBuffer(): Long = this.vkBuffer

    abstract fun map(offset: Long, length: Long, read: Boolean, write: Boolean): VkMappedView

    open class Direct private constructor(@JvmField protected val device: VulkanDevice, usage: Int, size: Long, bufferAndAllocation: LongArray) : VulkanGpuBuffer(bufferAndAllocation[0], usage, size) {
        private var closed = false

        @JvmField internal val vmaAllocation = bufferAndAllocation[1]

        @JvmField internal var mappingRefCount = 0

        constructor(
            device: VulkanDevice,
            label: Supplier<String>?,
            usage: Int,
            size: Long,
            forceHostVisibleAllocation: Boolean
        ) : this(device, usage, size, allocate(device, label, usage, size, forceHostVisibleAllocation))

        override fun destroy() {
            Vma.vmaDestroyBuffer(this.device.vma(), this.vkBuffer(), this.vmaAllocation)
        }

        override fun isClosed(): Boolean = this.closed

        override fun close() {
            if (!this.closed) {
                this.closed = true
                if (this.mappingRefCount != 0) {
                    error("Attempt to close a mapped buffer")
                } else {
                    this.device.createCommandEncoder().queueForDestroy(this)
                }
            }
        }

        override fun map(offset: Long, length: Long, read: Boolean, write: Boolean): VkMappedView {
            check(!this.isClosed()) { "Buffer already closed" }
            require(read || write) { "At least read or write must be true" }
            check(!read || (this.usage() and 1) != 0) { "Buffer is not readable" }
            check(!write || (this.usage() and 2) != 0) { "Buffer is not writable" }
            require(offset + length <= this.size()) {
                "Cannot map more data than this buffer can hold (attempting to map $length bytes at offset $offset from ${this.size()} size buffer)"
            }
            require(length <= 2147483647L) { "Mapping buffer slice larger than 2GB is not supported" }
            require(offset >= 0L && length >= 0L) { "Offset or length must be positive integer values" }

            this.mappingRefCount++
            val stack = MemoryStack.stackPush()
            try {
                val pointer = stack.callocPointer(1)
                VulkanUtils.crashIfFailure(this.device, Vma.vmaMapMemory(this.device.vma(), this.vmaAllocation, pointer), "Failed to map buffer")
                val byteBuffer = MemoryUtil.memByteBuffer(pointer.get(0) + offset, length.toInt())
                return VkMappedView(this.slice(offset, length), byteBuffer, Unmap())
            } finally {
                stack.close()
            }
        }

        private inner class Unmap : Runnable {
            private var closed = false

            override fun run() {
                if (!this.closed) {
                    this.closed = true
                    this@Direct.mappingRefCount--
                    Vma.vmaUnmapMemory(this@Direct.device.vma(), this@Direct.vmaAllocation)
                }
            }
        }

        companion object {
            private fun allocate(
                device: VulkanDevice,
                label: Supplier<String>?,
                usage: Int,
                size: Long,
                forceHostVisibleAllocation: Boolean
            ): LongArray {
                val stack = MemoryStack.stackPush()

                val vkBuffer: Long
                val vmaAllocation: Long
                try {
                    val bufferCreateInfo = VkBufferCreateInfo.calloc(stack).`sType$Default`()
                    bufferCreateInfo.size(size)
                    bufferCreateInfo.usage(VulkanConst.bufferUsageToVk(usage))
                    bufferCreateInfo.sharingMode(0)
                    bufferCreateInfo.pQueueFamilyIndices(null)
                    val allocCreateInfo = VmaAllocationCreateInfo.calloc(stack)
                    allocCreateInfo.usage(8)
                    if (forceHostVisibleAllocation) {
                        allocCreateInfo.requiredFlags(allocCreateInfo.requiredFlags() or 2)
                    }

                    if (VulkanUtils.hasAnyBit(usage, 3)) {
                        allocCreateInfo.requiredFlags((allocCreateInfo.requiredFlags() or 2) or 4)
                        if (VulkanUtils.hasAnyBit(usage, 1)) {
                            allocCreateInfo.preferredFlags(allocCreateInfo.preferredFlags() or 8)
                            allocCreateInfo.flags(allocCreateInfo.flags() or 2048)
                        } else {
                            allocCreateInfo.flags(allocCreateInfo.flags() or 1024)
                        }
                    }

                    if (VulkanUtils.hasAnyBit(usage, 5)) {
                        allocCreateInfo.usage(9)
                    }

                    val bufferPtr = stack.callocLong(1)
                    val allocPtr = stack.callocPointer(1)
                    val result = VmaPolicy.create(device.vma(), size, allocCreateInfo.flags()) { flags ->
                        allocCreateInfo.flags(flags)
                        Vma.vmaCreateBuffer(device.vma(), bufferCreateInfo, allocCreateInfo, bufferPtr, allocPtr, null)
                    }
                    VulkanUtils.crashIfFailure(device, result, "Failed to allocate VkBuffer")
                    vkBuffer = bufferPtr.get(0)
                    vmaAllocation = allocPtr.get(0)
                    if (label != null) {
                        device.instance().debug().setObjectName(device.vkDevice(), 9, vkBuffer, label)
                    }
                } finally {
                    stack.close()
                }

                return longArrayOf(vkBuffer, vmaAllocation)
            }
        }
    }
}
