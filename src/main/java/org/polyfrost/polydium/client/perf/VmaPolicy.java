package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.vma.Vma;
import org.lwjgl.util.vma.VmaBudget;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties;

public final class VmaPolicy {
    public static final long BLOCK_BYTES = Long.getLong("polydium.vmaBlockMiB", 64L) << 20;
    private static final long DEDICATED_MIN_BYTES = Long.getLong("polydium.vmaDedicatedMiB", 4L) << 20;
    private static final long MAPPED_DEDICATED_MIN_BYTES = Long.getLong("polydium.vmaMappedDedicatedMiB", 8L) << 20;

    private static final String BUDGET_FIRST = System.getProperty("polydium.vmaBudgetFirst");

    private static boolean transientScope;

    private static volatile AllocatorFlag budgetMode;

    private static volatile AllocatorFlag nvidiaPascal;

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

    public static int create(final long allocator, final long bytes, final int flags, final IntUnaryOperator create) {
        return withinBudgetFirst(allocator, flags, budgetFlags -> createDedicatedIfLarge(allocator, bytes, budgetFlags, create));
    }

    public static int createImage(final long allocator, final long bytes, final int usage, final int flags, final IntUnaryOperator create) {
        if ((usage & (VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK10.VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT)) == 0 || !nvidiaPascal(allocator)) {
            return create(allocator, bytes, flags, create);
        }
        return withinBudgetFirst(allocator, flags, budgetFlags -> createDedicated(allocator, budgetFlags, create));
    }

    private static int withinBudgetFirst(final long allocator, final int flags, final IntUnaryOperator create) {
        if ((flags & Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT) != 0 || !budgetFirst(allocator)) {
            return create.applyAsInt(flags);
        }
        int result = create.applyAsInt(flags | Vma.VMA_ALLOCATION_CREATE_WITHIN_BUDGET_BIT);
        return result < 0 ? create.applyAsInt(flags) : result;
    }

    private static int createDedicatedIfLarge(final long allocator, final long bytes, final int flags, final IntUnaryOperator create) {
        if (bytes < ((flags & Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_SEQUENTIAL_WRITE_BIT) != 0 ? MAPPED_DEDICATED_MIN_BYTES : DEDICATED_MIN_BYTES)
            || transientScope
            || (flags & Vma.VMA_ALLOCATION_CREATE_HOST_ACCESS_RANDOM_BIT) != 0) {
            return create.applyAsInt(flags);
        }
        return createDedicated(allocator, flags, create);
    }

    private static int createDedicated(final long allocator, final int flags, final IntUnaryOperator create) {
        if ((flags & Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT) != 0 || nearAllocationLimit(allocator)) {
            return create.applyAsInt(flags);
        }
        int result = create.applyAsInt(flags | Vma.VMA_ALLOCATION_CREATE_DEDICATED_MEMORY_BIT);
        return result < 0 ? create.applyAsInt(flags) : result;
    }

    private static boolean budgetFirst(final long allocator) {
        AllocatorFlag mode = budgetMode;
        if (mode == null || mode.allocator != allocator) {
            mode = new AllocatorFlag(allocator, BUDGET_FIRST != null ? Boolean.parseBoolean(BUDGET_FIRST) : integratedWithHostHeap(allocator));
            budgetMode = mode;
        }
        return mode.enabled;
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

    private static boolean nvidiaPascal(final long allocator) {
        AllocatorFlag pascal = nvidiaPascal;
        if (pascal == null || pascal.allocator != allocator) {
            try (MemoryStack stack = MemoryStack.stackPush()) {
                PointerBuffer props = stack.mallocPointer(1);
                Vma.vmaGetPhysicalDeviceProperties(allocator, props);
                VkPhysicalDeviceProperties properties = VkPhysicalDeviceProperties.create(props.get(0));
                pascal = new AllocatorFlag(allocator, properties.vendorID() == 0x10DE && isPascalDeviceId(properties.deviceID()));
            }
            nvidiaPascal = pascal;
        }
        return pascal.enabled;
    }

    private static boolean isPascalDeviceId(final int deviceId) {
        return deviceId >= 0x15F0 && deviceId <= 0x15FF
            || deviceId >= 0x1B00 && deviceId <= 0x1D7F;
    }

    private record AllocatorFlag(long allocator, boolean enabled) {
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
