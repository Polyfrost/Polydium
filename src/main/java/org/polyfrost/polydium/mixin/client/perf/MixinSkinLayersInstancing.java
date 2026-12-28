package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.11 {
import org.jspecify.annotations.Nullable;
import org.polyfrost.polydium.client.perf.InstancedModel;
import org.polyfrost.polydium.client.perf.SkinLayerModelCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;

@Pseudo
@Mixin(targets = "dev.tr7zw.skinlayers.render.CustomizableModelPart", remap = false)
public abstract class MixinSkinLayersInstancing implements SkinLayerModelCache {
    @Unique
    private @Nullable InstancedModel polydium$model;

    @Override
    public @Nullable InstancedModel polydium$instancedModel() {
        return this.polydium$model;
    }

    @Override
    public void polydium$setInstancedModel(InstancedModel model) {
        this.polydium$model = model;
    }
}
//?}
