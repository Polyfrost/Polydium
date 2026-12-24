package org.polyfrost.polydium.mixin.client.perf;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

//? if >= 26.3 {
@Mixin(targets = "com.mojang.authlib.services.MinecraftServicesUserApiService", remap = false)
//?} else
/*@Mixin(targets = "com.mojang.authlib.yggdrasil.YggdrasilUserApiService", remap = false)*/
public abstract class MixinBlockListAsyncFetch {
    @Shadow
    private Set<UUID> blockList;

    @Shadow
    private Set<UUID> fetchBlockList() {
        throw new AssertionError();
    }

    //? if >= 26.2 {
    @Shadow
    private boolean canMakeRequest() {
        throw new AssertionError();
    }
    //?} else {
    /*@Shadow
    private boolean canMakeBlockListRequest() {
        throw new AssertionError();
    }
    *///?}

    @Unique
    private final AtomicBoolean polydium$fetching = new AtomicBoolean();

    @Inject(method = "isBlockedPlayer", at = @At("HEAD"), cancellable = true)
    private void polydium$fetchInBackground(UUID player, CallbackInfoReturnable<Boolean> cir) {
        if (this.blockList != null) return;
        //? if >= 26.2 {
        boolean canFetch = this.canMakeRequest();
        //?} else
        /*boolean canFetch = this.canMakeBlockListRequest();*/
        if (canFetch && this.polydium$fetching.compareAndSet(false, true)) {
            Thread.ofVirtual().name("Polydium Block List Fetch").start(() -> {
                try {
                    Set<UUID> fetched = this.fetchBlockList();
                    if (fetched != null && this.blockList == null) this.blockList = fetched;
                } finally {
                    this.polydium$fetching.set(false);
                }
            });
        }
        cir.setReturnValue(false);
    }
}
