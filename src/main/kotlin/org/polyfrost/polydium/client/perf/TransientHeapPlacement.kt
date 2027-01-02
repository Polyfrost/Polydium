package org.polyfrost.polydium.client.perf

//? if >= 26.2 && < 26.3 {
/*import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK10
import org.lwjgl.vulkan.VkMemoryType
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPhysicalDeviceMemoryProperties

import java.util.Collections

@Suppress("CAN_BE_VAL") // the compiler misses writes that follow in the same init block
class TransientHeapPlacement(physicalDevice: VkPhysicalDevice, deviceMemoryForStaging: Boolean) {
    private val typeToHeap = IntArray(VK10.VK_MAX_MEMORY_TYPES)

    private val cpuHeap: Int

    private val gpuHeap: Int

    init {
        val stack = MemoryStack.stackPush()
        try {
            val properties = VkPhysicalDeviceMemoryProperties.calloc(stack)
            VK10.vkGetPhysicalDeviceMemoryProperties(physicalDevice, properties)

            var gpu = -1
            var gpuSize = -1L
            for (i in 0 until properties.memoryHeapCount()) {
                if ((properties.memoryHeaps(i).flags() and VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) != 0 && properties.memoryHeaps(i).size() >= gpuSize) {
                    gpu = i
                    gpuSize = properties.memoryHeaps(i).size()
                }
            }

            var cpu = if (deviceMemoryForStaging) gpu else -1
            for (i in 0 until properties.memoryTypeCount()) {
                val type = properties.memoryTypes(i)
                this.typeToHeap[i] = type.heapIndex()

                if (cpu == -1 && (type.propertyFlags() and HOST_VISIBLE_COHERENT) == HOST_VISIBLE_COHERENT
                        && (properties.memoryHeaps(type.heapIndex()).flags() and VK10.VK_MEMORY_HEAP_DEVICE_LOCAL_BIT) == 0) {
                    cpu = type.heapIndex()
                }
            }

            this.cpuHeap = cpu
            this.gpuHeap = gpu
        } finally {
        stack.close()
        }
    }

    fun suboptimal(memoryType: Int, hostStaging: Boolean): Boolean {
        val expected = if (hostStaging) this.cpuHeap else this.gpuHeap
        return expected != -1 && this.typeToHeap[memoryType] != expected
    }

    companion object {
        @JvmField val SUBOPTIMAL: MutableSet<Any> = Collections.synchronizedSet(ReferenceOpenHashSet())

        private const val HOST_VISIBLE_COHERENT = VK10.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT or VK10.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT
    }
}
*///?}
