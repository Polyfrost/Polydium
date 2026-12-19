package org.polyfrost.polydium.compat;

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.EXTFullScreenExclusive;
import org.lwjgl.vulkan.VkSurfaceFullScreenExclusiveInfoEXT;
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR;
import org.polyfrost.polydium.client.PolydiumToggles;
//? if < 26.2
/*import org.polyfrost.polydium.vulkan.VulkanDevice;*/

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collection;
import java.util.Set;

public final class CwbBorderlessPresent {
    public static final String INSTANCE_EXTENSION = "VK_KHR_get_surface_capabilities2";
    public static final String DEVICE_EXTENSION = EXTFullScreenExclusive.VK_EXT_FULL_SCREEN_EXCLUSIVE_EXTENSION_NAME;
    private static final String EXACT_TYPE = "minecraft:windowed";

    public static volatile boolean instanceExtensionEnabled;
    public static volatile boolean deviceSupported;

    private static Field currentType;
    private static Method typeId;
    private static boolean broken;

    private CwbBorderlessPresent() {
    }

    public static void enableInstanceExtension(Set<String> available, Set<String> enabled) {
        instanceExtensionEnabled = Util.getPlatform() == Util.OS.WINDOWS && available.contains(INSTANCE_EXTENSION);
        if (instanceExtensionEnabled)
            enabled.add(INSTANCE_EXTENSION);
    }

    public static void enableDeviceExtension(Collection<String> enabled, boolean available) {
        deviceSupported = instanceExtensionEnabled && available;
        if (deviceSupported)
            enabled.add(DEVICE_EXTENSION);
    }

    public static void invalidateSurface() {
        //? if >= 26.2 {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null)
            minecraft.invalidateSurfaceConfiguration();
        //?} else {
        /*if (VulkanDevice.active != null)
            VulkanDevice.active.markSurfaceResized();
        *///?}
    }

    public static void chainSwapchain(VkSwapchainCreateInfoKHR info) {
        if (!PolydiumToggles.captureFriendlyBorderless || !deviceSupported || !exactBorderless())
            return;

        VkSurfaceFullScreenExclusiveInfoEXT exclusive = VkSurfaceFullScreenExclusiveInfoEXT.calloc(MemoryStack.stackGet())
                .sType$Default()
                .pNext(info.pNext())
                .fullScreenExclusive(EXTFullScreenExclusive.VK_FULL_SCREEN_EXCLUSIVE_DISALLOWED_EXT);
        info.pNext(exclusive.address());
    }

    private static boolean exactBorderless() {
        if (broken)
            return false;
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft != null ? minecraft.getWindow() : null;
        if (window == null)
            return false;
        try {
            if (currentType == null) {
                currentType = Window.class.getDeclaredField("currentFullscreenType");
                currentType.setAccessible(true);
                typeId = Class.forName("dev.kirant.cwb.FullscreenType").getMethod("id");
            }
            Object type = currentType.get(window);
            return type != null && EXACT_TYPE.equals(typeId.invoke(type));
        } catch (Throwable t) {
            broken = true;
            return false;
        }
    }
}
//?}
