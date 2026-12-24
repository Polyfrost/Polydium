package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.model.Model;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Model.class)
public abstract class MixinModelInstancingModel implements ModelInstancing.ModelCache {
    @Unique
    private ModelInstancing.Mesh polydium$mesh;

    @Override
    public ModelInstancing.Mesh polydium$instancedMesh() {
        return this.polydium$mesh;
    }

    @Override
    public void polydium$setInstancedMesh(ModelInstancing.Mesh mesh) {
        this.polydium$mesh = mesh;
    }
}
//?}
