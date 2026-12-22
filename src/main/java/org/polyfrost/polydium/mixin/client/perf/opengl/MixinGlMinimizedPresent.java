package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 1.21.11 {
import net.minecraft.client.Minecraft;
import org.lwjgl.system.Platform;
import org.lwjgl.system.windows.User32;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >= 26.3 {
import org.lwjgl.sdl.SDLProperties;
import org.lwjgl.sdl.SDLVideo;
//?} else {
/*import org.lwjgl.glfw.GLFWNativeWin32;
*///?}

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlMinimizedPresent {
    @Unique
    private static final boolean polydium$windows = Platform.get() == Platform.WINDOWS;

    @Unique
    private static long polydium$hwnd;

    @AllowInjector.CancellableInject(reason = "ImmediatelyFast unbinds its framebuffer at HEAD, which a wrap would skip")
    @Inject(method = "presentTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$skipPresentWhileMinimized(CallbackInfo ci) {
        if (!polydium$windows)
            return;

        long hwnd = polydium$hwnd;
        if (hwnd == 0L)
            hwnd = polydium$hwnd = polydium$findHwnd(Minecraft.getInstance().getWindow().handle());

        if (hwnd != 0L && User32.IsIconic(hwnd))
            ci.cancel();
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
