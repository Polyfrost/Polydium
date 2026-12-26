package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import java.util.function.IntUnaryOperator
import java.util.function.Supplier
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaBudget
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties
import org.lwjgl.vulkan.VkPhysicalDeviceProperties

object VmaPolicy {
    @JvmField val BLOCK_BYTES: Long = java.lang.Long.getLong("polydium.vmaBlockMiB", 64L) shl 20
    private val DEDICATED_MIN_BYTES = java.lang.Long.getLong("polydium.vmaDedicatedMiB", 4L) shl 20
    private val MAPPED_DEDICATED_MIN_BYTES = java.lang.Long.getLong("polydium.vmaMappedDedicatedMiB", 8L) shl 20

    private val BUDGET_FIRST: String? = System.getProperty("polydium.vmaBudgetFirst")

    private var transientScope = false

    @Volatile private var budgetMode: AllocatorFlag? = null

    @Volatile private var nvidiaPascal: AllocatorFlag? = null

    @JvmStatic fun <T> pooled(create: Supplier<T>): T {
        transientScope = true
        try {
            return create.get()
        } finally {
            transientScope = false
        }
    }

    @JvmStatic fun create(allocator: Long, bytes: Long, flags: Int, create: IntUnaryOperator): Int = withinBudgetFirst(allocator, flags) { budgetFlags -> createDedicatedIfLarge(allocator, bytes, budgetFlags, create) }

    @JvmStatic fun createImage(allocator: Long, bytes: Long, usage: Int, flags: Int, create: IntUnaryOperator): Int {
        if ((usage and (VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT or VK10.VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT)) == 0 || !nvidiaPascal(allocator)) {
            return create(allocator, bytes, flags, create)
        }
        return createDedicated(allocator, flags) { dedicatedFlags -> withinBudgetFirst(allocator, dedicatedFlags, create) }
    }

    @JvmStatic private fun withinBudgetFirst(allocator: Long, flags: Int, create: IntUnaryOperator): Int {
        if ((flags and Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT) != 0 || !budgetFirst(allocator)) {
            return create.applyAsInt(flags)
        }
        val result = create.applyAsInt(flags or Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT)
        return if (result < 0) create.applyAsInt(flags) else result
    }

    @JvmStatic private fun createDedicatedIfLarge(allocator: Long, bytes: Long, flags: Int, create: IntUnaryOperator): Int {
        if (bytes < (if ((flags and Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT) != 0) MAPPED_DEDICATED_MIN_BYTES else DEDICATED_MIN_BYTES)
            || transientScope
            || (flags and Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT) != 0) {
            return create.applyAsInt(flags)
        }
        return createDedicated(allocator, flags, create)
    }

    @JvmStatic private fun createDedicated(allocator: Long, flags: Int, create: IntUnaryOperator): Int {
        if ((flags and Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT) != 0 || nearAllocationLimit(allocator)) {
            return create.applyAsInt(flags)
        }
        val result = create.applyAsInt(flags or Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT)
        return if (result < 0) create.applyAsInt(flags) else result
    }

    @JvmStatic private fun budgetFirst(allocator: Long): Boolean {
        var mode: AllocatorFlag? = budgetMode
        if (mode == null || mode.allocator != allocator) {
            mode = AllocatorFlag(allocator, if (BUDGET_FIRST != null) java.lang.Boolean.parseBoolean(BUDGET_FIRST) else integratedWithHostHeap(allocator))
            budgetMode = mode
        }
        return mode.enabled
    }

    @JvmStatic private fun integratedWithHostHeap(allocator: Long): Boolean {
        val stack = MemoryStack.stackPush()
        try {
            val props = stack.mallocPointer(1)
            Vma.vmaGetPhysicalDeviceProperties(allocator, props)
            if (VkPhysicalDeviceProperties.create(props.get(0)).deviceType() != VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU) {
                return false
            }
            Vma.vmaGetMemoryProperties(allocator, props)
            val memory = VkPhysicalDeviceMemoryProperties.create(props.get(0))
            for (i in 0 until memory.memoryHeapCount()) {
                if ((memory.memoryHeaps(i).flags() and VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) == 0) {
                    return true
                }
            }
            return false
        } finally {
            stack.close()
        }
    }

    @JvmStatic private fun nvidiaPascal(allocator: Long): Boolean {
        var pascal: AllocatorFlag? = nvidiaPascal
        if (pascal == null || pascal.allocator != allocator) {
            val stack = MemoryStack.stackPush()
            try {
                val props = stack.mallocPointer(1)
                Vma.vmaGetPhysicalDeviceProperties(allocator, props)
                val properties = VkPhysicalDeviceProperties.create(props.get(0))
                pascal = AllocatorFlag(allocator, properties.vendorID() == 0x10DE && isPascalDeviceId(properties.deviceID()))
            } finally {
                stack.close()
            }
            nvidiaPascal = pascal
        }
        return pascal.enabled
    }

    @JvmStatic private fun isPascalDeviceId(deviceId: Int): Boolean = deviceId in 0x15F0..0x15FF || deviceId in 0x1B00..0x1D7F

    @JvmRecord private data class AllocatorFlag(val allocator: Long, val enabled: Boolean)

    @JvmStatic private fun nearAllocationLimit(allocator: Long): Boolean {
        val stack = MemoryStack.stackPush()
        try {
            val props = stack.mallocPointer(1)
            Vma.vmaGetPhysicalDeviceProperties(allocator, props)
            val limit = Integer.toUnsignedLong(VkPhysicalDeviceProperties.create(props.get(0)).limits().maxMemoryAllocationCount())
            val budgets = VmaBudget.calloc(VK10.VK_MAX_MEMORY_HEAPS, stack)
            Vma.vmaGetHeapBudgets(allocator, budgets)
            var count = 0L
            for (budget in budgets) {
                count += Integer.toUnsignedLong(budget.statistics().blockCount())
            }
            return count > limit * 3 / 4
        } finally {
            stack.close()
        }
    }

    @JvmStatic fun imageBytes(bytesPerTexel: Int, width: Int, height: Int, layers: Int, mipLevels: Int): Long {
        val base = bytesPerTexel.toLong() * width * height * layers
        return if (mipLevels > 1) base + base / 3 else base
    }
}
//?}
