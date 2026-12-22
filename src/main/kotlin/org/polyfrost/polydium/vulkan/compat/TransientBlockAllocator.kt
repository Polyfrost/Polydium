package org.polyfrost.polydium.vulkan.compat

import org.polyfrost.polydium.vulkan.VulkanUtils

import it.unimi.dsi.fastutil.objects.ReferenceArrayList
import java.util.function.Consumer
import java.util.function.LongFunction
import net.minecraft.util.Mth
import org.lwjgl.system.MemoryUtil

class TransientBlockAllocator<T : TransientBlockAllocator.Allocator.Block> @JvmOverloads constructor(
    private val blockSize: Long, private val maxAlignment: Long, private val allocator: Allocator<T>, private val onBlockUse: Consumer<T> = Consumer {}
) : AutoCloseable {
    private val specialBlocks = ReferenceArrayList<T>()
    private val freeBlocks = ReferenceArrayList<T>()
    private val usedBlocks = ReferenceArrayList<T>()
    private var currentBlock: T? = null
    private var currentOffset = 0L

    override fun close() {
        this.rotate().run()
        this.rotate().run()
    }

    fun blockSize(): Long = this.blockSize

    fun rotate(): Runnable {
        this.currentBlock = null
        this.currentOffset = this.blockSize
        for (i in 0 until this.freeBlocks.size) {
            this.allocator.free(this.freeBlocks[i])
        }
        this.freeBlocks.clear()
        if (this.usedBlocks.isEmpty() && this.specialBlocks.isEmpty()) {
            return Runnable {}
        } else {
            val blocksUsedThisRotation = this.usedBlocks.clone()
            this.usedBlocks.clear()
            val specialBlocksUsedThisRotation = this.specialBlocks.clone()
            this.specialBlocks.clear()
            return Runnable {
                this.freeBlocks.ensureCapacity(this.freeBlocks.size + blocksUsedThisRotation.size)
                for (i in 0 until blocksUsedThisRotation.size) {
                    val usedBlock = blocksUsedThisRotation[i]
                    if (usedBlock.suboptimal()) {
                        this.allocator.free(usedBlock)
                    } else {
                        this.freeBlocks.add(usedBlock)
                    }
                }

                for (i in 0 until specialBlocksUsedThisRotation.size) {
                    this.allocator.free(specialBlocksUsedThisRotation[i])
                }
            }
        }
    }

    fun canAllocateInBlock(size: Long, alignment: Long): Boolean {
        return size <= this.blockSize && alignment <= this.maxAlignment
    }

    fun canAllocateInCurrentBlock(size: Long, alignment: Long): Boolean {
        if (this.currentBlock == null && this.canAllocateInBlock(size, alignment)) {
            return true
        } else {
            val alignedOffset = VulkanUtils.roundToward(this.currentOffset, alignment)
            return size <= this.blockSize - alignedOffset && alignment <= this.maxAlignment
        }
    }

    private fun allocateBlock(): T {
        if (this.freeBlocks.isEmpty()) {
            this.freeBlocks.add(this.allocator.alloc(this.blockSize))
        }

        val block = this.freeBlocks.pop()
        this.onBlockUse.accept(block)
        this.usedBlocks.add(block)
        return block
    }

    fun allocate(size: Long, alignment: Long, minimumAllocation: Long, elementSize: Long): Allocation<T> {
        if (alignment > this.maxAlignment) {
            throw IllegalArgumentException("Alignment requirement over maximum supported alignment")
        } else if (size == this.blockSize) {
            return Allocation(this.allocateBlock(), 0L, this.blockSize)
        } else if (!this.canAllocateInBlock(size, alignment)) {
            val specialBlock = this.allocator.alloc(size)
            this.onBlockUse.accept(specialBlock)
            this.specialBlocks.add(specialBlock)
            return Allocation(specialBlock, 0L, size)
        } else {
            var block = this.currentBlock
            if (block == null) {
                block = this.allocateBlock()
                this.currentBlock = block
                this.currentOffset = 0L
            }

            if (this.canAllocateInCurrentBlock(size, alignment)) {
                val alignedOffset = VulkanUtils.roundToward(this.currentOffset, alignment)
                this.currentOffset = alignedOffset + size
                return Allocation(block, alignedOffset, size)
            } else if (this.canAllocateInCurrentBlock(minimumAllocation, alignment)) {
                val alignedOffset = VulkanUtils.roundToward(this.currentOffset, alignment)
                val allocatedSize = (this.blockSize - alignedOffset) / elementSize * elementSize
                this.currentOffset = alignedOffset + allocatedSize
                return Allocation(block, alignedOffset, allocatedSize)
            } else {
                val newBlock = this.allocateBlock()
                if (this.currentOffset > size) {
                    this.currentBlock = newBlock
                    this.currentOffset = size
                }

                return Allocation(newBlock, 0L, size)
            }
        }
    }

    @JvmRecord data class Allocation<T>(val block: T, val offset: Long, val size: Long)

    interface Allocator<T : Allocator.Block> {
        fun alloc(size: Long): T

        fun free(t: T)

        fun interface Block {
            fun suboptimal(): Boolean
        }

        @JvmRecord data class CpuBlock(val address: Long) : Block {
            init {
                if (address == 0L) {
                    throw IllegalArgumentException("Failed to allocate CPU block")
                }
            }

            override fun suboptimal(): Boolean = false

            companion object {
                @JvmStatic fun memalloc(): Allocator<CpuBlock> {
                    return TransientBlockAllocator.Allocator.create({ size -> CpuBlock(MemoryUtil.nmemAlloc(size)) }) { block -> MemoryUtil.nmemFree(block.address) }
                }
            }
        }

        companion object {
            @JvmStatic fun <T : Block> create(alloc: LongFunction<T>, free: Consumer<T>): Allocator<T> {
                return object : Allocator<T> {
                    override fun alloc(size: Long): T = alloc.apply(size)

                    override fun free(t: T) {
                        free.accept(t)
                    }
                }
            }
        }
    }
}
