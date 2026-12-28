package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.GlBackend;
import org.polyfrost.polydium.client.fix.AmdGlWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import java.nio.ByteBuffer;

@Mixin(value = GlBackend.class, priority = 500)
public abstract class MixinAmdGlWindow {
    //? if >= 26.4 {
    @WrapOperation(method = "loadLibrary", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_LoadLibrary(Ljava/nio/ByteBuffer;)Z", remap = false))
    private boolean polydium$keepContextWhileLoading(ByteBuffer path, Operation<Boolean> original) {
        AmdGlWindow.keepContext();
        return original.call(path);
    }
    //?} else {
    /*@WrapOperation(method = "loadLibrary", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_GL_LoadLibrary(Ljava/lang/CharSequence;)Z", remap = false))
    private boolean polydium$keepContextWhileLoading(CharSequence path, Operation<Boolean> original) {
        AmdGlWindow.keepContext();
        return original.call(path);
    }
    *///?}
}
//?}
