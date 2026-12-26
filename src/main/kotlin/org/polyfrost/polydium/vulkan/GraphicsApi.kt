package org.polyfrost.polydium.vulkan

import net.minecraft.client.OptionInstance
import net.minecraft.client.gui.components.Tooltip
import net.minecraft.network.chat.CommonComponents
import net.minecraft.network.chat.Component
import net.minecraft.util.StringRepresentable
import org.polyfrost.polydium.client.VulkanAvailability
import org.polyfrost.polydium.client.VulkanPrompt
import org.polyfrost.polydium.early.EarlyVulkan

enum class GraphicsApi(private val id: String) : StringRepresentable {
    DEFAULT("default"),
    OPENGL("opengl"),
    VULKAN("vulkan");

    override fun getSerializedName(): String = id

    companion object {
        private val STARTUP = byName(EarlyVulkan.graphicsApi())

        @JvmField val OPTION = OptionInstance(
            "options.graphicsApi",
            { value ->
                val lines = ArrayList<Component>()
                if (value != STARTUP) {
                    lines.add(Component.translatable("options.needsRestart"))
                    lines.add(CommonComponents.EMPTY)
                }
                lines.add(Component.translatable("options.graphicsApi.tooltip"))
                if (value == VULKAN) {
                    lines.add(CommonComponents.EMPTY)
                    lines.add(VulkanAvailability.vulkanTooltip())
                }
                Tooltip.create(CommonComponents.joinLines(lines))
            },
            { _, value -> Component.translatable("options.graphicsApi.${value.id}") },
            OptionInstance.Enum(entries, StringRepresentable.fromEnum { GraphicsApi.entries.toTypedArray() }),
            STARTUP,
            { value ->
                EarlyVulkan.playerPickedGraphicsApi()
                EarlyVulkan.setGraphicsApi(value.id)
                VulkanPrompt.saved(value.id)
            }
        )

        private fun byName(name: String): GraphicsApi {
            for (api in entries)
                if (api.id == name)
                    return api
            return DEFAULT
        }
    }
}
