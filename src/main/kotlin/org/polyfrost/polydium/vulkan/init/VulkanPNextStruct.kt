package org.polyfrost.polydium.vulkan.init

import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.system.Pointer
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2

@JvmRecord data class VulkanPNextStruct(val sType: Int, val structSize: Int) {
    fun findOrCreateStructInPNextChain(properties2: VkPhysicalDeviceProperties2, stack: MemoryStack): Long = this.findOrCreateStructInPNextChain(properties2.address(), stack)

    fun findOrCreateStructInPNextChain(features2: VkPhysicalDeviceFeatures2, stack: MemoryStack): Long = this.findOrCreateStructInPNextChain(features2.address(), stack)

    fun findOrCreateStructInPNextChain(pNextChain: Long, stack: MemoryStack): Long {
        val foundStruct = findStructInPNextChain(pNextChain, this.sType)
        if (foundStruct != 0L) {
            return foundStruct
        } else {
            val newStruct = stack.ncalloc(Pointer.POINTER_SIZE, 1, this.structSize)
            VkPhysicalDeviceProperties2.nsType(newStruct, this.sType)
            VkPhysicalDeviceProperties2.npNext(newStruct, VkPhysicalDeviceProperties2.npNext(pNextChain))
            VkPhysicalDeviceProperties2.npNext(pNextChain, newStruct)
            return newStruct
        }
    }

    fun findStructInPNextChain(pNextChain: Long): Long = findStructInPNextChain(pNextChain, this.sType)

    private fun findStructInPNextChain(initialPNextChain: Long, sType: Int): Long {
        var pNextChain = initialPNextChain
        while (pNextChain != 0L) {
            if (VkPhysicalDeviceProperties2.nsType(pNextChain) == sType) {
                return pNextChain
            }

            pNextChain = MemoryUtil.memGetAddress(pNextChain + VkDeviceCreateInfo.PNEXT)
        }

        return 0L
    }
}
