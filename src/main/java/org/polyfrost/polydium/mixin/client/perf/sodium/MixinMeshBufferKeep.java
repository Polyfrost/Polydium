package org.polyfrost.polydium.mixin.client.perf.sodium;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.render.chunk.vertex.builder.ChunkMeshBufferBuilder", remap = false)
public abstract class MixinMeshBufferKeep {
    // Sodium's own starting size, so one huge section cannot pin more memory than stock Sodium reserves
    @Unique
    private static final int POLYDIUM_MAX_KEPT_VERTICES = 131072;

    @Shadow
    private int vertexCapacity;

    @ModifyExpressionValue(
            method = "start",
            at = @At(value = "FIELD", target = "Lnet/caffeinemc/mods/sodium/client/render/chunk/vertex/builder/ChunkMeshBufferBuilder;initialCapacity:I", opcode = Opcodes.GETFIELD)
    )
    private int polydium$keepGrownBuffer(int initialCapacity) {
        return Math.max(initialCapacity, Math.min(this.vertexCapacity, POLYDIUM_MAX_KEPT_VERTICES));
    }
}
