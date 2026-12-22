package org.polyfrost.polydium.mixin.client.perf.litematica;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import java.lang.ref.WeakReference;

@Pseudo
@Mixin(targets = "fi.dy.masa.litematica.render.OverlayRenderer", remap = false)
public abstract class MixinLitematicaHoverTrace {
    @Shadow
    private long infoUpdateTime;

    @Unique
    private WeakReference<Object> polydium$trace = new WeakReference<>(null);

    @Unique
    private long polydium$traceTime;

    @ModifyExpressionValue(method = "renderHoverInfo", at = @At(value = "INVOKE", target = "Lfi/dy/masa/malilib/hotkeys/IKeybind;isKeybindHeld()Z"), remap = false, require = 0, expect = 0)
    private boolean polydium$noteOverlayKey(boolean held, @Share("overlay") LocalBooleanRef overlay) {
        overlay.set(held);
        return held;
    }

    // The info lines only read a new trace once their 50 ms are over; the held overlay reads it every frame.
    @Coerce
    @WrapOperation(method = "renderHoverInfo", at = @At(value = "INVOKE", target = "Lfi/dy/masa/litematica/util/RayTraceUtils;getGenericTrace"), remap = false, require = 0, expect = 0)
    private Object polydium$reuseTrace(Level level, Entity entity, double range, boolean respectLayers, boolean fluids, boolean blocksOnly, Operation<Object> original, @Share("overlay") LocalBooleanRef overlay) {
        this.polydium$traceTime = System.currentTimeMillis();
        if (!overlay.get() && this.polydium$traceTime - this.infoUpdateTime < 50L) {
            Object trace = this.polydium$trace.get();
            if (trace != null) {
                return trace;
            }
        }
        Object trace = original.call(level, entity, range, respectLayers, fluids, blocksOnly);
        this.polydium$trace = new WeakReference<>(trace);
        return trace;
    }

    // With its own clock reading, the text could refresh from a trace that was just reused
    @ModifyExpressionValue(method = "renderBlockInfoLines", at = @At(value = "INVOKE", target = "Ljava/lang/System;currentTimeMillis()J"), remap = false, require = 0, expect = 0)
    private long polydium$useTraceTime(long now) {
        return this.polydium$traceTime != 0L ? this.polydium$traceTime : now;
    }
}
