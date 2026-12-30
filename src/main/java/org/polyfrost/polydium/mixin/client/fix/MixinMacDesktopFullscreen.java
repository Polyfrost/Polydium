package org.polyfrost.polydium.mixin.client.fix;

//? if < 26.3 {
/*import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import java.util.Optional;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import org.lwjgl.system.Platform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Window.class)
public abstract class MixinMacDesktopFullscreen {
    @Unique
    private static final boolean polydium$macOS = Platform.get() == Platform.MACOSX;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @WrapOperation(method = "setMode", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSetWindowMonitor(JJIIIII)V", ordinal = 0, remap = false))
    private void polydium$keepDesktopMode(long window, long monitor, int x, int y, int width, int height, int refreshRate, Operation<Void> original, @Local Monitor target, @Local VideoMode mode) {
        if (polydium$macOS && mode == target.getPreferredVidMode(Optional.empty())) {
            GLFWVidMode desktop = GLFW.glfwGetVideoMode(monitor);
            if (desktop != null && GLFW.glfwGetWindowMonitor(window) != 0L && !new VideoMode(desktop).equals(mode)) {
                GLFW.glfwSetWindowMonitor(window, 0L, x, y, width, height, GLFW.GLFW_DONT_CARE);
                desktop = GLFW.glfwGetVideoMode(monitor);
            }
            if (desktop != null) {
                polydium$listMode(monitor, desktop);
                original.call(window, monitor, x, y, desktop.width(), desktop.height(), desktop.refreshRate());
                return;
            }
        }
        original.call(window, monitor, x, y, width, height, refreshRate);
    }

    @Unique
    private static void polydium$listMode(long monitor, GLFWVidMode desktop) {
        GLFWVidMode.Buffer modes = GLFW.glfwGetVideoModes(monitor);
        if (modes == null || !modes.hasRemaining())
            return;

        VideoMode wanted = new VideoMode(desktop);
        for (int i = 0; i < modes.limit(); i++) {
            if (new VideoMode(modes.get(i)).equals(wanted))
                return;
        }
        modes.put(0, desktop);
    }
}
*///?}
