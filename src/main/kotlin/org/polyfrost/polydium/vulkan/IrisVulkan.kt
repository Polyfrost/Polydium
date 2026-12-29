package org.polyfrost.polydium.vulkan

import com.mojang.blaze3d.platform.InputConstants
import net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
//? if >= 26.1 {
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
//?} else
/*import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper*/
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ConfirmScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.network.chat.Component
import org.polyfrost.polydium.mixin.PolydiumMixinPlugin

import java.lang.reflect.Field

object IrisVulkan {
    @JvmStatic fun init() {
        if (!IrisVulkanGate.placeholder())
            return
        val keybind = /*? if >= 26.1 {*/KeyMappingHelper.registerKeyMapping/*?} else {*//*KeyBindingHelper.registerKeyBinding*//*?}*/(KeyMapping("iris.keybind.shaderPackSelection", InputConstants.Type.KEYSYM, 73,
            irisKeybindCategory()))
        ClientTickEvents.END_CLIENT_TICK.register { mc ->
            if (keybind.consumeClick())
                mc.setScreen(placeholder(null))
        }
    }

    @JvmStatic private fun irisKeybindCategory(): KeyMapping.Category {
        try {
            val field = Class.forName("net.irisshaders.iris.Iris").getDeclaredField("irisKeybindCategory")
            field.setAccessible(true)
            return field.get(null) as KeyMapping.Category
        } catch (e: ReflectiveOperationException) {
            throw IllegalStateException("Cannot find Iris keybind category", e)
        }
    }

    @JvmStatic fun placeholder(parent: Screen?): Screen {
        val mc = Minecraft.getInstance()
        return ConfirmScreen({ yes ->
            if (yes) {
                GraphicsApi.OPTION.set(GraphicsApi.OPENGL)
                if (mc.isLocalServer)
                    mc.singleplayerServer?.halt(true)
                mc.disconnectWithSavingScreen()
                mc.stop()
            } else {
                mc.setScreen(parent)
            }
        }, Component.literal("Iris"), Component.literal("Iris cannot run when using Vulkan. Would you like to switch to OpenGL?\nThis will close your game."),
            Component.literal("Switch"), Component.literal("Return"))
    }

    @JvmStatic fun selectGraphicsApi(value: GraphicsApi) {
        val mc = Minecraft.getInstance()
        if (PolydiumMixinPlugin.VULKAN_BLOCKERS != null || IrisVulkanGate.applied || VulkanActive.active || IrisVulkanGate.PORT || value != GraphicsApi.VULKAN || !FabricLoader.getInstance().isModLoaded("iris")) {
            GraphicsApi.OPTION.set(value)
            return
        }
        val s = mc.screen
        mc.setScreen(ConfirmScreen({ yes ->
            if (yes) {
                GraphicsApi.OPTION.set(value)
                mc.setScreen(s)
            } else {
                s?.onClose()
                mc.setScreen(VideoSettingsScreen.createScreen(mc.screen))
            }
        }, Component.literal("Iris"), Component.literal("Setting the backend to Vulkan will remove your ability to use shaders.\nWould you like to proceed?")))
    }
}
