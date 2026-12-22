package org.polyfrost.polydium.mixin.client.perf;

import org.jspecify.annotations.Nullable;

//? if >= 1.21.11 {
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.attribute.EnvironmentAttribute;
import org.spongepowered.asm.mixin.Mixin;
import org.polyfrost.lint.annotations.AllowInjector;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(targets = "net.minecraft.world.attribute.EnvironmentAttributeProbe$ValueProbe")
public class MixinEnvironmentAttributeMemo {
    @Shadow
    private Object lastValue;
    @Shadow
    private Object newValue;

    @Unique
    private @Nullable Object polydium$memoLast;
    @Unique
    private @Nullable Object polydium$memoNew;
    @Unique
    private float polydium$memoPartialTick;
    @Unique
    private @Nullable Object polydium$memoResult;

    @SuppressWarnings("ReferenceEquality") // identity comparison on purpose
    @AllowInjector.OriginalCall(reason = "Caches the whole result, so other mods' changes to it are in the cached value")
    @WrapMethod(method = "get")
    private Object polydium$inline$memoGet(EnvironmentAttribute<?> attribute, float partialTicks, Operation<Object> original) {
        Object next = this.newValue;
        Object memo = this.polydium$memoResult;
        if (memo != null && next != null && next == this.polydium$memoNew && this.lastValue == this.polydium$memoLast && partialTicks == this.polydium$memoPartialTick) {
            return memo;
        }
        Object result = original.call(attribute, partialTicks);
        this.polydium$memoLast = this.lastValue;
        this.polydium$memoNew = this.newValue;
        this.polydium$memoPartialTick = partialTicks;
        this.polydium$memoResult = result;
        return result;
    }
}
//?}
