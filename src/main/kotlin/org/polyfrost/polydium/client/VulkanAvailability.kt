package org.polyfrost.polydium.client

//? if >= 1.21.11 {
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
import org.lwjgl.vulkan.VK10
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanBackend
//?} else
/*import org.polyfrost.polydium.vulkan.VulkanBackend*/
//? if < 26.1
/*import org.polyfrost.polydium.compat.Mods*/

object VulkanAvailability {
    private var checked = false
    private var unavailableReason: String? = null
    private var discrete = false

    @JvmStatic fun record(reason: String?) {
        checked = true
        unavailableReason = reason
    }

    // Why the Vulkan backend can't start on this machine, or null if it can. Probes once, and only before the window
    // exists: creating a Vulkan instance under a current GL context can break that context on some drivers
    @JvmStatic fun probe(): String? {
        if (!checked) {
            //? if < 26.1 {
            /*// CatLean's 1.21.11 build drives GlRenderPass internals directly, so it crashes on Vulkan
            if (Mods.loaded("catlean")) {
                record("CatLean only supports OpenGL")
                return unavailableReason
            }
            *///?}
            try {
                val unavailable = VulkanBackend.checkBackendAvailable()
                record(if (unavailable == null) null else unavailable.message)
            } catch (t: Throwable) {
                record(t.toString())
            }
        }

        return unavailableReason
    }

    @JvmStatic fun recordDevice(vkDeviceType: Int) {
        discrete = vkDeviceType == VK10.VK_PHYSICAL_DEVICE_TYPE_DISCRETE_GPU
    }

    @JvmStatic fun discreteGpuAvailable(): Boolean = available() && discrete

    @JvmStatic fun available(): Boolean = checked && unavailableReason == null

    @JvmStatic fun unavailableLine(): Component? {
        val reason = unavailableReason ?: return null
        return Component.translatable("options.graphicsApi.tooltip.vulkanUnavailable", reason).withStyle(ChatFormatting.RED)
    }

    @JvmStatic fun vulkanTooltip(): Component {
        val tooltip = Component.translatable("options.graphicsApi.tooltip.vulkan")
        val unavailable = unavailableLine()
        return if (unavailable == null) tooltip else CommonComponents.joinLines(tooltip, CommonComponents.EMPTY, unavailable)
    }
}
//?}
