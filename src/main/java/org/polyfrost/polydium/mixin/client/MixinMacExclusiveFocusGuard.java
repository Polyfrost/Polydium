package org.polyfrost.polydium.mixin.client;

//? if >= 26.3 {
import com.mojang.blaze3d.platform.Window;
import net.minecraft.util.Util;
import org.lwjgl.sdl.SDLHints;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Window.class)
public abstract class MixinMacExclusiveFocusGuard {
    @Inject(method = "<init>*", at = @At("TAIL"))
    private void polydium$keepExclusiveOnFocusLoss(CallbackInfo ci) {
        if (Util.getPlatform() == Util.OS.OSX)
            SDLHints.SDL_SetHintWithPriority(SDLHints.SDL_HINT_VIDEO_MINIMIZE_ON_FOCUS_LOSS, "0", SDLHints.SDL_HINT_OVERRIDE);
    }
}
//?}
