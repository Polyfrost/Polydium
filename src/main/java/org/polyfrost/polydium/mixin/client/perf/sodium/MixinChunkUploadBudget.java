package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.RenderSectionManager", remap = false)
public abstract class MixinChunkUploadBudget {
    @Unique
    private static final float polydium$FRAME_FRACTION = 0.1F;
    @Unique
    private static final long polydium$MIN_BUDGET_NS = 2_000_000L;

    @Shadow
    private long averageFrameDuration;

    @ModifyExpressionValue(method = "updateChunks", at = @At(value = "INVOKE", target = "Ljava/lang/Math;max(JJ)J"))
    private long polydium$frameScaledUploadBudget(long budget) {
        return Math.min(budget, Math.max((long) (this.averageFrameDuration * polydium$FRAME_FRACTION), polydium$MIN_BUDGET_NS));
    }
}
