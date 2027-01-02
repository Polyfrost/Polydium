package org.polyfrost.polydium.mixin.client.perf.opengl;

//? if >= 26.4 {
import com.mojang.renderpearl.backend.opengl.GlDebugLabel;
import org.polyfrost.polydium.client.perf.DebugGroupSwitch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GlDebugLabel.Core.class)
public abstract class MixinGlDebugGroups implements DebugGroupSwitch {
    @Unique
    private boolean polydium$debugGroupsDisabled;

    @Override
    public void polydium$disableDebugGroups() {
        this.polydium$debugGroupsDisabled = true;
    }

    @Inject(method = {"pushDebugGroup", "popDebugGroup"}, at = @At("HEAD"), cancellable = true, order = 1100)
    private void polydium$skipDebugGroup(CallbackInfo ci) {
        if (this.polydium$debugGroupsDisabled)
            ci.cancel();
    }
}
//?}
