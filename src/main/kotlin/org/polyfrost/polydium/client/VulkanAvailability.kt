package org.polyfrost.polydium.client

//? if >= 1.21.11 {
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
//? if >= 26.2 {
import com.mojang.renderpearl.backend.vulkan.VulkanBackend
//?} else
/*import org.polyfrost.polydium.vulkan.VulkanBackend*/
//? if < 26.2
/*import org.polyfrost.polydium.mixin.PolydiumMixinPlugin*/

object VulkanAvailability {
    private var checked = false
    private var unavailableReason: String? = null

    @JvmStatic fun record(reason: String?) {
        checked = true
        unavailableReason = reason
    }

    // Why the Vulkan backend can't start on this machine, or null if it can. Probes once, and only before the window
    // exists: creating a Vulkan instance under a current GL context can break that context on some drivers
    @JvmStatic fun probe(): String? {
        if (!checked) {
            //? if < 26.2 {
            /*if (PolydiumMixinPlugin.VULKAN_BLOCKERS != null) {
                record("incompatible with ${PolydiumMixinPlugin.VULKAN_BLOCKERS}")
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

    @JvmStatic fun available(): Boolean = checked && unavailableReason == null

    @JvmStatic fun unavailableLine(): Component? {
        //? if < 26.2 {
        /*val blockers = PolydiumMixinPlugin.VULKAN_BLOCKERS
        if (blockers != null)
            return Component.translatable("options.graphicsApi.tooltip.vulkanBlocked", blockers).withStyle(ChatFormatting.RED)
        *///?}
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
