package org.polyfrost.polydium.mixin.client.perf.sodium;

import org.jspecify.annotations.Nullable;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.caffeinemc.mods.sodium.client.world.LevelSlice;
import net.caffeinemc.mods.sodium.client.world.cloned.ChunkRenderContext;
import net.caffeinemc.mods.sodium.client.world.cloned.ClonedChunkSection;
import net.minecraft.world.level.block.state.BlockState;
import org.polyfrost.polydium.client.perf.SectionStates;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "net.caffeinemc.mods.sodium.client.world.LevelSlice", remap = false)
public abstract class MixinSharedStateUnpack {
    @Shadow
    @Final
    private BlockState[][] blockArrays;

    @Unique
    private BlockState @Nullable [][] polydium$ownArrays;

    @Unique
    private SectionStates.Shared @Nullable [] polydium$held;

    @WrapOperation(method = "copySectionData", at = @At(value = "INVOKE", target = "Lnet/caffeinemc/mods/sodium/client/world/LevelSlice;unpackBlockData"), require = 0)
    private void polydium$shareUnpacked(LevelSlice slice, BlockState[] blockArray, ChunkRenderContext context, ClonedChunkSection section, Operation<Void> original, ChunkRenderContext sliceContext, int sectionIndex) {
        BlockState[][] ownArrays = this.polydium$ownArrays;
        SectionStates.Shared[] heldStates = this.polydium$held;
        if (ownArrays == null || heldStates == null) {
            this.polydium$ownArrays = ownArrays = this.blockArrays.clone();
            this.polydium$held = heldStates = new SectionStates.Shared[this.blockArrays.length];
        }

        SectionStates.Shared held = heldStates[sectionIndex];
        if (held != null) {
            heldStates[sectionIndex] = null;
            held.release();
        }

        BlockState[] shared = SectionStates.shared(section, context, heldStates, sectionIndex);
        if (shared != null) {
            this.blockArrays[sectionIndex] = shared;
            return;
        }

        BlockState[] own = ownArrays[sectionIndex];
        this.blockArrays[sectionIndex] = own;
        original.call(slice, own, context, section);
    }

    @Inject(method = "reset", at = @At("HEAD"), require = 0)
    private void polydium$releaseShared(CallbackInfo ci) {
        if (this.polydium$held != null) {
            SectionStates.release(this.polydium$held);
        }
    }
}
