package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.jspecify.annotations.Nullable;

import org.polyfrost.polydium.client.PolydiumToggles;

import it.unimi.dsi.fastutil.ints.Int2ReferenceMap;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSection", remap = false)
public abstract class MixinSectionCacheSizeBlockEntities {
    @Inject(method = "tryCopyBlockEntities", at = @At("HEAD"), cancellable = true, require = 0)
    private static void polydium$skipEmptyChunk(LevelChunk chunk, SectionPos pos, CallbackInfoReturnable<Int2ReferenceMap<BlockEntity>> cir) {
        if (PolydiumToggles.sectionCacheSize && chunk.getBlockEntities().isEmpty())
            cir.setReturnValue(null);
    }
}
