package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.2 {
import net.minecraft.client.renderer.rendertype.RenderType;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderType.class)
public abstract class MixinModelInstancingType implements ModelInstancing.TypeCache {
    @Unique
    private ModelInstancing.Type polydium$instancing;

    @Override
    public ModelInstancing.Type polydium$instancedType() {
        return this.polydium$instancing;
    }

    @Override
    public void polydium$setInstancedType(ModelInstancing.Type type) {
        this.polydium$instancing = type;
    }
}
//?}
