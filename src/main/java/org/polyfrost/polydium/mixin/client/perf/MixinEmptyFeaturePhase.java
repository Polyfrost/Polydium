package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.feature.phase.SimpleFeatureRenderPhase;
import net.minecraft.client.renderer.feature.submit.SubmitNode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SimpleFeatureRenderPhase.class)
public class MixinEmptyFeaturePhase {
    @Unique
    private boolean polydium$hasSubmits;

    @ModifyVariable(method = "submit", at = @At("HEAD"), argsOnly = true)
    private SubmitNode polydium$markSubmitted(SubmitNode submit) {
        this.polydium$hasSubmits = true;
        return submit;
    }

    @Inject(method = "clear", at = @At("TAIL"))
    private void polydium$markCleared(CallbackInfo ci) {
        this.polydium$hasSubmits = false;
    }

    @Inject(method = "isEmpty", at = @At("HEAD"), cancellable = true)
    private void polydium$emptyWithoutWalking(CallbackInfoReturnable<Boolean> cir) {
        if (!this.polydium$hasSubmits) {
            cir.setReturnValue(true);
        }
    }
}
//?}
