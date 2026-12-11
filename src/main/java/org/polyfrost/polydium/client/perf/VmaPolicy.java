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
        int result = withinBudget(allocator, bytes, info, () -> createDedicatedIfLarge(allocator, bytes, info, create));
        if (result < 0) {
            LOGGER.warn("Vulkan allocation of {} bytes failed ({}); heaps: {}", bytes, result, heapReport(allocator));
        }
        return result;
    }

    public static int withinBudget(final long allocator, final long bytes, final VmaAllocationCreateInfo info, final IntSupplier create) {
        int flags = info.flags();
        BudgetMode mode = budgetMode(allocator);
        if ((flags & Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT) != 0 || !mode.enabled()) {
            return create.getAsInt();
        }
        int typeBits = info.memoryTypeBits();
        int budgetTypes = typesWithinBudget(allocator, mode.typeHeaps(), bytes, typeBits);
        if (budgetTypes != 0) {
            info.flags(flags | Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT).memoryTypeBits(budgetTypes);
            int result = create.getAsInt();
            info.flags(flags).memoryTypeBits(typeBits);
            if (result >= 0) {
                return result;
            }
        }
        return create.getAsInt();
    }

    private static int typesWithinBudget(final long allocator, final int[] typeHeaps, final long bytes, final int typeBits) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VmaBudget.Buffer budgets = VmaBudget.calloc(VK10.VK_MAX_MEMORY_HEAPS, stack);
            Vma.vmaGetHeapBudgets(allocator, budgets);
            int allowed = 0;
            for (int type = 0; type < typeHeaps.length; type++) {
                if (typeBits != 0 && (typeBits & (1 << type)) == 0) {
                    continue;
                }
                VmaBudget budget = budgets.get(typeHeaps[type]);
                if (budget.usage() + bytes <= budget.budget()) {
                    allowed |= 1 << type;
                }
            }
            return allowed;
        }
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

    private static BudgetMode budgetMode(final long allocator) {
        BudgetMode mode = budgetMode;
        if (mode == null || mode.allocator() != allocator) {
            mode = new BudgetMode(allocator, BUDGET_FIRST != null ? Boolean.parseBoolean(BUDGET_FIRST) : integratedWithHostHeap(allocator), typeHeaps(allocator));
            budgetMode = mode;
        }
        return mode;
    }

    private static int[] typeHeaps(final long allocator) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer props = stack.mallocPointer(1);
            Vma.vmaGetMemoryProperties(allocator, props);
            VkPhysicalDeviceMemoryProperties memory = VkPhysicalDeviceMemoryProperties.create(props.get(0));
            int[] heaps = new int[memory.memoryTypeCount()];
            for (int type = 0; type < heaps.length; type++) {
                heaps[type] = memory.memoryTypes(type).heapIndex();
            }
            return heaps;
        }
    }

    private static boolean integratedWithHostHeap(final long allocator) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer props = stack.mallocPointer(1);
            Vma.vmaGetPhysicalDeviceProperties(allocator, props);
            if (VkPhysicalDeviceProperties.create(props.get(0)).deviceType() != VK10.VK_PHYSICAL_DEVICE_TYPE_INTEGRATED_GPU) {
                return false;
            }
            Vma.vmaGetMemoryProperties(allocator, props);
            VkPhysicalDeviceMemoryProperties memory = VkPhysicalDeviceMemoryProperties.create(props.get(0));
            for (int i = 0; i < memory.memoryHeapCount(); i++) {
                if ((memory.memoryHeaps(i).flags() & VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) == 0) {
                    return true;
                }
            }
            return false;
        }
    }

    private record BudgetMode(long allocator, boolean enabled, int[] typeHeaps) {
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
