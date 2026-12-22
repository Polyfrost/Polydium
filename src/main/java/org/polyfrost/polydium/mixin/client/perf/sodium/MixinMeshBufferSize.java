package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.compile.ChunkBuildBuffers", remap = false)
public abstract class MixinMeshBufferSize {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "CONSTANT", args = "intValue=131072"))
    private int polydium$startSmall(int vertices) {
        return 8192;
    }
}
