package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.ModelInstancing;
import org.polyfrost.polydium.client.perf.ModelInstancingTypeCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(RenderType.class)
public abstract class MixinModelInstancingType implements ModelInstancingTypeCache {
    @Unique
    private ModelInstancing.@Nullable Type polydium$instancing;

    @Override
    public ModelInstancing.@Nullable Type polydium$instancedType() {
        return this.polydium$instancing;
    }

    @Override
    public void polydium$setInstancedType(ModelInstancing.Type type) {
        this.polydium$instancing = type;
    }

    @Unique
    private ModelInstancing.@Nullable OpaqueType polydium$opaque;

    @Override
    public ModelInstancing.@Nullable OpaqueType polydium$opaqueType() {
        return this.polydium$opaque;
    }

    @Override
    public void polydium$setOpaqueType(ModelInstancing.OpaqueType type) {
        this.polydium$opaque = type;
    }
}
//?}
