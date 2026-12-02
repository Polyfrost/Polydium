package org.polyfrost.polydium.mixin.client.compat;

//? if >= 26.2 {
import com.mojang.renderpearl.backend.opengl.GlSurface;
//? if >= 26.3 {
import java.util.function.BooleanSupplier;
import org.lwjgl.sdl.SDLVideo;
//?} else {
/*import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;
import java.nio.IntBuffer;
*///?}
import org.polyfrost.polydium.compat.SodiumWorkarounds;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlSurface.class)
public abstract class MixinGlSurfaceIntelUnfocusedBlit {
    @Shadow
    @Final
    private long windowHandle;

    //? if >= 26.3 {
    @Shadow
    @Final
    private BooleanSupplier isIconified;
    //?}

    @Inject(method = "blitFromTexture", at = @At("HEAD"), cancellable = true)
    private void polydium$skipBlitWhileUnfocused(CallbackInfo ci) {
        if (SodiumWorkarounds.intelBlitCrashWhenUnfocused() && this.polydium$hidden())
            ci.cancel();
    }

    @Unique
    private boolean polydium$hidden() {
        //? if >= 26.3 {
        if (this.isIconified.getAsBoolean())
            return true;

        long flags = SDLVideo.SDL_GetWindowFlags(this.windowHandle);

        if ((flags & SDLVideo.SDL_WINDOW_MINIMIZED) != 0L)
            return true;

        return (flags & SDLVideo.SDL_WINDOW_FULLSCREEN) != 0L && (flags & SDLVideo.SDL_WINDOW_INPUT_FOCUS) == 0L
                && SDLVideo.SDL_GetWindowFullscreenMode(this.windowHandle) != null;
        //?} else {
        /*if (GLFW.glfwGetWindowAttrib(this.windowHandle, GLFW.GLFW_ICONIFIED) != 0)
            return true;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer width = stack.callocInt(1);
            IntBuffer height = stack.callocInt(1);

            GLFW.glfwGetFramebufferSize(this.windowHandle, width, height);

            if (width.get(0) == 0 || height.get(0) == 0)
                return true;
        }

        return GLFW.glfwGetWindowMonitor(this.windowHandle) != 0L && GLFW.glfwGetWindowAttrib(this.windowHandle, GLFW.GLFW_FOCUSED) == 0;
        *///?}
    }
}
//?}
