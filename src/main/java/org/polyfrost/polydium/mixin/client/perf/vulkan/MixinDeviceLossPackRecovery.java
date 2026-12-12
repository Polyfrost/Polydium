package org.polyfrost.polydium.mixin.client.perf.vulkan;

//? if >= 1.21.11 {
//? if >= 26.2 {
import com.mojang.renderpearl.api.device.GpuDeviceLossException;
//?} else {
/*import org.polyfrost.polydium.vulkan.compat.GpuDeviceLossException;
*///?}
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.logging.LogUtils;
import net.minecraft.CrashReport;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.slf4j.LoggerFactory;
import java.util.ArrayDeque;
import java.util.Collections;

@Mixin(Minecraft.class)
public abstract class MixinDeviceLossPackRecovery {
    @Shadow
    public abstract void emergencySaveAndCrash(CrashReport report);

    @Inject(
        method = "clearResourcePacksOnError",
        at = @At(
            value = "INVOKE",
            //? if >= 26.2 {
            target = "Lnet/minecraft/client/Minecraft;reloadResourcePacks(ZLnet/minecraft/client/GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;"
            //?} else {
            /*target = "Lnet/minecraft/client/Minecraft;reloadResourcePacks(ZLnet/minecraft/client/Minecraft$GameLoadCookie;)Ljava/util/concurrent/CompletableFuture;"
            *///?}
        ),
        cancellable = true
    )
    private void polydium$crashOnDeviceLossBeforeReload(CallbackInfo ci, @Local(argsOnly = true) Throwable t) {
        polydium$crashIfDeviceLost(t, ci);
    }

    @Unique
    private void polydium$crashIfDeviceLost(Throwable t, CallbackInfo ci) {
        if (!polydium$isDeviceLoss(t)) {
            return;
        }

        LoggerFactory.getLogger("polydium/vulkan").error(
            LogUtils.FATAL_MARKER,
            "The GPU stopped responding and the driver reset it. Not reloading resource packs, the Vulkan device cannot be used again",
            t
        );
        ci.cancel();
        emergencySaveAndCrash(new CrashReport("Vulkan device lost", t));
    }

    @Unique
    private static boolean polydium$isDeviceLoss(Throwable t) {
        if (t == null) {
            return false;
        }

        ArrayDeque<Throwable> pending = new ArrayDeque<>();
        pending.add(t);
        for (int seen = 0; !pending.isEmpty() && seen < 64; seen++) {
            Throwable next = pending.poll();
            if (next instanceof GpuDeviceLossException) {
                return true;
            }
            if (next.getCause() != null) {
                pending.add(next.getCause());
            }
            Collections.addAll(pending, next.getSuppressed());
        }
        return false;
    }
}
//?}
