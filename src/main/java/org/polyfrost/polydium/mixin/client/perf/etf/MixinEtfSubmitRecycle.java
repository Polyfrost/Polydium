package org.polyfrost.polydium.mixin.client.perf.etf;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.client.perf.EtfPooledSubmit;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;

/**
 * Entries are cleared when they are handed out again, while they are in cache anyway. The sweep only clears entries
 * that the last frame used and this one did not, so an idle entry keeps its state for one extra frame at most.
 */
@Pseudo
@Mixin(targets = "traben.entity_texture_features.features.state.ETFSubmitData", remap = false)
public abstract class MixinEtfSubmitRecycle implements EtfPooledSubmit {
    @Shadow
    private static int poolNext;

    @Shadow
    @Final
    public Map<String, Object> data;

    @Unique
    private static boolean polydium$clearedOnAcquire;

    @Unique
    private static int polydium$usedLastFrame;

    @Unique
    private static int polydium$usedThisFrame;

    @Override
    public void polydium$clearData() {
        this.data.clear();
    }

    @WrapWithCondition(method = "acquire", at = @At(value = "FIELD", target = "Ltraben/entity_texture_features/features/state/ETFSubmitData;backupState:Ltraben/entity_texture_features/features/state/ETFEntityRenderState;", opcode = Opcodes.PUTFIELD), remap = false, require = 0, expect = 0)
    private static boolean polydium$clearOnAcquire(@Coerce Object entry, @Coerce Object state) {
        ((EtfPooledSubmit) entry).polydium$clearData();
        polydium$clearedOnAcquire = true;
        return true;
    }

    @Inject(method = "recycle", at = @At("HEAD"), remap = false, require = 0, expect = 0)
    private static void polydium$countUsed(CallbackInfo ci) {
        polydium$usedThisFrame = poolNext;
    }

    @ModifyExpressionValue(method = "recycle", at = @At(value = "CONSTANT", args = "intValue=0", ordinal = 0), remap = false, require = 0, expect = 0)
    private static int polydium$sweepFrom(int first) {
        return polydium$clearedOnAcquire ? polydium$usedThisFrame : first;
    }

    @ModifyExpressionValue(method = "recycle", at = @At(value = "FIELD", target = "Ltraben/entity_texture_features/features/state/ETFSubmitData;poolNext:I", opcode = Opcodes.GETSTATIC), remap = false, require = 0, expect = 0)
    private static int polydium$sweepTo(int used) {
        return polydium$clearedOnAcquire ? polydium$usedLastFrame : used;
    }

    @Inject(method = "recycle", at = @At("RETURN"), remap = false, require = 0, expect = 0)
    private static void polydium$rememberUsed(CallbackInfo ci) {
        polydium$usedLastFrame = polydium$usedThisFrame;
    }
}
//?}
