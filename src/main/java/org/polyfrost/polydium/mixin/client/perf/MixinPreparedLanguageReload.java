package org.polyfrost.polydium.mixin.client.perf;

//? if >= 1.21.1 {
import net.minecraft.server.packs.resources.PreparableReloadListener;
//? if < 1.21.10
/*import net.minecraft.server.packs.resources.ResourceManager;*/
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
//? if < 1.21.4
/*import net.minecraft.util.profiling.ProfilerFiller;*/
import org.polyfrost.polydium.client.perf.PreparedLanguage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

@Mixin(ResourceManagerReloadListener.class)
public interface MixinPreparedLanguageReload {
    //? if >= 1.21.10 {
    @Inject(method = "reload", at = @At("HEAD"), cancellable = true)
    private void polydium$prepareLanguage(PreparableReloadListener.SharedState currentReload, Executor taskExecutor, PreparableReloadListener.PreparationBarrier preparationBarrier,
            Executor reloadExecutor, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (this instanceof PreparedLanguage.Access language) {
            cir.setReturnValue(language.polydium$reload(preparationBarrier, currentReload.resourceManager(), taskExecutor, reloadExecutor));
        }
    }
    //?} else {
    /*@Inject(method = "reload", at = @At("HEAD"), cancellable = true)
    private void polydium$prepareLanguage(PreparableReloadListener.PreparationBarrier preparationBarrier, ResourceManager manager, ProfilerFiller prepareProfiler,
                                                             ProfilerFiller reloadProfiler, Executor taskExecutor, Executor reloadExecutor, CallbackInfoReturnable<CompletableFuture<Void>> cir) {
        if (this instanceof PreparedLanguage.Access language) {
            cir.setReturnValue(language.polydium$reload(preparationBarrier, manager, taskExecutor, reloadExecutor, reloadProfiler));
        }
    }
    *///?}
}
//?}
