package org.polyfrost.polydium.client.perf

//? if >= 1.21.11 {
import net.fabricmc.loader.api.FabricLoader
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPresentInfoKHR
import org.lwjgl.vulkan.VkQueue
import org.lwjgl.vulkan.VkSubmitInfo2
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR
import org.polyfrost.polydium.api.PolydiumVulkanHooks

object VulkanHooks {
    private val HOOKS = FabricLoader.getInstance()
        .getEntrypoints(PolydiumVulkanHooks.ENTRYPOINT, PolydiumVulkanHooks::class.java)
        .toTypedArray()

    @JvmStatic fun beforeCreateDevice(physicalDevice: VkPhysicalDevice, info: VkDeviceCreateInfo, stack: MemoryStack) {
        for (hooks in HOOKS)
            hooks.beforeCreateDevice(physicalDevice, info, stack)
    }

    @JvmStatic fun beforeCreateSwapchain(device: VkDevice, info: VkSwapchainCreateInfoKHR, stack: MemoryStack) {
        for (hooks in HOOKS)
            hooks.beforeCreateSwapchain(device, info, stack)
    }

    @JvmStatic fun afterCreateSwapchain(device: VkDevice, swapchain: Long, stack: MemoryStack) {
        for (hooks in HOOKS)
            hooks.afterCreateSwapchain(device, swapchain, stack)
    }

    @JvmStatic fun beforeDestroySwapchain(device: VkDevice, swapchain: Long) {
        for (hooks in HOOKS)
            hooks.beforeDestroySwapchain(device, swapchain)
    }

    @JvmStatic fun beforeQueueSubmit(queue: VkQueue, submits: VkSubmitInfo2.Buffer, stack: MemoryStack) {
        for (hooks in HOOKS)
            hooks.beforeQueueSubmit(queue, submits, stack)
    }

    @JvmStatic fun beforePresent(queue: VkQueue, info: VkPresentInfoKHR, stack: MemoryStack) {
        for (hooks in HOOKS)
            hooks.beforePresent(queue, info, stack)
    }

    @JvmStatic fun afterPresent(queue: VkQueue, info: VkPresentInfoKHR, result: Int, stack: MemoryStack) {
        for (hooks in HOOKS)
            hooks.afterPresent(queue, info, result, stack)
    }

    @JvmStatic fun allowPresentThread(): Boolean {
        for (hooks in HOOKS)
            if (!hooks.allowPresentThread())
                return false

        return true
    }

    @JvmStatic fun frameHandedOff() {
        for (hooks in HOOKS)
            hooks.frameHandedOff()
    }

    @JvmStatic fun presentingHandedOffFrame() {
        for (hooks in HOOKS)
            hooks.presentingHandedOffFrame()
    }
}
//?}
