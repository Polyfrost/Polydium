package org.polyfrost.polydium.mixin.client.perf.tiertagger;

import org.jspecify.annotations.Nullable;

import org.polyfrost.lint.annotations.AllowInjector;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Cancellable;
import net.minecraft.client.Minecraft;
import org.polyfrost.polydium.compat.TierTaggerNametagCache;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.net.http.HttpClient;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

@Pseudo
@Mixin(targets = {"net.uku3lig.tiertagger.TierCache", "com.kevin.tiertagger.TierCache"}, remap = false)
public class MixinTierTaggerModeCache {
    @Unique
    private static volatile Map<String, Optional<?>> polydium$modes = new ConcurrentHashMap<>();

    @Unique
    private static @Nullable CompletableFuture<?> polydium$latestFetch;

    @Unique
    private static boolean polydium$landing;

    @Shadow(remap = false)
    public static void init() {
        throw new AssertionError();
    }

    @SuppressWarnings({"rawtypes", "unchecked"}) // the target method returns a raw Optional
    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "findMode", remap = false, require = 0)
    private static Optional polydium$cachedMode(String id, Operation<Optional> original) {
        if (id == null) return original.call(id);
        Map<String, Optional<?>> modes = polydium$modes;
        Optional<?> mode = modes.get(id);
        if (mode == null) {
            mode = original.call(id);
            modes.put(id, mode);
        }
        return mode;
    }

    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "fetchGamemodes(Ljava/net/http/HttpClient;)Ljava/util/concurrent/CompletableFuture;", remap = false), remap = false, require = 0)
    private static CompletableFuture<?> polydium$reuseLandedFetch(HttpClient client, Operation<CompletableFuture<?>> original) {
        CompletableFuture<?> fetch = polydium$latestFetch;
        if (fetch == null || !polydium$landing) polydium$latestFetch = fetch = original.call(client);
        return fetch;
    }

    @SuppressWarnings("FutureReturnValueIgnored") // the fetch reports its own failure
    @AllowInjector.CancellableInject(reason = "The rest of init needs the fetched modes, so init runs again once the fetch has landed")
    @WrapOperation(method = "init", at = @At(value = "INVOKE", target = "Ljava/util/concurrent/CompletableFuture;get()Ljava/lang/Object;", remap = false), remap = false, require = 0)
    private static @Nullable Object polydium$landLater(CompletableFuture<?> fetch, Operation<Object> original, @Cancellable CallbackInfo ci) {
        if (fetch.isDone()) return original.call(fetch);
        polydium$modes = new ConcurrentHashMap<>();
        TierTaggerNametagCache.invalidate();
        fetch.whenComplete((modes, error) -> Minecraft.getInstance().execute(() -> polydium$land(fetch)));
        ci.cancel();
        return null;
    }

    @SuppressWarnings("ReferenceEquality") // only the newest fetch may land
    @Unique
    private static void polydium$land(CompletableFuture<?> fetch) {
        if (fetch != polydium$latestFetch) return;
        polydium$landing = true;
        try {
            init();
        } finally {
            polydium$landing = false;
        }
    }

    @Inject(method = "init", at = @At("RETURN"), remap = false, require = 0)
    private static void polydium$resetModes(CallbackInfo ci) {
        polydium$modes = new ConcurrentHashMap<>();
        TierTaggerNametagCache.invalidate();
    }
}
