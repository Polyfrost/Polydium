package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTFullScreenExclusive;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.lwjgl.vulkan.VkSurfaceFullScreenExclusiveInfoEXT;

public final class BorderlessPresent {
    public static final String INSTANCE_EXTENSION = "VK_KHR_get_surface_capabilities2";

    public static volatile boolean instanceExtensionEnabled;
    public static volatile boolean deviceSupported;
    public static volatile boolean vulkanDeviceUnsupported;
    public static volatile boolean exactBorderless;

    private BorderlessPresent() {
    }

    public static void chainSwapchain(VkSwapchainCreateInfoKHR info) {
        if (!deviceSupported || !exactBorderless)
            return;

        VkSurfaceFullScreenExclusiveInfoEXT exclusive = VkSurfaceFullScreenExclusiveInfoEXT.calloc(MemoryStack.stackGet())
            .sType$Default()
            .pNext(info.pNext())
            .fullScreenExclusive(EXTFullScreenExclusive.VK_FULL_SCREEN_EXCLUSIVE_DISALLOWED_EXT);
        info.pNext(exclusive.address());
    }
}
//?}
