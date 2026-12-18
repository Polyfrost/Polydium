package org.polyfrost.polydium.client.fix;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
//? if >= 26.3 {
import org.lwjgl.sdl.SDLMouse;
//?} else {
/*import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
*///?}
import org.polyfrost.polydium.mixin.client.fix.KeyMappingAccessor;

public final class MouseButtonResync {
    private MouseButtonResync() {
    }

    public static void run() {
        //? if >= 26.3 {
        int buttons = SDLMouse.SDL_GetMouseState(null, null);
        //?} else if >= 1.21.10 {
        /*long window = Minecraft.getInstance().getWindow().handle();
        *///?} else
        /*long window = Minecraft.getInstance().getWindow().getWindow();*/
        for (KeyMapping mapping : KeyMappingAccessor.polydium$all().values()) {
            InputConstants.Key key = ((KeyMappingAccessor) mapping).polydium$key();
            if (key.getType() != InputConstants.Type.MOUSE)
                continue;
            //? if >= 26.3 {
            mapping.setDown((buttons & (1 << (key.getValue() - 1))) != 0);
            //?} else
            /*mapping.setDown(GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS);*/
        }
    }
}
