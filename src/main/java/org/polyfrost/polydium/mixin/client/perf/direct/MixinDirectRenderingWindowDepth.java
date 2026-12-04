package org.polyfrost.polydium.mixin.client.perf.direct;

//? if >= 26.3 {
import org.lwjgl.sdl.SDLVideo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// SDL gives the window a 16-bit depth buffer unless asked, too little for direct rendering. GLFW's default, used before 26.3, was 24.
@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlBackend")
public abstract class MixinDirectRenderingWindowDepth {
    @Inject(method = "createWindow", at = @At("HEAD"))
    private void polydium$requestWindowDepth(CallbackInfoReturnable<Long> cir) {
        SDLVideo.SDL_GL_SetAttribute(SDLVideo.SDL_GL_DEPTH_SIZE, 24);
    }
}
//?}
