package org.polyfrost.polydium.mixin.client.compat.spark;

//? if >= 26.1 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import java.util.concurrent.locks.ReentrantLock;

@Pseudo
@Mixin(targets = "me.lucko.spark.common.metric.MetricSeries", remap = false)
public abstract class MixinMetricSeriesOrder {
    @Shadow(remap = false)
    @Final
    private ReentrantLock lock;

    @Unique
    @WrapMethod(method = "record(Ljava/lang/Object;)V", remap = false)
    private void polydium$timestampUnderLock(Object value, Operation<Void> original) {
        this.lock.lock();
        try {
            original.call(value);
        } finally {
            this.lock.unlock();
        }
    }
}
//?}
