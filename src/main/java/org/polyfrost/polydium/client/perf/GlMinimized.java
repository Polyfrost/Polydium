package org.polyfrost.polydium.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.Minecraft;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.User32;
//? if >= 26.3 {
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
//?} else {
/*import org.lwjgl.glfw.GLFWNativeWin32;
*///?}

public final class GlMinimized {
    public static final boolean WINDOWS = Platform.get() == Platform.WINDOWS;

    private static long hwnd;

    private GlMinimized() {
    }

    public static boolean isMinimized() {
        if (!WINDOWS)
            return false;

        if (hwnd == 0L)
            hwnd = findHwnd(Minecraft.getInstance().getWindow().handle());

        return hwnd != 0L && User32.IsIconic(hwnd);
    }

    private static long findHwnd(long window) {
        //? if >= 26.3 {
        int properties = SDLVideo.SDL_GetWindowProperties(window);
        return properties == 0 ? 0L : SDLProperties.SDL_GetPointerProperty(properties, SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER, 0L);
        //?} else {
        /*return GLFWNativeWin32.glfwGetWin32Window(window);
        *///?}
    }
}
//?}
