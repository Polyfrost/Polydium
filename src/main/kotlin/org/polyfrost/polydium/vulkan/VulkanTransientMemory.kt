package org.polyfrost.polydium.vulkan

import org.polyfrost.polydium.client.perf.uncheckedCast
import org.polyfrost.polydium.vulkan.compat.VkMappedView
import com.mojang.renderpearl.api.buffers.GpuBuffer
import com.mojang.renderpearl.api.buffers.GpuBufferSlice
import org.polyfrost.polydium.vulkan.compat.TransientMemory
import org.polyfrost.polydium.vulkan.compat.TransientBlockAllocator
import it.unimi.dsi.fastutil.ints.IntArrayList
import it.unimi.dsi.fastutil.ints.IntComparator
import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import java.nio.ByteBuffer
import java.nio.LongBuffer
import java.util.Objects
import java.util.stream.IntStream
import net.minecraft.util.Mth
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaAllocationCreateInfo
import org.lwjgl.util.vma.VmaAllocationInfo
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkBufferCopy
import org.lwjgl.vulkan.VkBufferCreateInfo
import org.lwjgl.vulkan.VkCommandBuffer
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkMemoryHeap
import org.lwjgl.vulkan.VkMemoryType
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties
import org.lwjgl.vulkan.VkBufferCopy.Buffer

@Suppress("CAN_BE_VAL") // the compiler misses writes that follow in the same init block
class VulkanTransientMemory internal constructor(private val device: VulkanDevice, private val encoder: VulkanCommandEncoder) : TransientMemory, Destroyable {
    private val useDeviceMemoryForMappedGpuStaging: Boolean
    private val cpuBlockAllocator = TransientBlockAllocator<TransientBlockAllocator.Allocator.CpuBlock>(
        524288L, 16L, TransientBlockAllocator.Allocator.CpuBlock.memalloc()
    )
    private val stagingBlockAllocator: TransientBlockAllocator<VulkanAllocation>
    private val gpuBlockAllocator: TransientBlockAllocator<VulkanAllocation>
    private val gpuMappedBlockAllocator: TransientBlockAllocator<TransferPair>
    private val expectedCpuMemoryHeap: Int
    private val expectedGpuMemoryHeap: Int
    private val memoryTypeToHeapMap = IntArray(32)

    @JvmField internal var submitIndex = 0L
    private var anyCommandRecorded = false
    private var commandBuffer: VkCommandBuffer? = null

    init {
        val stack = MemoryStack.stackPush()

        try {
            val vkDevice = device.vkDevice()
            val memoryProperties = VkPhysicalDeviceMemoryProperties.calloc(stack)
            VK12.vkGetPhysicalDeviceMemoryProperties(vkDevice.physicalDevice, memoryProperties)
            val heapCount = memoryProperties.memoryHeapCount()
            val typeCount = memoryProperties.memoryTypeCount()

            for (i in 0 until typeCount) {
                this.memoryTypeToHeapMap[i] = memoryProperties.memoryTypes(i).heapIndex()
            }

            var largestDeviceLocalHeapIndex = -1
            var largestDeviceLocalHeapSize = -1L

            for (i in 0 until heapCount) {
                val heapProperties = memoryProperties.memoryHeaps(i)
                if (VulkanUtils.hasAnyBit(heapProperties.flags(), 1) && heapProperties.size() >= largestDeviceLocalHeapSize) {
                    largestDeviceLocalHeapIndex = i
                    largestDeviceLocalHeapSize = heapProperties.size()
                }
            }

            assert(largestDeviceLocalHeapIndex != -1)

            var largestHeapIsHostVisibleAndCoherent = false

            for (ix in 0 until typeCount) {
                val typeProperties = memoryProperties.memoryTypes(ix)
                if (typeProperties.heapIndex() == largestDeviceLocalHeapIndex && VulkanUtils.hasAllBits(typeProperties.propertyFlags(), 6)) {
                    largestHeapIsHostVisibleAndCoherent = true
                    break
                }
            }

            this.useDeviceMemoryForMappedGpuStaging = largestHeapIsHostVisibleAndCoherent
            var selectedCpuHeap = -1
            if (this.useDeviceMemoryForMappedGpuStaging) {
                selectedCpuHeap = largestDeviceLocalHeapIndex
            } else {
                for (ixx in 0 until typeCount) {
                    val typeProperties = memoryProperties.memoryTypes(ixx)
                    if (VulkanUtils.hasAllBits(typeProperties.propertyFlags(), 6)) {
                        val heapProperties = memoryProperties.memoryHeaps(typeProperties.heapIndex())
                        if (!VulkanUtils.hasAnyBit(heapProperties.flags(), 1)) {
                            selectedCpuHeap = typeProperties.heapIndex()
                            break
                        }
                    }
                }
            }

            if (selectedCpuHeap == -1) {
                error("Could not select heap for CPU allocations")
            }

            this.expectedCpuMemoryHeap = selectedCpuHeap
            this.expectedGpuMemoryHeap = largestDeviceLocalHeapIndex
        } finally {
            stack.close()
        }

        this.stagingBlockAllocator = TransientBlockAllocator(
            524288L, MAX_GPU_ALIGNMENT, TransientBlockAllocator.Allocator.create({ size -> this.allocateVulkanBlock(size, true) }) { this.freeVulkanBlock(it) }
        )
        this.gpuBlockAllocator = TransientBlockAllocator(
            524288L, MAX_GPU_ALIGNMENT, TransientBlockAllocator.Allocator.create({ size -> this.allocateVulkanBlock(size, false) }) { this.queueFreeVulkanBlock(it) }
        )
        this.gpuMappedBlockAllocator = TransientBlockAllocator(
            524288L,
            MAX_GPU_ALIGNMENT,
            TransientBlockAllocator.Allocator.create(this::allocateGpuMappedVulkanBlock, this::freeGpuMappedVulkanBlock),
            this::recordGpuMappedCopy
        )
    }

    override fun destroy() {
        this.cpuBlockAllocator.close()
        this.stagingBlockAllocator.close()
        this.gpuBlockAllocator.close()
        this.gpuMappedBlockAllocator.close()
    }

    fun beginSubmit() {
        assert(this.commandBuffer == null)

        val commandBuffer = this.encoder.allocateAndBeginTransientCommandBuffer()
        this.commandBuffer = commandBuffer
        this.encoder.execute(commandBuffer)
        this.anyCommandRecorded = false
    }

    fun endSubmit() {
        this.cpuBlockAllocator.rotate().run()
        val stagingBlocks = this.stagingBlockAllocator.rotate()
        this.encoder.queueForDestroy { stagingBlocks.run() }
        if (this.useDeviceMemoryForMappedGpuStaging) {
            val gpuBlocks = this.gpuBlockAllocator.rotate()
            this.encoder.queueForDestroy { gpuBlocks.run() }
        } else {
            this.gpuBlockAllocator.rotate().run()
        }

        this.gpuMappedBlockAllocator.rotate()

        // null when nothing was copied, because a mixin only begins it for the first copy and then skips ending it
        val commandBuffer = this.commandBuffer

        if (this.anyCommandRecorded && commandBuffer != null) {
            val stack = MemoryStack.stackPush()

            try {
                VulkanCommandEncoder.memoryBarrier(commandBuffer, stack)
            } finally {
                stack.close()
            }
        }

        VK12.vkEndCommandBuffer(commandBuffer.uncheckedCast<VkCommandBuffer>())
        this.commandBuffer = null
        this.submitIndex++
    }

    private fun recordGpuMappedCopy(block: TransferPair) {
        if (block.cpu !== block.gpu) {
            assert(block.cpu.size == block.gpu.size)

            val stack = MemoryStack.stackPush()

            try {
                val region = VkBufferCopy.calloc(1, stack)
                region.srcOffset(0L)
                region.dstOffset(0L)
                region.size(block.cpu.size)

                val commandBuffer = this.commandBuffer ?: error("No submit was started")
                VK12.vkCmdCopyBuffer(commandBuffer, block.cpu.vkBuffer, block.gpu.vkBuffer, region)
                this.anyCommandRecorded = true
            } finally {
                stack.close()
            }
        }
    }

    private fun allocateVulkanBlock(size: Long, staging: Boolean): VulkanAllocation {
        val stack = MemoryStack.stackPush()

        val var14: VulkanAllocation
        try {
            val bufferCreateInfo = VkBufferCreateInfo.calloc(stack).`sType$Default`()
            bufferCreateInfo.size(size)
            bufferCreateInfo.usage(471)
            bufferCreateInfo.sharingMode(0)
            bufferCreateInfo.pQueueFamilyIndices(null)
            val allocCreateInfo = VmaAllocationCreateInfo.calloc(stack)
            val expectedHeap: Int
            if (staging && !this.useDeviceMemoryForMappedGpuStaging) {
                allocCreateInfo.usage(9)
                expectedHeap = this.expectedCpuMemoryHeap
            } else {
                allocCreateInfo.usage(8)
                expectedHeap = this.expectedGpuMemoryHeap
            }

            if (this.useDeviceMemoryForMappedGpuStaging || staging) {
                allocCreateInfo.requiredFlags(6)
                allocCreateInfo.flags(1024)
            }

            val bufferPtr = stack.callocLong(1)
            val allocPtr = stack.callocPointer(1)
            val allocationInfo = VmaAllocationInfo.calloc(stack)
            val result = Vma.vmaCreateBuffer(this.device.vma(), bufferCreateInfo, allocCreateInfo, bufferPtr, allocPtr, allocationInfo)
            VulkanUtils.crashIfFailure(this.device, result, "Failed to allocate VkBuffer")
            val hostPtrPtr = stack.callocPointer(1)
            if (staging || this.useDeviceMemoryForMappedGpuStaging) {
                VulkanUtils.crashIfFailure(this.device, Vma.vmaMapMemory(this.device.vma(), allocPtr.get(0), hostPtrPtr), "Failed to map buffer")
            }

            this.device.instance().debug().setObjectName(this.device.vkDevice(), 9, bufferPtr.get(0), "Vulkan Transient Memory Buffer")
            val allocatedHeap = this.memoryTypeToHeapMap[allocationInfo.memoryType()]
            var14 = VulkanAllocation(bufferPtr.get(0), allocPtr.get(0), hostPtrPtr.get(0), size, allocatedHeap != expectedHeap)
        } finally {
            stack.close()
        }

        return var14
    }

    private fun queueFreeVulkanBlock(allocation: VulkanAllocation) {
        this.encoder.queueForDestroy { this.freeVulkanBlock(allocation) }
    }

    private fun freeVulkanBlock(allocation: VulkanAllocation) {
        Vma.vmaDestroyBuffer(this.device.vma(), allocation.vkBuffer, allocation.vmaAllocation)
    }

    private fun allocateGpuMappedVulkanBlock(size: Long): TransferPair {
        assert(size >= 524288L)

        assert(size >= this.gpuBlockAllocator.blockSize())

        if (this.useDeviceMemoryForMappedGpuStaging) {
            val block = this.gpuBlockAllocator.allocate(size, 16L, size, 1L)

            assert(block.offset == 0L)

            return TransferPair(block.block, block.block)
        } else {
            assert(size >= this.stagingBlockAllocator.blockSize())

            val stagingBlock = this.stagingBlockAllocator.allocate(size, 16L, size, 1L)
            val gpuBlock = this.gpuBlockAllocator.allocate(size, 16L, size, 1L)
            return TransferPair(stagingBlock.block, gpuBlock.block)
        }
    }

    private fun freeGpuMappedVulkanBlock(allocations: TransferPair) {
    }

    override fun allocateCpu(size: Long, alignment: Long, minimumAllocation: Long, elementSize: Long): ByteBuffer {
        assert(size <= 2147483647L)

        val alloc = this.cpuBlockAllocator
            .allocate(size, alignment, minimumAllocation, elementSize)
        return MemoryUtil.memByteBuffer(alloc.block.address + alloc.offset, alloc.size.toInt())
    }

    override fun allocateStaging(
        size: Long, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): VkMappedView {
        assert(size <= 2147483647L)

        val alloc = this.stagingBlockAllocator
            .allocate(size, alignment, minimumAllocation, elementSize)
        val apiBuffer = TransientGpuBuffer(
            alloc.block.vkBuffer, usage, alloc.block.size.toInt(), this.submitIndex
        )
        val cpuBuffer = MemoryUtil.memByteBuffer(alloc.block.hostPtr + alloc.offset, alloc.size.toInt())
        return VkMappedView(GpuBufferSlice(apiBuffer, alloc.offset, alloc.size), cpuBuffer, {})
    }

    override fun allocateGpu(
        size: Long, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice {
        assert(size <= 2147483647L)

        val alloc = this.gpuBlockAllocator
            .allocate(size, alignment, minimumAllocation, elementSize)
        val apiBuffer = TransientGpuBuffer(
            alloc.block.vkBuffer, usage, alloc.block.size.toInt(), this.submitIndex
        )
        return GpuBufferSlice(apiBuffer, alloc.offset, alloc.size)
    }

    override fun allocateGpuMapped(
        size: Long, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): VkMappedView {
        assert(size <= 2147483647L)

        val alloc = this.gpuMappedBlockAllocator
            .allocate(size, alignment, minimumAllocation, elementSize)
        val apiBuffer = TransientGpuBuffer(
            alloc.block.gpu.vkBuffer, usage, alloc.block.gpu.size.toInt(), this.submitIndex
        )
        val cpuBuffer = MemoryUtil.memByteBuffer(alloc.block.cpu.hostPtr + alloc.offset, alloc.size.toInt())
        return VkMappedView(GpuBufferSlice(apiBuffer, alloc.offset, alloc.size), cpuBuffer, {})
    }

    override fun uploadStaging(
        data: List<ByteBuffer>, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice {
        return this.upload(data, alignment, usage, minimumAllocation, elementSize, true)
    }

    override fun uploadGpu(
        data: List<ByteBuffer>, alignment: Long, usage: Int, minimumAllocation: Long, elementSize: Long
    ): GpuBufferSlice {
        return this.upload(data, alignment, usage, minimumAllocation, elementSize, false)
    }

    fun upload(
        data: List<ByteBuffer>,
        alignment: Long,
        usage: Int,
        minimumAllocation: Long,
        elementSize: Long,
        staging: Boolean
    ): GpuBufferSlice {
        var totalSize = 0L

        for (buffer in data) {
            totalSize += buffer.remaining()
            totalSize = VulkanUtils.roundToward(totalSize, alignment)
        }

        val mapped = if (staging) this.allocateStaging(totalSize, alignment, usage, minimumAllocation, elementSize)
        else this.allocateGpuMapped(totalSize, alignment, usage, minimumAllocation, elementSize)
        try {
            val mappedPtr = MemoryUtil.memAddress(mapped.data())
            val slice = mapped.slice()
            var offset = 0L

            for (buffer in data) {
                MemoryUtil.memCopy(MemoryUtil.memAddress(buffer), mappedPtr + offset, Math.min(slice.length() - offset, buffer.remaining().toLong()))
                offset += buffer.remaining()
                offset = VulkanUtils.roundToward(offset, alignment)
                if (offset >= slice.length()) {
                    break
                }
            }

            return slice
        } finally {
            mapped.close()
        }
    }

    override fun multiUploadStaging(data: List<ByteBuffer>, alignment: Long, usage: Int): List<GpuBufferSlice> = this.multiUpload(data, alignment, usage, true)

    override fun multiUploadGpu(data: List<ByteBuffer>, alignment: Long, usage: Int): List<GpuBufferSlice> = this.multiUpload(data, alignment, usage, false)

    fun multiUpload(data: List<ByteBuffer>, alignment: Long, usage: Int, staging: Boolean): List<GpuBufferSlice> {
        val uploadedBuffers = ReferenceArrayList<GpuBufferSlice>()
        uploadedBuffers.size(data.size)
        val allocatorInUse = if (staging) this.stagingBlockAllocator else this.gpuMappedBlockAllocator
        val sortedDataIndices = IntArrayList.toList(IntStream.range(0, data.size))
        sortedDataIndices.sort(IntComparator.comparing { index -> data[index].remaining() })

        while (!sortedDataIndices.isEmpty()) {
            var allocatedAnything = false

            for (i in sortedDataIndices.size - 1 downTo 0) {
                val bufferIndex = sortedDataIndices.getInt(i)
                val currentBuffer = data[bufferIndex]
                if (allocatorInUse.canAllocateInCurrentBlock(currentBuffer.remaining().toLong(), alignment)) {
                    sortedDataIndices.removeInt(i)

                    val view = if (staging) this.allocateStaging(currentBuffer.remaining().toLong(), alignment, usage)
                    else this.allocateGpuMapped(currentBuffer.remaining().toLong(), alignment, usage)
                    try {
                        MemoryUtil.memCopy(currentBuffer, view.data())
                        uploadedBuffers.set(bufferIndex, view.slice())
                    } finally {
                        view.close()
                    }

                    allocatedAnything = true
                    break
                }
            }

            if (!allocatedAnything) {
                val bufferIndex = sortedDataIndices.popInt()
                val currentBuffer = data[bufferIndex]

                val view = this.allocateGpuMapped(currentBuffer.remaining().toLong(), alignment, usage)
                try {
                    MemoryUtil.memCopy(currentBuffer, view.data())
                    uploadedBuffers.set(bufferIndex, view.slice())
                } finally {
                    view.close()
                }
            }
        }

        return uploadedBuffers
    }

    @JvmRecord private data class TransferPair(val cpu: VulkanAllocation, val gpu: VulkanAllocation) : TransientBlockAllocator.Allocator.Block {
        override fun suboptimal(): Boolean = this.cpu.suboptimal() || this.gpu.suboptimal()
    }

    private inner class TransientGpuBuffer(vkBuffer: Long, usage: Int, size: Int, private val bufferSubmitIndex: Long) : VulkanGpuBuffer(vkBuffer, usage, size.toLong()) {
        private var closed: Boolean

        init {
            this.closed = false
        }

        override fun destroy() {
        }

        override fun map(offset: Long, length: Long, read: Boolean, write: Boolean): VkMappedView {
            error("Cannot map transient buffer")
        }

        override fun isClosed(): Boolean {
            if (this.closed) {
                return true
            } else {
                this.closed = this.bufferSubmitIndex < this@VulkanTransientMemory.submitIndex
                return this.closed
            }
        }

        override fun close() {
            this.closed = true
        }

        override fun slice(offset: Long, length: Long): GpuBufferSlice {
            error("Cannot slice transient buffer")
        }

        override fun slice(): GpuBufferSlice {
            error("Cannot slice transient buffer")
        }
    }

    private class VulkanAllocation(@JvmField val vkBuffer: Long, @JvmField val vmaAllocation: Long, @JvmField val hostPtr: Long, @JvmField val size: Long, private val suboptimal: Boolean) : TransientBlockAllocator.Allocator.Block {
        override fun suboptimal(): Boolean = this.suboptimal
    }

    companion object {
        private val MAX_GPU_ALIGNMENT = java.lang.Long.highestOneBit(9223372036854775807L)
    }
}
