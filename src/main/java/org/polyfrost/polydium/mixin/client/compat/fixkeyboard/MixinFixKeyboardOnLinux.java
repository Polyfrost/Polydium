package org.polyfrost.polydium.mixin.client.compat.fixkeyboard;

//? if < 26.1 {
/*import com.bawnorton.mixinsquared.TargetHandler;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KeyboardHandler.class, priority = 1500)
public abstract class MixinFixKeyboardOnLinux {
    @Unique
    private static final String polydium$OS = System.getProperty("os.name", "");

    @TargetHandler(mixin = "com.ishland.fixkeyboardonlinux.mixin.MixinKeyboard", name = "beforeOnChar")
    @Inject(method = "@MixinSquared:Handler", at = @At("HEAD"), cancellable = true, require = 0, expect = 0)
    private void polydium$keepComposedChars(CallbackInfo original, CallbackInfo ci) {
        if (polydium$OS.startsWith("Mac")) {
            if (!polydium$isDown(GLFW.GLFW_KEY_LEFT_SUPER, GLFW.GLFW_KEY_RIGHT_SUPER)) ci.cancel();
        } else if (polydium$OS.startsWith("Windows")) {
            if (polydium$isDown(GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_RIGHT_CONTROL)
                    && polydium$isDown(GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_RIGHT_ALT)) ci.cancel();
        }
    }

    @Unique
    private static boolean polydium$isDown(int left, int right) {
        //? if >= 1.21.10 {
        /^long window = Minecraft.getInstance().getWindow().handle();
        ^///?} else
        /^long window = Minecraft.getInstance().getWindow().getWindow();^/
        return GLFW.glfwGetKey(window, left) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(window, right) == GLFW.GLFW_PRESS;
    }
}
*///?}
