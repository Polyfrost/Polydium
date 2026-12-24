package org.polyfrost.polydium.api

//? if >= 1.21.11 {
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.VkDevice
import org.lwjgl.vulkan.VkDeviceCreateInfo
import org.lwjgl.vulkan.VkPhysicalDevice
import org.lwjgl.vulkan.VkPresentInfoKHR
import org.lwjgl.vulkan.VkQueue
import org.lwjgl.vulkan.VkSubmitInfo2
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR

/**
 * Callbacks around the Vulkan calls Polydium makes itself, for mods that need to extend them without mixing into Polydium.
 *
 * Implementations are listed under the [ENTRYPOINT] entrypoint in `fabric.mod.json`. Polydium loads them the first time it
 * needs them, so the entrypoint can be declared even when Polydium is an optional dependency.
 *
 * The interface does not exist below Minecraft 1.21.11. Polydium makes these calls in two places:
 * - its backported Vulkan backend on Minecraft 1.21.11 and 26.1, where every callback fires;
 * - its present thread on every version with Vulkan, which submits and presents frames off the render thread. On Minecraft 26.2 and
 *   above, only [beforePresent], [afterPresent], [allowPresentThread], [frameHandedOff] and
 *   [presentingHandedOffFrame] fire; hook the vanilla backend directly for the rest.
 *
 * Callbacks run on the thread making the Vulkan call, which is the render thread unless stated otherwise. Structs passed in may be
 * extended with allocations from the given `stack`, which stays valid until the Vulkan call returns.
 */
public interface PolydiumVulkanHooks {
    /**
     * Before `vkCreateDevice`, to enable extra extensions or chain feature structs onto `info`.
     */
    public fun beforeCreateDevice(physicalDevice: VkPhysicalDevice, info: VkDeviceCreateInfo, stack: MemoryStack) {
    }

    /**
     * Before `vkCreateSwapchainKHR`.
     */
    public fun beforeCreateSwapchain(device: VkDevice, info: VkSwapchainCreateInfoKHR, stack: MemoryStack) {
    }

    /**
     * After `vkCreateSwapchainKHR` succeeded.
     */
    public fun afterCreateSwapchain(device: VkDevice, swapchain: Long, stack: MemoryStack) {
    }

    /**
     * Before `vkDestroySwapchainKHR`, once the device has finished using the swapchain.
     */
    public fun beforeDestroySwapchain(device: VkDevice, swapchain: Long) {
    }

    /**
     * Before `vkQueueSubmit2KHR`. Runs on the present thread for frames handed off to it.
     */
    public fun beforeQueueSubmit(queue: VkQueue, submits: VkSubmitInfo2.Buffer, stack: MemoryStack) {
    }

    /**
     * Before `vkQueuePresentKHR`. Runs on the present thread for frames handed off to it.
     */
    public fun beforePresent(queue: VkQueue, info: VkPresentInfoKHR, stack: MemoryStack) {
    }

    /**
     * After `vkQueuePresentKHR` returned `result`. Runs on the present thread for frames handed off to it.
     */
    public fun afterPresent(queue: VkQueue, info: VkPresentInfoKHR, result: Int, stack: MemoryStack) {
    }

    /**
     * Whether the frame about to be submitted may be handed off to the present thread. Returning `false` keeps its submit and present
     * on the render thread.
     */
    public fun allowPresentThread(): Boolean = true

    /**
     * After the present thread has finished the previous frame, as the next frame's submit and present are handed off. The frame may still be
     * submitted and presented right after on the render thread instead.
     */
    public fun frameHandedOff() {
    }

    /**
     * On the present thread, before it submits and presents the frame last handed off.
     */
    public fun presentingHandedOffFrame() {
    }

    public companion object {
        /**
         * The entrypoint key in `fabric.mod.json` that implementations are listed under.
         */
        public const val ENTRYPOINT: String = "polydium-vulkan"
    }
}
//?}
