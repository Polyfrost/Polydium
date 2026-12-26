package org.polyfrost.polydium.vulkan.init

import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2

class VulkanFeature(private val struct: VulkanPNextStruct, private val name: String, offset: Long) {
    private val offset = if (struct.sType == 1000059000) offset + VkPhysicalDeviceFeatures2.FEATURES else offset

    fun struct(): VulkanPNextStruct = this.struct

    fun name(): String = this.name

    fun offset(): Long = this.offset

    override fun equals(other: Any?): Boolean = other is VulkanFeature && this.struct == other.struct && this.name == other.name && this.offset == other.offset

    override fun hashCode(): Int = 31 * (31 * this.struct.hashCode() + this.name.hashCode()) + this.offset.hashCode()

    override fun toString(): String = "VulkanFeature[struct=$struct, name=$name, offset=$offset]"

    fun get(features2: VkPhysicalDeviceFeatures2): Boolean = this.get(features2.address())

    fun get(pNextChain: Long): Boolean {
        val structAddr = this.struct.findStructInPNextChain(pNextChain)
        return if (structAddr == 0L) false else MemoryUtil.memGetInt(structAddr + this.offset) != 0
    }

    fun set(features2: VkPhysicalDeviceFeatures2, value: Boolean): Boolean = this.set(features2.address(), value)

    private fun set(pNextChain: Long, value: Boolean): Boolean {
        val structAddr = this.struct.findStructInPNextChain(pNextChain)
        if (structAddr == 0L) {
            return false
        } else {
            MemoryUtil.memPutInt(structAddr + this.offset, if (value) 1 else 0)
            return true
        }
    }

    fun set(features2: VkPhysicalDeviceFeatures2, value: Boolean, stack: MemoryStack) {
        this.set(features2.address(), value, stack)
    }

    fun set(pNextChain: Long, value: Boolean, stack: MemoryStack) {
        val structAddr = this.struct.findOrCreateStructInPNextChain(pNextChain, stack)
        MemoryUtil.memPutInt(structAddr + this.offset, if (value) 1 else 0)
    }
}
