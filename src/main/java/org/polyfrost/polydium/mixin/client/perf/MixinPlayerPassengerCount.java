package org.polyfrost.polydium.mixin.client.perf;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(Entity.class)
public abstract class MixinPlayerPassengerCount {
    @Shadow
    private ImmutableList<Entity> passengers;

    // Called for every visible entity each frame; vanilla builds a stream even without passengers
    @AllowInjector.OriginalCall(reason = "Runs for every visible entity each frame; no known mod hooks it")
    @WrapMethod(method = "countPlayerPassengers")
    private int polydium$inline$countPlayerPassengers(Operation<Integer> original) {
        return this.passengers.isEmpty() ? 0 : original.call();
    }
}
