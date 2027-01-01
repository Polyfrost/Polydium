package org.polyfrost.polydium.mixin.client.perf.etf;

//? if >= 1.21.10 {
import java.util.Deque;
import org.polyfrost.polydium.client.perf.EtfIdle;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * ETF mounts and unmounts "no state" around every model without one. On empty stacks that leaves everything as it was.
 */
@Pseudo
@Mixin(targets = "traben.entity_texture_features.features.state.ETFState", remap = false)
public abstract class MixinEtfIdleMount {
    @Shadow(remap = false)
    @Final
    private static Deque<?> stateStack;
    @Shadow(remap = false)
    @Final
    private static Deque<?> renderLayerModifyStack;
    @Shadow(remap = false)
    public static int currentModelPartDepth;

    @Inject(method = "mountNone", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void polydium$skipEmptyMount(CallbackInfo ci) {
        if (EtfIdle.skipsEmptyMount() && stateStack.isEmpty() && renderLayerModifyStack.isEmpty())
            ci.cancel();
    }

    // No need to know whether the mount was skipped: with both stacks empty there is nothing to take off either way
    @Inject(method = "unMount", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private static void polydium$skipEmptyUnMount(CallbackInfo ci) {
        if (EtfIdle.skipsEmptyMount() && stateStack.isEmpty() && renderLayerModifyStack.isEmpty()) {
            currentModelPartDepth = 0;
            ci.cancel();
        }
    }
}
//?}
