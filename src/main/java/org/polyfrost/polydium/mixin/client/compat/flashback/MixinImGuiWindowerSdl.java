package org.polyfrost.polydium.mixin.client.compat.flashback;

//? if >= 26.3 {
import org.polyfrost.polydium.compat.FlashbackImGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.polyfrost.lint.annotations.AllowInjector;

@Pseudo
@Mixin(targets = "com.moulberry.flashback.editor.ui.CustomImGuiWindowerSdl", remap = false)
public abstract class MixinImGuiWindowerSdl {
    @AllowInjector.CancellableInject(reason = "Flashback's ImGui code crashes when its native library failed to load")
    @Inject(method = "processEvent", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void polydium$skipWithoutImGui(CallbackInfoReturnable<Boolean> cir) {
        if (!FlashbackImGui.AVAILABLE) cir.setReturnValue(false);
    }
}
//?}
