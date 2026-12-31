package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.polyfrost.polydium.client.perf.BlockEntityLight;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@AllowInjector.DuckInterface(reason = "Mixin can stand down at runtime; callers check instanceof, which injection makes always true")
@Mixin(BlockEntity.class)
public class MixinBlockEntityLightCacheHolder implements BlockEntityLight.Access {
    @Unique
    private @Nullable BlockState polydium$lightState;
    @Unique
    private int polydium$lightGeneration;
    @Unique
    private int polydium$light;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @Override
    public int polydium$cachedLight(int generation, BlockState state) {
        return this.polydium$lightState == state && this.polydium$lightGeneration == generation ? this.polydium$light : -1;
    }

    @Override
    public void polydium$cacheLight(int generation, BlockState state, int light) {
        this.polydium$lightState = state;
        this.polydium$lightGeneration = generation;
        this.polydium$light = light;
    }
}
