package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import net.minecraft.client.Minecraft;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.User32;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
//? if >= 26.3 {
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
//?} else {
/*import org.lwjgl.glfw.GLFWNativeWin32;
*///?}
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.renderpearl.api.textures.GpuTextureView;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlMinimizedPresent {
    @Unique
    private static final boolean polydium$windows = Platform.get() == Platform.WINDOWS;

    @Unique
    private static long polydium$hwnd;

    //? if >= 26.3 {
    @WrapMethod(method = "presentTexture")
    private void polydium$skipPresentWhileMinimized(long surface, GpuTextureView texture, int width, int height, Operation<Void> original) {
        if (!polydium$minimized())
            original.call(surface, texture, width, height);
    }
    //?} else if = 26.2 {
    /*@WrapMethod(method = "presentTexture")
    private void polydium$skipPresentWhileMinimized(GpuTextureView texture, int width, int height, Operation<Void> original) {
        if (!polydium$minimized())
            original.call(texture, width, height);
    }
    *///?} else {
    /*@WrapMethod(method = "presentTexture")
    private void polydium$skipPresentWhileMinimized(GpuTextureView texture, Operation<Void> original) {
        if (!polydium$minimized())
            original.call(texture);
    }
    *///?}

    @Unique
    private static boolean polydium$minimized() {
        if (!polydium$windows)
            return false;

        if (polydium$hwnd == 0L)
            polydium$hwnd = polydium$findHwnd(Minecraft.getInstance().getWindow().handle());

        return polydium$hwnd != 0L && User32.IsIconic(polydium$hwnd);
    }

    @Unique
    private static long polydium$findHwnd(long window) {
        //? if >= 26.3 {
        int properties = SDLVideo.SDL_GetWindowProperties(window);
        return properties == 0 ? 0L : SDLProperties.SDL_GetPointerProperty(properties, SDLVideo.SDL_PROP_WINDOW_WIN32_HWND_POINTER, 0L);
        //?} else {
        /*return GLFWNativeWin32.glfwGetWin32Window(window);
        *///?}
    }
}
//?}
