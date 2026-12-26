package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.StagedVertexBuffer;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.InstancedFrame;
import org.polyfrost.polydium.client.perf.InstancedDraw;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(StagedVertexBuffer.Draw.class)
public abstract class MixinModelInstancingDraw implements InstancedDraw {
    @Unique
    private InstancedFrame.@Nullable Batch polydium$instancedBatch;

    @Override
    public InstancedFrame.@Nullable Batch polydium$instanced() {
        return this.polydium$instancedBatch;
    }

    @Override
    public void polydium$setInstanced(InstancedFrame.@Nullable Batch first) {
        this.polydium$instancedBatch = first;
    }
}
//?}
