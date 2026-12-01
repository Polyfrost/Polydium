package org.polyfrost.polydium.client.perf;

//? if >= 26.3 {
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTFullScreenExclusive;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.lwjgl.vulkan.VkSurfaceFullScreenExclusiveInfoEXT;
import org.polyfrost.polydium.client.PolydiumToggles;

public final class BorderlessPresent {
    public static final String INSTANCE_EXTENSION = "VK_KHR_get_surface_capabilities2";

    public static volatile boolean deviceSupported;

    private BorderlessPresent() {
    }

    public static void chainSwapchain(VkSwapchainCreateInfoKHR info) {
        if (!deviceSupported || !PolydiumToggles.experimentalBorderless || isExclusiveFullscreen())
            return;

        VkSurfaceFullScreenExclusiveInfoEXT exclusive = VkSurfaceFullScreenExclusiveInfoEXT.calloc(MemoryStack.stackGet())
            .sType$Default()
            .pNext(info.pNext())
            .fullScreenExclusive(EXTFullScreenExclusive.VK_FULL_SCREEN_EXCLUSIVE_DISALLOWED_EXT);
        info.pNext(exclusive.address());
    }

    private static boolean isExclusiveFullscreen() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null)
            return true;

        Window window = minecraft.getWindow();
        return window == null || window.isExclusiveFullscreen();
    }
}
//?}
