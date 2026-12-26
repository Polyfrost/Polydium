package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.1 {
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.polyfrost.polydium.client.perf.EntityRendererCacheHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin({EntityType.class, BlockEntityType.class})
public class MixinEntityRendererCacheHolder implements EntityRendererCacheHolder {
    @Unique
    private @Nullable Entry polydium$rendererCache;

    @Override
    public @Nullable Entry polydium$getRendererCache() {
        return this.polydium$rendererCache;
    }

    @Override
    public void polydium$setRendererCache(@Nullable Entry entry) {
        this.polydium$rendererCache = entry;
    }
}
//?}
