package org.polyfrost.polydium.mixin.client.perf;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.FramerateLimiter;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FramerateLimiter.class)
public abstract class MixinFramerateLimiterSchedule {
    @Shadow
    private static long lastFrameTime;

    @WrapOperation(method = "limitDisplayFPS", at = @At(value = "FIELD", target = "Lnet/minecraft/client/FramerateLimiter;lastFrameTime:J", opcode = Opcodes.PUTSTATIC))
    private static void polydium$keepSchedule(long now, Operation<Void> original, @Local(argsOnly = true) int framerateLimit) {
        long interval = 1_000_000_000L / framerateLimit;
        long due = lastFrameTime + interval;
        original.call(now - due > interval ? now - interval : due);
    }
}
//?}
