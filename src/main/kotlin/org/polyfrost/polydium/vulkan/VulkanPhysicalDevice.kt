package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.device.BackendCreationException
import org.polyfrost.polydium.vulkan.compat.DeviceType
import it.unimi.dsi.fastutil.ints.Int2IntArrayMap
import it.unimi.dsi.fastutil.ints.Int2IntMap
import it.unimi.dsi.fastutil.ints.Int2IntMaps
import it.unimi.dsi.fastutil.ints.IntIntImmutablePair
import it.unimi.dsi.fastutil.ints.IntIntPair
import java.nio.IntBuffer
import java.util.Locale
import org.lwjgl.glfw.GLFWVulkan
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkExtensionProperties
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPhysicalDeviceDriverProperties
import org.lwjgl.vulkan.VkPhysicalDeviceFeatures2
import org.lwjgl.vulkan.VkPhysicalDeviceMultiDrawPropertiesEXT
import org.lwjgl.vulkan.VkPhysicalDeviceProperties
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2
import org.lwjgl.vulkan.VkPhysicalDeviceVulkan11Properties
import org.lwjgl.vulkan.VkQueueFamilyProperties
import org.lwjgl.vulkan.VkExtensionProperties.Buffer

@Suppress("CAN_BE_VAL") // the compiler misses writes that follow in the same init block
class VulkanPhysicalDevice(vkPhysicalDevice: VkPhysicalDevice) : AutoCloseable {
    private val vkPhysicalDevice: VkPhysicalDevice
    private val vkDeviceExtensions: Buffer
    private val vkPhysicalDeviceFeatures: VkPhysicalDeviceFeatures2
    private val vkPhysicalDeviceProperties: VkPhysicalDeviceProperties2
    private val vkPhysicalDeviceVulkan11Properties: VkPhysicalDeviceVulkan11Properties
    private val vkPhysicalDeviceDriverProperties: VkPhysicalDeviceDriverProperties
    private val vkPhysicalDeviceMultiDrawPropertiesEXT: VkPhysicalDeviceMultiDrawPropertiesEXT
    private val queueFamilyCreateInfoMap: Int2IntMap
    private val graphicsQueueFamilyAndIndex: IntIntPair?
    private val computeQueueFamilyAndIndex: IntIntPair?
    private val transferQueueFamilyAndIndex: IntIntPair?

    init {
        val stack = MemoryStack.stackPush()

        try {
            this.vkPhysicalDevice = vkPhysicalDevice
            val intBuffer = stack.callocInt(1)
            VulkanUtils.throwIfFailure(
                VK12.vkEnumerateDeviceExtensionProperties(vkPhysicalDevice, null as String?, intBuffer, null),
                "Failed to get number of device extension properties"
            )
            this.vkDeviceExtensions = VkExtensionProperties.calloc(intBuffer.get(0))
            VulkanUtils.throwIfFailure(
                VK12.vkEnumerateDeviceExtensionProperties(vkPhysicalDevice, null as String?, intBuffer, this.vkDeviceExtensions),
                "Failed to get extension properties"
            )
            this.vkPhysicalDeviceProperties = VkPhysicalDeviceProperties2.calloc().`sType$Default`()
            this.vkPhysicalDeviceVulkan11Properties = VkPhysicalDeviceVulkan11Properties.calloc().`sType$Default`()
            this.vkPhysicalDeviceDriverProperties = VkPhysicalDeviceDriverProperties.calloc().`sType$Default`()
            this.vkPhysicalDeviceMultiDrawPropertiesEXT = VkPhysicalDeviceMultiDrawPropertiesEXT.calloc().`sType$Default`()
            this.vkPhysicalDeviceProperties.pNext(this.vkPhysicalDeviceDriverProperties)
            this.vkPhysicalDeviceProperties.pNext(this.vkPhysicalDeviceVulkan11Properties)
            if (this.hasDeviceExtension("VK_EXT_multi_draw")) {
                this.vkPhysicalDeviceProperties.pNext(this.vkPhysicalDeviceMultiDrawPropertiesEXT)
            }

            VK12.vkGetPhysicalDeviceProperties2(vkPhysicalDevice, this.vkPhysicalDeviceProperties)
            VK12.vkGetPhysicalDeviceQueueFamilyProperties(vkPhysicalDevice, intBuffer, null)
            val vkQueueFamilyProps = VkQueueFamilyProperties.calloc(intBuffer.get(0), stack)
            VK12.vkGetPhysicalDeviceQueueFamilyProperties(vkPhysicalDevice, intBuffer, vkQueueFamilyProps)
            this.vkPhysicalDeviceFeatures = VkPhysicalDeviceFeatures2.calloc().`sType$Default`()
            VK12.vkGetPhysicalDeviceFeatures2(vkPhysicalDevice, this.vkPhysicalDeviceFeatures)
            var graphicsQueueFamily = -1
            var computeQueueFamily = -1
            var transferQueueFamily = -1
            var computeQueueFamilyBits = -1
            var transferQueueFamilyBits = -1
            val numQueueFamilies = vkQueueFamilyProps.capacity()

            for (i in 0 until numQueueFamilies) {
                var familyUsedQueues = 0
                val queueFamilyProperties = vkQueueFamilyProps.get(i)
                if (graphicsQueueFamily == -1
                    && VulkanUtils.hasAllBits(queueFamilyProperties.queueFlags(), 3)
                    && GLFWVulkan.glfwGetPhysicalDevicePresentationSupport(vkPhysicalDevice.instance, vkPhysicalDevice, i)) {
                    graphicsQueueFamily = i
                    familyUsedQueues++
                }

                if (queueFamilyProperties.queueCount() > familyUsedQueues) {
                    if (VulkanUtils.hasAllBits(queueFamilyProperties.queueFlags(), 2)
                        && (computeQueueFamily == -1 || Integer.bitCount(queueFamilyProperties.queueFlags()) <= Integer.bitCount(computeQueueFamilyBits))) {
                        computeQueueFamily = i
                        computeQueueFamilyBits = queueFamilyProperties.queueFlags()
                        familyUsedQueues++
                    }

                    if (queueFamilyProperties.queueCount() > familyUsedQueues
                        && VulkanUtils.hasAnyBit(queueFamilyProperties.queueFlags(), 7)
                        && (transferQueueFamily == -1 || Integer.bitCount(queueFamilyProperties.queueFlags()) <= Integer.bitCount(transferQueueFamilyBits))) {
                        transferQueueFamily = i
                        transferQueueFamilyBits = queueFamilyProperties.queueFlags()
                    }
                }
            }

            val familyMap = Int2IntArrayMap()
            val graphicsQueueIndex = familyMap.put(graphicsQueueFamily, familyMap[graphicsQueueFamily] + 1)
            val computeQueueIndex = familyMap.put(computeQueueFamily, familyMap[computeQueueFamily] + 1)
            val transferQueueIndex = familyMap.put(transferQueueFamily, familyMap[transferQueueFamily] + 1)
            familyMap.remove(-1)
            this.queueFamilyCreateInfoMap = Int2IntMaps.unmodifiable(familyMap)
            this.graphicsQueueFamilyAndIndex = if (graphicsQueueFamily == -1) null else IntIntImmutablePair(graphicsQueueFamily, graphicsQueueIndex)
            this.computeQueueFamilyAndIndex = if (computeQueueFamily == -1) null else IntIntImmutablePair(computeQueueFamily, computeQueueIndex)
            this.transferQueueFamilyAndIndex = if (transferQueueFamily == -1) null else IntIntImmutablePair(transferQueueFamily, transferQueueIndex)
        } finally {
            stack.close()
        }
    }

    override fun close() {
        this.vkPhysicalDeviceFeatures.free()
        this.vkDeviceExtensions.free()
        this.vkPhysicalDeviceMultiDrawPropertiesEXT.free()
        this.vkPhysicalDeviceVulkan11Properties.free()
        this.vkPhysicalDeviceDriverProperties.free()
        this.vkPhysicalDeviceProperties.free()
    }

    fun deviceName(): String = this.vkPhysicalDeviceProperties.properties().deviceNameString()

    fun vendorName(): String {
        val vendorId = this.vkPhysicalDeviceProperties.properties().vendorID()

        return when (vendorId) {
            4098, 4130 -> "AMD"
            4112 -> "IMGTEC"
            4203 -> "APPLE"
            4318, 4818 -> "NVIDIA"
            5045 -> "ARM"
            5140 -> "MICROSOFT"
            5348 -> "BROADCOM"
            5772, 6091, 6505, 20803 -> "QUALCOMM"
            32902 -> "INTEL"
            else -> String.format(Locale.ROOT, "0x%x", vendorId)
        }
    }

    fun vkPhysicalDevice(): VkPhysicalDevice = this.vkPhysicalDevice

    fun vkPhysicalDeviceProperties(): VkPhysicalDeviceProperties = this.vkPhysicalDeviceProperties.properties()

    fun vkPhysicalDeviceVulkan11Properties(): VkPhysicalDeviceVulkan11Properties = this.vkPhysicalDeviceVulkan11Properties

    fun vkPhysicalDeviceDriverProperties(): VkPhysicalDeviceDriverProperties = this.vkPhysicalDeviceDriverProperties

    fun vkPhysicalDeviceMultiDrawPropertiesEXT(): VkPhysicalDeviceMultiDrawPropertiesEXT = this.vkPhysicalDeviceMultiDrawPropertiesEXT

    fun supportsFillModeNonSolid(): Boolean = this.vkPhysicalDeviceFeatures.features().fillModeNonSolid()

    fun hasDeviceExtension(name: String): Boolean = this.vkDeviceExtensions.stream().anyMatch { e -> e.extensionNameString() == name }

    fun getMissingExtensions(required: Collection<String>): Set<String> {
        val remaining = HashSet<String>(required)

        for (extension in this.vkDeviceExtensions) {
            remaining.remove(extension.extensionNameString())
        }

        return remaining
    }

    fun queueFamilyCreateInfoMap(): Int2IntMap = this.queueFamilyCreateInfoMap

    fun graphicsQueueFamilyAndIndex(): IntIntPair? = this.graphicsQueueFamilyAndIndex

    fun computeQueueFamilyAndIndex(): IntIntPair? = this.computeQueueFamilyAndIndex

    fun transferQueueFamilyAndIndex(): IntIntPair? = this.transferQueueFamilyAndIndex

    fun driverInfo(): String {
        val apiVersion = this.vkPhysicalDeviceProperties.properties().apiVersion()
        val versionString = getStandardEncodingVersion(apiVersion)
        return String.format(Locale.ROOT, "%s %s %s", versionString, this.vkPhysicalDeviceDriverProperties.driverNameString(), this.vkPhysicalDeviceDriverProperties.driverInfoString())
    }

    fun deviceType(): DeviceType {
        return when (this.vkPhysicalDeviceProperties.properties().deviceType()) {
            1 -> DeviceType.INTEGRATED
            2 -> DeviceType.DISCRETE
            3 -> DeviceType.VIRTUAL
            4 -> DeviceType.CPU
            else -> DeviceType.OTHER
        }
    }

    private fun getStandardEncodingVersion(version: Int): String {
        val major = (version ushr 22) and 127
        val minor = (version ushr 12) and 1023
        val patch = version and 4095
        return String.format(Locale.ROOT, "%d.%d.%d", major, minor, patch)
    }
}
