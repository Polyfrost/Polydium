package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import java.util.function.IntSupplier;
import java.util.function.Supplier;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaAllocationCreateInfo;
import org.lwjgl.util.vma.VmaBudget;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VmaPolicy {
    private static final Logger LOGGER = LoggerFactory.getLogger("polydium/perf");
    public static final String MEMORY_BUDGET_EXTENSION = "VK_EXT_memory_budget";
    public static final long BLOCK_BYTES = Long.getLong("polydium.vmaBlockMiB", 64L) << 20;
    private static final long DEDICATED_MIN_BYTES = Long.getLong("polydium.vmaDedicatedMiB", 4L) << 20;
    private static final long MAPPED_DEDICATED_MIN_BYTES = Long.getLong("polydium.vmaMappedDedicatedMiB", 8L) << 20;

    private static final String BUDGET_FIRST = System.getProperty("polydium.vmaBudgetFirst");

    private static boolean transientScope;

    private static volatile BudgetMode budgetMode;

    private VmaPolicy() {
    }

    public static <T> T pooled(final Supplier<T> create) {
        transientScope = true;
        try {
            return create.get();
        } finally {
            transientScope = false;
        }
    }

    public static int create(final long allocator, final long bytes, final VmaAllocationCreateInfo info, final IntSupplier create) {
        int result = withinBudget(allocator, info, () -> createDedicatedIfLarge(allocator, bytes, info, create));
        if (result < 0) {
            LOGGER.warn("Vulkan allocation of {} bytes failed ({}); heaps: {}", bytes, result, heapReport(allocator));
        }
        return result;
    }

    private static int withinBudget(final long allocator, final VmaAllocationCreateInfo info, final IntSupplier create) {
        int flags = info.flags();
        if ((flags & Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT) != 0 || !budgetMode(allocator).enabled()) {
            return create.getAsInt();
        }
        info.flags(flags | Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT);
        int result = create.getAsInt();
        info.flags(flags);
        return result < 0 ? create.getAsInt() : result;
    }

    private static int createDedicatedIfLarge(final long allocator, final long bytes, final VmaAllocationCreateInfo info, final IntSupplier create) {
        int flags = info.flags();
        if (bytes < ((flags & Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT) != 0 ? MAPPED_DEDICATED_MIN_BYTES : DEDICATED_MIN_BYTES)
            || transientScope
            || (flags & (Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT | Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT)) != 0
            || nearAllocationLimit(allocator)) {
            return create.getAsInt();
        }
        info.flags(flags | Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT);
        int result = create.getAsInt();
        info.flags(flags);
        return result < 0 ? create.getAsInt() : result;
    }

    private static String heapReport(final long allocator) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer props = stack.mallocPointer(1);
            Vma.vmaGetMemoryProperties(allocator, props);
            int heaps = VkPhysicalDeviceMemoryProperties.create(props.get(0)).memoryHeapCount();
            VmaBudget.Buffer budgets = VmaBudget.calloc(VK10.VK_MAX_MEMORY_HEAPS, stack);
            Vma.vmaGetHeapBudgets(allocator, budgets);
            StringBuilder out = new StringBuilder();
            for (int i = 0; i < heaps; i++) {
                VmaBudget budget = budgets.get(i);
                out.append(i == 0 ? "" : ", ").append("heap").append(i)
                    .append(' ').append(budget.usage() >> 20).append('/').append(budget.budget() >> 20).append(" MiB")
                    .append(' ').append(budget.statistics().blockCount()).append(" blocks");
            }
            return out.toString();
        }
    }

    public static boolean memoryConstrained() {
        BudgetMode mode = budgetMode;
        return mode != null && mode.enabled();
    }

    public static void allocatorCreated(final long allocator) {
        budgetMode(allocator);
    }

    private static BudgetMode budgetMode(final long allocator) {
        BudgetMode mode = budgetMode;
        if (mode == null || mode.allocator() != allocator) {
            mode = new BudgetMode(allocator, BUDGET_FIRST != null ? Boolean.parseBoolean(BUDGET_FIRST) : integratedWithHostHeap(allocator));
            budgetMode = mode;
        }
        return mode;
    }

    public static boolean budgetMode(final VkPhysicalDevice device) {
        if (BUDGET_FIRST != null) {
            return Boolean.parseBoolean(BUDGET_FIRST);
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.malloc(stack);
            VK10.vkGetPhysicalDeviceProperties(device, properties);
            VkPhysicalDeviceMemoryProperties memory = VkPhysicalDeviceMemoryProperties.malloc(stack);
            VK10.vkGetPhysicalDeviceMemoryProperties(device, memory);
            return integratedWithHostHeap(properties, memory);
        }
    }

    private static boolean integratedWithHostHeap(final long allocator) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer props = stack.mallocPointer(1);
            Vma.vmaGetPhysicalDeviceProperties(allocator, props);
            VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.create(props.get(0));
            Vma.vmaGetMemoryProperties(allocator, props);
            return integratedWithHostHeap(properties, VkPhysicalDeviceMemoryProperties.create(props.get(0)));
        }
    }

    private static boolean integratedWithHostHeap(final VkPhysicalDeviceProperties properties, final VkPhysicalDeviceMemoryProperties memory) {
        if (properties.deviceType() != VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU) {
            return false;
        }
        for (int i = 0; i < memory.memoryHeapCount(); i++) {
            if ((memory.memoryHeaps(i).flags() & VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) == 0) {
                return true;
            }
        }
        return false;
    }

    private record BudgetMode(long allocator, boolean enabled) {
    }

    private static boolean nearAllocationLimit(final long allocator) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer props = stack.mallocPointer(1);
            Vma.vmaGetPhysicalDeviceProperties(allocator, props);
            long limit = Integer.toUnsignedLong(VkPhysicalDeviceProperties.create(props.get(0)).limits().maxMemoryAllocationCount());
            VmaBudget.Buffer budgets = VmaBudget.calloc(VK10.VK_MAX_MEMORY_HEAPS, stack);
            Vma.vmaGetHeapBudgets(allocator, budgets);
            long count = 0;
            for (VmaBudget budget : budgets) {
                count += Integer.toUnsignedLong(budget.statistics().blockCount());
            }
            return count > limit * 3 / 4;
        }
    }

    public static long imageBytes(final int bytesPerTexel, final int width, final int height, final int layers, final int mipLevels) {
        long base = (long) bytesPerTexel * width * height * layers;
        return mipLevels > 1 ? base + base / 3 : base;
    }
}
//?}
