package org.polyfrost.polydium.mixin.client.perf.dh;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.polyfrost.polydium.client.perf.DhShutdown;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** One step runs over a whole group of chunks. Ending it early gets the worker to the check in {@link MixinDhChunkGenerator}. */
@Pseudo
@Mixin(targets = {
        "com.seibel.distanthorizons.common.wrappers.worldGeneration.step.StepNoise",
        "com.seibel.distanthorizons.common.wrappers.worldGeneration.step.StepSurface",
        "com.seibel.distanthorizons.common.wrappers.worldGeneration.step.StepTerrain",
        "com.seibel.distanthorizons.common.wrappers.worldGeneration.step.StepFeatures"
}, remap = false)
public class MixinDhGenerationSteps {
    @ModifyExpressionValue(method = "generateGroup", at = @At(value = "INVOKE", target = "Ljava/util/Iterator;hasNext()Z"), require = 0)
    private boolean polydium$stopOnShutdown(boolean hasNext) {
        return hasNext && !DhShutdown.stopping();
    }
}
