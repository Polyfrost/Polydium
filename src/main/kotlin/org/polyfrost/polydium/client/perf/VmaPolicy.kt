package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import java.util.function.IntSupplier
import java.util.function.Supplier
import org.lwjgl.PointerBuffer
import org.lwjgl.system.MemoryStack
import org.lwjgl.util.vma.Vma
import org.lwjgl.util.vma.VmaAllocationCreateInfo
import org.lwjgl.util.vma.VmaBudget
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties
import org.lwjgl.vulkan.VkPhysicalDeviceProperties
import org.slf4j.LoggerFactory

object VmaPolicy {
    private val LOGGER = LoggerFactory.getLogger("polydium/perf")
    const val MEMORY_BUDGET_EXTENSION = "VK_EXT_memory_budget"

    @JvmField val BLOCK_BYTES: Long = java.lang.Long.getLong("polydium.vmaBlockMiB", 64L) shl 20
    private val DEDICATED_MIN_BYTES = java.lang.Long.getLong("polydium.vmaDedicatedMiB", 4L) shl 20
    private val MAPPED_DEDICATED_MIN_BYTES = java.lang.Long.getLong("polydium.vmaMappedDedicatedMiB", 8L) shl 20

    private val BUDGET_FIRST: String? = System.getProperty("polydium.vmaBudgetFirst")

    private var transientScope = false

    @Volatile private var budgetMode: BudgetMode? = null

    @JvmStatic fun <T> pooled(create: Supplier<T>): T {
        transientScope = true
        try {
            return create.get()
        } finally {
            transientScope = false
        }
    }

    @JvmStatic fun create(allocator: Long, bytes: Long, info: VmaAllocationCreateInfo, create: IntSupplier): Int {
        val result = withinBudget(allocator, info) { createDedicatedIfLarge(allocator, bytes, info, create) }
        if (result < 0) {
            LOGGER.warn("Vulkan allocation of {} bytes failed ({}); heaps: {}", bytes, result, heapReport(allocator))
        }
        return result
    }

    @JvmStatic private fun withinBudget(allocator: Long, info: VmaAllocationCreateInfo, create: IntSupplier): Int {
        val flags = info.flags()
        if ((flags and Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT) != 0 || !budgetMode(allocator).enabled) {
            return create.asInt
        }
        info.flags(flags or Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT)
        val result = create.asInt
        info.flags(flags)
        return if (result < 0) create.asInt else result
    }

    @JvmStatic private fun createDedicatedIfLarge(allocator: Long, bytes: Long, info: VmaAllocationCreateInfo, create: IntSupplier): Int {
        val flags = info.flags()
        if (bytes < (if ((flags and Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT) != 0) MAPPED_DEDICATED_MIN_BYTES else DEDICATED_MIN_BYTES)
            || transientScope
            || (flags and (Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT or Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT)) != 0
            || nearAllocationLimit(allocator)) {
            return create.asInt
        }
        info.flags(flags or Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT)
        val result = create.asInt
        info.flags(flags)
        return if (result < 0) create.asInt else result
    }

    @JvmStatic private fun heapReport(allocator: Long): String {
        MemoryStack.stackPush().use { stack ->
            val props = stack.mallocPointer(1)
            Vma.vmaGetMemoryProperties(allocator, props)
            val heaps = VkPhysicalDeviceMemoryProperties.create(props.get(0)).memoryHeapCount()
            val budgets = VmaBudget.calloc(VK10.VK_MAX_MEMORY_HEAPS, stack)
            Vma.vmaGetHeapBudgets(allocator, budgets)
            return (0 until heaps).joinToString(", ") { i ->
                val budget = budgets.get(i)
                "heap$i ${budget.usage() shr 20}/${budget.budget() shr 20} MiB ${budget.statistics().blockCount()} blocks"
            }
        }
    }

    @JvmStatic fun memoryConstrained(): Boolean = budgetMode?.enabled == true

    @JvmStatic fun allocatorCreated(allocator: Long) {
        budgetMode(allocator)
    }

    @JvmStatic private fun budgetMode(allocator: Long): BudgetMode {
        var mode: BudgetMode? = budgetMode
        if (mode == null || mode.allocator != allocator) {
            mode = BudgetMode(allocator, if (BUDGET_FIRST != null) java.lang.Boolean.parseBoolean(BUDGET_FIRST) else integratedWithHostHeap(allocator))
            budgetMode = mode
        }
        return mode
    }

    @JvmStatic fun budgetMode(device: VkPhysicalDevice): Boolean {
        if (BUDGET_FIRST != null) {
            return java.lang.Boolean.parseBoolean(BUDGET_FIRST)
        }
        MemoryStack.stackPush().use { stack ->
            val properties = VkPhysicalDeviceProperties.malloc(stack)
            VK10.vkGetPhysicalDeviceProperties(device, properties)
            val memory = VkPhysicalDeviceMemoryProperties.malloc(stack)
            VK10.vkGetPhysicalDeviceMemoryProperties(device, memory)
            return integratedWithHostHeap(properties, memory)
        }
    }

    @JvmStatic private fun integratedWithHostHeap(allocator: Long): Boolean {
        MemoryStack.stackPush().use { stack ->
            val props = stack.mallocPointer(1)
            Vma.vmaGetPhysicalDeviceProperties(allocator, props)
            val properties = VkPhysicalDeviceProperties.create(props.get(0))
            Vma.vmaGetMemoryProperties(allocator, props)
            return integratedWithHostHeap(properties, VkPhysicalDeviceMemoryProperties.create(props.get(0)))
        }
    }

    @JvmStatic private fun integratedWithHostHeap(properties: VkPhysicalDeviceProperties, memory: VkPhysicalDeviceMemoryProperties): Boolean {
        if (properties.deviceType() != VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU) {
            return false
        }
        return (0 until memory.memoryHeapCount()).any { (memory.memoryHeaps(it).flags() and VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) == 0 }
    }

    @JvmRecord private data class BudgetMode(val allocator: Long, val enabled: Boolean)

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
