package org.polyfrost.polydium.mixin.client.fix;

//? if < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import java.util.Optional;
import org.polyfrost.polydium.client.fix.MacDesktopFullscreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Window.class)
public abstract class MixinMacDesktopFullscreen {
    @ModifyArg(method = {"<init>", "createGlfwWindow"}, at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J", remap = false), index = 3, require = 0)
    private static long polydium$createWindowed(long monitor) {
        return MacDesktopFullscreen.MACOS ? 0L : monitor;
    }

    @WrapOperation(method = "setMode", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwGetWindowMonitor(J)J", ordinal = 0, remap = false))
    private long polydium$desktopFullscreenCounts(long window, Operation<Long> original) {
        long monitor = original.call(window);
        return monitor == 0L && MacDesktopFullscreen.active() ? -1L : monitor;
    }

    @WrapOperation(method = "setMode", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSetWindowMonitor(JJIIIII)V", ordinal = 0, remap = false))
    private void polydium$enterDesktopFullscreen(long window, long monitor, int x, int y, int width, int height, int refreshRate, Operation<Void> original, @Local Monitor target, @Local VideoMode mode) {
        if (MacDesktopFullscreen.MACOS && target./^? if >= 26.2 {^/indexOfMode/^?} else {^//^getVideoModeIndex^//^?}^/(mode) < 0 && mode.equals(target.getPreferredVidMode(Optional.empty()))) {
            MacDesktopFullscreen.enter(window, monitor);
            return;
        }
        MacDesktopFullscreen.leave(window);
        MacDesktopFullscreen.show(window);
        original.call(window, monitor, x, y, width, height, refreshRate);
    }

    @WrapOperation(method = "setMode", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSetWindowMonitor(JJIIIII)V", ordinal = 1, remap = false))
    private void polydium$leaveDesktopFullscreen(long window, long monitor, int x, int y, int width, int height, int refreshRate, Operation<Void> original) {
        MacDesktopFullscreen.leave(window);
        original.call(window, monitor, x, y, width, height, refreshRate);
    }
}
*///?}
