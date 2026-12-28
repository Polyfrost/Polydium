package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.model.Model;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.polyfrost.polydium.client.perf.ModelInstancingModelCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Model.class)
public abstract class MixinModelInstancingModel implements ModelInstancingModelCache {
    @Unique
    private ModelInstancing.@Nullable Mesh polydium$mesh;

    @Override
    public ModelInstancing.@Nullable Mesh polydium$instancedMesh() {
        return this.polydium$mesh;
    }

    @Override
    public void polydium$setInstancedMesh(ModelInstancing.Mesh mesh) {
        this.polydium$mesh = mesh;
    }
}
//?}
