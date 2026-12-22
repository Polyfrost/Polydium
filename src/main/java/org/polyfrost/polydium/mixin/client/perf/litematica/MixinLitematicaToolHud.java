package org.polyfrost.polydium.mixin.client.perf.litematica;

import org.polyfrost.polydium.client.perf.LitematicaToolMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.infohud.ToolHud", remap = false)
public abstract class MixinLitematicaToolHud {
    @Shadow
    protected abstract boolean hasEnabledTool();

    @Inject(method = "updateHudText", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$skipHiddenHud(CallbackInfo ci) {
        if (!this.hasEnabledTool() && !LitematicaToolMode.mayBeRebuild()) {
            ci.cancel();
        }
    }
}
