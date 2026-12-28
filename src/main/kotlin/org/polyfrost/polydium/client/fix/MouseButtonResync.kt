package org.polyfrost.polydium.client.fix

import com.mojang.blaze3d.platform.InputConstants
import net.minecraft.client.KeyMapping
//? if >= 26.3 {
import org.lwjgl.sdl.SDLMouse
//?} else {
/*import net.minecraft.client.Minecraft
import org.lwjgl.glfw.GLFW
*///?}

object MouseButtonResync {
    private var screenPresses = 0

    @JvmStatic fun pressed(button: Int, onScreen: Boolean) {
        val bit = 1 shl button
        screenPresses = if (onScreen) screenPresses or bit else screenPresses and bit.inv()
    }

    @JvmStatic fun run() {
        //? if >= 26.3 {
        val buttons = SDLMouse.SDL_GetMouseState(null, null)
        //?} else if >= 1.21.10 {
        /*val window = Minecraft.getInstance().window.handle()
        *///?} else
        /*val window = Minecraft.getInstance().window.window*/
        for (mapping in KeyMapping.ALL.values) {
            val key = mapping.key
            if (key.type != InputConstants.Type.MOUSE)
                continue
            if (screenPresses and (1 shl key.value) != 0)
                continue
            //? if >= 26.3 {
            mapping.setDown((buttons and (1 shl (key.value - 1))) != 0)
            //?} else
            /*mapping.setDown(GLFW.glfwGetMouseButton(window, key.value) == GLFW.GLFW_PRESS)*/
        }
    }
}
