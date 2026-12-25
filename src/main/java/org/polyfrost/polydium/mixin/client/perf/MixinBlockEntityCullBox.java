package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.11 {
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.polyfrost.polydium.client.perf.BlockEntityCullBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockEntity.class)
public abstract class MixinBlockEntityCullBox implements BlockEntityCullBox {
    @Unique
    private @Nullable AABB polydium$cullBox;
    @Unique
    private int polydium$cullBoxEpoch;

    @Override
    public @Nullable AABB polydium$storedCullBox() {
        return this.polydium$cullBox;
    }

    @Override
    public int polydium$cullBoxEpoch() {
        return this.polydium$cullBoxEpoch;
    }

    @Override
    public void polydium$setCullBox(@Nullable AABB box, int rendererEpoch) {
        this.polydium$cullBox = box;
        this.polydium$cullBoxEpoch = rendererEpoch;
    }
}
//?}
