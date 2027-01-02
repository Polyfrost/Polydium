package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import org.objectweb.asm.Opcodes;
import org.polyfrost.polydium.compat.BobbyClosableStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.util.concurrent.CompletableFuture;

@Mixin(targets = "de.johni0702.minecraft.bobby.Worlds$CopyJob", remap = false)
public abstract class MixinBobbyCopyJobSync {
    @Coerce
    @WrapOperation(method = "run", at = @At(value = "FIELD", target = "Lde/johni0702/minecraft/bobby/Worlds$World;storage:Lde/johni0702/minecraft/bobby/FakeChunkStorage;", opcode = Opcodes.GETFIELD))
    private Object polydium$rememberStorage(@Coerce Object world, Operation<Object> original, @Share("storage") LocalRef<BobbyClosableStorage> storage) {
        Object used = original.call(world);
        storage.set((BobbyClosableStorage) used);
        return used;
    }

    @ModifyExpressionValue(method = "run", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/storage/IOWorker;synchronize(Z)Ljava/util/concurrent/CompletableFuture;", remap = true))
    private CompletableFuture<Void> polydium$stopWaitingWhenClosed(CompletableFuture<Void> sync, @Share("storage") LocalRef<BobbyClosableStorage> storage) {
        return storage.get().polydium$orClosed(sync);
    }
}
