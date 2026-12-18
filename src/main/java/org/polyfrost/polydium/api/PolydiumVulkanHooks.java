package org.polyfrost.polydium.api;

//? if >= 1.21.11 {
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkDeviceCreateInfo;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPresentInfoKHR;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSubmitInfo2;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;

/**
 * Callbacks around the Vulkan calls Polydium makes itself, for mods that need to extend them without mixing into Polydium.
 *
 * <p>Implementations are listed under the {@value #ENTRYPOINT} entrypoint in {@code fabric.mod.json}. Polydium loads them the first time it
 * needs them, so the entrypoint can be declared even when Polydium is an optional dependency.
 *
 * <p>Polydium makes these calls in two places:
 * <ul>
 *     <li>its backported Vulkan backend on Minecraft 1.21.11 and 26.1, where every callback fires;</li>
 *     <li>its present thread on every version with Vulkan, which submits and presents frames off the render thread. On Minecraft 26.2 and
 *     above, only {@link #beforePresent}, {@link #afterPresent}, {@link #allowPresentThread}, {@link #frameHandedOff} and
 *     {@link #presentingHandedOffFrame} fire; hook the vanilla backend directly for the rest.</li>
 * </ul>
 *
 * <p>Callbacks run on the thread making the Vulkan call, which is the render thread unless stated otherwise. Structs passed in may be
 * extended with allocations from the given {@code stack}, which stays valid until the Vulkan call returns.
 */
public interface PolydiumVulkanHooks {
    String ENTRYPOINT = "polydium-vulkan";

    /** Before {@code vkCreateDevice}, to enable extra extensions or chain feature structs onto {@code info}. */
    default void beforeCreateDevice(VkPhysicalDevice physicalDevice, VkDeviceCreateInfo info, MemoryStack stack) {
    }

    /** Before {@code vkCreateSwapchainKHR}. */
    default void beforeCreateSwapchain(VkDevice device, VkSwapchainCreateInfoKHR info, MemoryStack stack) {
    }

    /** After {@code vkCreateSwapchainKHR} succeeded. */
    default void afterCreateSwapchain(VkDevice device, long swapchain, MemoryStack stack) {
    }

    /** Before {@code vkDestroySwapchainKHR}, once the device has finished using the swapchain. */
    default void beforeDestroySwapchain(VkDevice device, long swapchain) {
    }

    /** Before {@code vkQueueSubmit2KHR}. Runs on the present thread for frames handed off to it. */
    default void beforeQueueSubmit(VkQueue queue, VkSubmitInfo2.Buffer submits, MemoryStack stack) {
    }

    /** Before {@code vkQueuePresentKHR}. Runs on the present thread for frames handed off to it. */
    default void beforePresent(VkQueue queue, VkPresentInfoKHR info, MemoryStack stack) {
    }

    /** After {@code vkQueuePresentKHR} returned {@code result}. Runs on the present thread for frames handed off to it. */
    default void afterPresent(VkQueue queue, VkPresentInfoKHR info, int result, MemoryStack stack) {
    }

    /**
     * Whether the frame about to be submitted may be handed off to the present thread. Returning {@code false} keeps its submit and present
     * on the render thread.
     */
    default boolean allowPresentThread() {
        return true;
    }

    /**
     * After the present thread has finished the previous frame, as the next frame's submit and present are handed off. The frame may still be
     * submitted and presented right after on the render thread instead.
     */
    default void frameHandedOff() {
    }

    /** On the present thread, before it submits and presents the frame last handed off. */
    default void presentingHandedOffFrame() {
    }
}
//?}
