package org.polyfrost.polydium.mixin.client.fix;

//? if >= 26.3 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.renderpearl.backend.opengl.GlBackend;
import org.polyfrost.polydium.client.fix.AmdGlWindow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = GlBackend.class, priority = 500)
public abstract class MixinAmdGlWindow {
    @WrapOperation(method = "createWindow", at = @At(value = "INVOKE", target = "Lorg/lwjgl/sdl/SDLVideo;SDL_CreateWindow(Ljava/lang/CharSequence;IIJ)J", remap = false))
    private long polydium$createWithoutTemporaryContext(CharSequence title, int width, int height, long flags, Operation<Long> original) {
        long window = AmdGlWindow.createWindow(title, width, height, flags);
        return window != 0L ? window : original.call(title, width, height, flags);
    }
}
//?}
