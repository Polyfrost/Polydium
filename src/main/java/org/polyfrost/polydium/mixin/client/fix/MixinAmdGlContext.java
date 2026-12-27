package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import org.polyfrost.polydium.client.fix.AmdGlWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(targets = "com.mojang.renderpearl.backend.opengl.GlDevice")
public abstract class MixinAmdGlContext {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_CreateContext(J)J", remap = false))
    private long polydium$createWithoutTemporaryContext(long window, Operation<Long> original) {
        long context = AmdGlWindow.createContext(window);
        return context != 0L ? context : original.call(window);
    }

    @WrapOperation(method = {"<init>", "close"}, at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_DestroyContext(J)Z", remap = false))
    private boolean polydium$skipDestroyContext(long context, Operation<Boolean> original) {
        return AmdGlWindow.skipDestroyContext(context) || original.call(context);
    }
}
//?}
