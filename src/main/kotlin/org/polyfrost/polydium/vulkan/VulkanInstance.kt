package org.polyfrost.polydium.vulkan

import com.mojang.renderpearl.api.device.BackendCreationException
import com.mojang.logging.LogUtils
import java.nio.IntBuffer
import net.minecraft.SharedConstants
import net.minecraft.util.Util
import org.polyfrost.polydium.compat.CwbBorderlessPresent
import org.lwjgl.PointerBuffer
import org.lwjgl.glfw.GLFWVulkan
import org.lwjgl.system.MemoryStack
import org.lwjgl.system.MemoryUtil
import org.lwjgl.vulkan.VK12
import org.lwjgl.vulkan.VkApplicationInfo
import org.lwjgl.vulkan.VkExtensionProperties
import org.lwjgl.vulkan.VkInstance
import org.lwjgl.vulkan.VkInstanceCreateInfo
import org.lwjgl.vulkan.VkLayerProperties
import org.lwjgl.vulkan.VkExtensionProperties.Buffer
import org.slf4j.Logger

@Suppress("CAN_BE_VAL") // the compiler misses writes that follow in the same init block
class VulkanInstance(debugVerbosity: Int, wantsDebugLabels: Boolean, validation: Boolean) : AutoCloseable {
    private val enabledExtensions: MutableSet<String> = HashSet()
    private val vkInstance: VkInstance
    private val debug: VulkanDebug

    init {
        val stack = MemoryStack.stackPush()

        try {
            val appInfo = VkApplicationInfo.calloc(stack)
                .`sType$Default`()
                .pApplicationName(stack.UTF8("Minecraft Java Edition"))
                .applicationVersion(APPLICATION_VERSION)
                .pEngineName(stack.UTF8("MinecraftJE"))
                .engineVersion(0)
                .apiVersion(VK12.VK_API_VERSION_1_2)
            val validationLayers = this.getSupportedValidationLayers()
            var debugLabels = wantsDebugLabels
            var requiredLayers: PointerBuffer? = null
            if (validation) {
                if (validationLayers.contains("VK_LAYER_KHRONOS_validation")) {
                    requiredLayers = stack.callocPointer(1)
                    requiredLayers.put(0, stack.ASCII("VK_LAYER_KHRONOS_validation"))
                    LOGGER.warn("Enabling Vulkan validation layers")
                    debugLabels = true
                } else {
                    LOGGER.warn("Vulkan validation layers requested but not found")
                }
            }

            val availableExtensions = this.getSupportedInstanceExtensions()
            val glfwExtensions = GLFWVulkan.glfwGetRequiredInstanceExtensions()
            if (glfwExtensions == null) {
                throw BackendCreationException("Failed to find the GLFW platform surface extensions")
            }

            while (glfwExtensions.remaining() > 0) {
                this.enabledExtensions.add(MemoryUtil.memUTF8(glfwExtensions.get()))
            }

            CwbBorderlessPresent.enableInstanceExtension(availableExtensions, this.enabledExtensions)

            this.debug = VulkanDebug.create(debugVerbosity, debugLabels, availableExtensions, this.enabledExtensions)
            val usePortability = availableExtensions.contains("VK_KHR_portability_enumeration") && Util.getPlatform() == Util.OS.OSX
            if (usePortability) {
                this.enabledExtensions.add("VK_KHR_portability_enumeration")
            }

            val enabledExtensionsBuffer = stack.callocPointer(this.enabledExtensions.size)

            for (name in this.enabledExtensions) {
                enabledExtensionsBuffer.put(stack.UTF8(name))
            }

            enabledExtensionsBuffer.flip()
            val instanceInfo = VkInstanceCreateInfo.calloc(stack)
                .`sType$Default`()
                .pApplicationInfo(appInfo)
                .ppEnabledLayerNames(requiredLayers)
                .ppEnabledExtensionNames(enabledExtensionsBuffer)
            if (usePortability) {
                instanceInfo.flags(1)
            }

            this.debug.chainCreateInfo(instanceInfo, stack)
            val pInstance = stack.callocPointer(1)
            VulkanUtils.throwIfFailure(
                VK12.vkCreateInstance(instanceInfo, null, pInstance), "Error creating instance"
            )
            this.vkInstance = VkInstance(pInstance.get(0), instanceInfo)
            this.debug.setup(this.vkInstance)
        } finally {
            stack.close()
        }
    }

    fun vkInstance(): VkInstance = this.vkInstance

    private fun getSupportedInstanceExtensions(): Set<String> {
        val instanceExtensions = HashSet<String>()
        val stack = MemoryStack.stackPush()

        try {
            val numExtensionsBuf = stack.callocInt(1)
            VulkanUtils.throwIfFailure(
                VK12.vkEnumerateInstanceExtensionProperties(null as String?, numExtensionsBuf, null),
                "Error enumerating instance extensions"
            )
            val numExtensions = numExtensionsBuf.get(0)
            val instanceExtensionsProps = VkExtensionProperties.calloc(numExtensions, stack)
            VulkanUtils.throwIfFailure(
                VK12.vkEnumerateInstanceExtensionProperties(null as String?, numExtensionsBuf, instanceExtensionsProps),
                "Error enumerating instance extensions"
            )

            for (i in 0 until numExtensions) {
                val props = instanceExtensionsProps.get(i)
                val extensionName = props.extensionNameString()
                instanceExtensions.add(extensionName)
            }
        } finally {
            stack.close()
        }

        return instanceExtensions
    }

    private fun getSupportedValidationLayers(): List<String> {
        val stack = MemoryStack.stackPush()

        val var11: Any
        try {
            val numLayersArr = stack.callocInt(1)
            VulkanUtils.throwIfFailure(
                VK12.vkEnumerateInstanceLayerProperties(numLayersArr, null),
                "Error enumerating validation layers"
            )
            val numLayers = numLayersArr.get(0)
            val propsBuf = VkLayerProperties.calloc(numLayers, stack)
            VulkanUtils.throwIfFailure(
                VK12.vkEnumerateInstanceLayerProperties(numLayersArr, propsBuf),
                "Error enumerating validation layers"
            )
            val supportedLayers = ArrayList<String>()

            for (i in 0 until numLayers) {
                val props = propsBuf.get(i)
                val layerName = props.layerNameString()
                supportedLayers.add(layerName)
            }

            var11 = supportedLayers
        } finally {
            stack.close()
        }

        return var11 as List<String>
    }

    override fun close() {
        this.debug.destroy(this.vkInstance)
        VK12.vkDestroyInstance(this.vkInstance, null)
    }

    fun getEnabledExtensions(): Set<String> = this.enabledExtensions

    fun debug(): VulkanDebug = this.debug

    companion object {
        private val LOGGER = LogUtils.getLogger()
        private val APPLICATION_VERSION = SharedConstants.getCurrentVersion().dataVersion().version()
    }
}
