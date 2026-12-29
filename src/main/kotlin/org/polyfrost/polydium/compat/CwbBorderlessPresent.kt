package org.polyfrost.polydium.compat

import org.polyfrost.polydium.client.minecraftOrNull

//? if >= 1.21.11 {
import com.mojang.blaze3d.platform.Window
import net.minecraft.client.Minecraft
import net.minecraft.util.Util
import org.lwjgl.system.MemoryStack
import org.lwjgl.vulkan.EXTFullScreenExclusive
import org.lwjgl.vulkan.VkSurfaceFullScreenExclusiveInfoEXT
import org.lwjgl.vulkan.VkSwapchainCreateInfoKHR
import org.polyfrost.polydium.client.PolydiumToggles
//? if < 26.2
/*import org.polyfrost.polydium.vulkan.VulkanDevice*/

import java.lang.reflect.Field
import java.lang.reflect.Method

object CwbBorderlessPresent {
    const val INSTANCE_EXTENSION = "VK_KHR_get_surface_capabilities2"
    const val DEVICE_EXTENSION = EXTFullScreenExclusive.VK_EXT_FULL_SCREEN_EXCLUSIVE_EXTENSION_NAME
    private const val EXACT_TYPE = "minecraft:windowed"

    @Volatile @JvmField var instanceExtensionEnabled = false

    @Volatile @JvmField var deviceSupported = false

    private var currentType: Field? = null
    private var typeId: Method? = null
    private var broken = false

    @JvmStatic fun enableInstanceExtension(available: Set<String>, enabled: MutableSet<String>) {
        instanceExtensionEnabled = Util.getPlatform() == Util.OS.WINDOWS && available.contains(INSTANCE_EXTENSION)
        if (instanceExtensionEnabled)
            enabled.add(INSTANCE_EXTENSION)
    }

    @JvmStatic fun enableDeviceExtension(enabled: MutableCollection<String>, available: Boolean) {
        deviceSupported = instanceExtensionEnabled && available
        if (deviceSupported)
            enabled.add(DEVICE_EXTENSION)
    }

    @JvmStatic fun invalidateSurface() {
        //? if >= 26.2 {
        minecraftOrNull()?.invalidateSurfaceConfiguration()
        //?} else {
        /*VulkanDevice.active?.markSurfaceResized()
        *///?}
    }

    @JvmStatic fun chainSwapchain(info: VkSwapchainCreateInfoKHR) {
        if (!PolydiumToggles.captureFriendlyBorderless || !deviceSupported || !exactBorderless())
            return

        val exclusive = VkSurfaceFullScreenExclusiveInfoEXT.calloc(MemoryStack.stackGet())
            .`sType$Default`()
            .pNext(info.pNext())
            .fullScreenExclusive(EXTFullScreenExclusive.VK_FULL_SCREEN_EXCLUSIVE_DISALLOWED_EXT)
        info.pNext(exclusive.address())
    }

    private fun exactBorderless(): Boolean {
        if (broken)
            return false
        val window = minecraftOrNull()?.window ?: return false
        try {
            val field = currentType ?: Window::class.java.getDeclaredField("currentFullscreenType").also {
                it.isAccessible = true
                typeId = Class.forName("dev.kirant.cwb.FullscreenType").getMethod("id")
                currentType = it
            }
            val type = field.get(window)
            return type != null && EXACT_TYPE == typeId?.invoke(type)
        } catch (ignored: Throwable) {
            broken = true
            return false
        }
    }
}
//?}
