package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.ChunkPos;
import org.polyfrost.polydium.compat.BobbyChunkStorage;
import org.polyfrost.polydium.compat.BobbyMergeCopy;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$CopyJob", remap = false)
public abstract class MixinBobbyMergeCopy {
    @Shadow
    @Final
    private long targetAge;

    @Shadow
    private long age;

    @WrapOperation(method = "run", at = @At(value = "INVOKE", target = "Lde/johni0702/minecraft/bobby/FakeChunkStorage;save"))
    private void polydium$keepNewerSave(@Coerce Object target, ChunkPos pos, CompoundTag chunk, Operation<Void> original) {
        if (BobbyMergeCopy.isMarkedNewer(this.targetAge)) {
            this.age = 0;
            if (BobbyMergeCopy.isSavedAtLeastAsNew(((BobbyChunkStorage) target).polydium$load(pos), chunk))
                return;
        }
        original.call(target, pos, chunk);
    }
}
