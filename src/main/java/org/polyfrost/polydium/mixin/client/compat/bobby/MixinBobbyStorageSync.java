package org.polyfrost.polydium.mixin.client.compat.bobby;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
//? if >= 1.21.11 {
import net.minecraft.world.level.chunk.storage.SimpleRegionStorage;
//?} else
//import net.minecraft.world.level.chunk.storage.ChunkStorage;
import org.polyfrost.polydium.compat.BobbyClosableStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.CompletableFuture;

//? if >= 1.21.11 {
@Mixin(SimpleRegionStorage.class)
//?} else
//@Mixin(ChunkStorage.class)
public abstract class MixinBobbyStorageSync {
    //? if >= 1.21.11 {
    @ModifyExpressionValue(method = "synchronize", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/storage/IOWorker;synchronize(Z)Ljava/util/concurrent/CompletableFuture;"))
    //?} else
    //@ModifyExpressionValue(method = "flushWorker", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/storage/IOWorker;synchronize(Z)Ljava/util/concurrent/CompletableFuture;"))
    private CompletableFuture<Void> polydium$stopWaitingWhenClosed(CompletableFuture<Void> sync) {
        return (Object) this instanceof BobbyClosableStorage storage ? storage.polydium$orClosed(sync) : sync;
    }
}
