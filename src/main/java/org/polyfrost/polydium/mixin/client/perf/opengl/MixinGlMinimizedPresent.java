package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.2 && < 26.3 {
/*import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.system.windows.User32;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlCommandEncoder")
public abstract class MixinGlMinimizedPresent {
    @Unique
    private static final boolean polydium$windows = Util.getPlatform() == Util.OS.WINDOWS;

    @Unique
    private static long polydium$hwnd;

    @Inject(method = "presentTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$skipPresentWhileMinimized(CallbackInfo ci) {
        if (!polydium$windows)
            return;

        long hwnd = polydium$hwnd;
        if (hwnd == 0L)
            hwnd = polydium$hwnd = GLFWNativeWin32.glfwGetWin32Window(Minecraft.getInstance().getWindow().handle());

        if (hwnd != 0L && User32.IsIconic(hwnd))
            ci.cancel();
    }
}
*///?}
