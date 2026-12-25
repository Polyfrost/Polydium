package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.polyfrost.polydium.client.perf.BlockEntityCenter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(BlockEntity.class)
public abstract class MixinBlockEntityRenderDistanceCenter implements BlockEntityCenter {
    @Unique
    private @Nullable Vec3 polydium$center;

    @Override
    public @Nullable Vec3 polydium$center() {
        return this.polydium$center;
    }

    @Override
    public void polydium$setCenter(Vec3 center) {
        this.polydium$center = center;
    }
}
