package org.polyfrost.polydium.mixin.client.compat.flashback;

import org.polyfrost.polydium.compat.FlashbackImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = "com.moulberry.flashback.editor.ui.ReplayUI", remap = false)
public abstract class MixinReplayUI {
    @AllowInjector.CancellableInject(reason = "Flashback's ImGui code crashes when its native library failed to load")
    @Inject(method = {"init", "drawOverlay", "initFonts"}, at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void polydium$skipWithoutImGui(CallbackInfo ci) {
        if (!FlashbackImGui.AVAILABLE) ci.cancel();
    }
}
