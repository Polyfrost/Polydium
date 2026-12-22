package org.polyfrost.polydium.mixin.client.perf.polytone;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Polytone uploads its shader globals every frame, even when no loaded shader declares them
@Pseudo
@Mixin(targets = "net.mehvahdjukaar.polytone.content.shaders.PostChainsManager", remap = false)
public abstract class MixinPolytoneGlobalUniforms {
    @Unique
    private boolean polydium$globalsUploaded;
    @Unique
    private boolean polydium$globalsBound;

    // The first upload always runs, so a shader that shows up later never binds an unwritten buffer
    @Inject(method = "captureLevelRendererParams", at = @At("HEAD"), cancellable = true, remap = false, require = 0, expect = 0)
    private void polydium$skipUnreadGlobals(CallbackInfo ci) {
        if (this.polydium$globalsUploaded && !this.polydium$globalsBound) {
            ci.cancel();
        }
        this.polydium$globalsUploaded = true;
    }

    @ModifyExpressionValue(method = "setupExtraUniforms", at = @At(value = "INVOKE", target = "Ljava/util/Set;contains(Ljava/lang/Object;)Z", ordinal = 0), remap = false, require = 0, expect = 0)
    private boolean polydium$noteGlobalsBound(boolean declared) {
        if (declared) {
            this.polydium$globalsBound = true;
        }
        return declared;
    }

    @Inject(method = "onClose", at = @At("HEAD"), remap = false, require = 0, expect = 0)
    private void polydium$forgetGlobals(CallbackInfo ci) {
        this.polydium$globalsUploaded = false;
        this.polydium$globalsBound = false;
    }
}
